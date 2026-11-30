package org.enterprisecams.app.cloud

import android.app.Application
import android.content.Context
import android.view.View
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.*
import java.lang.reflect.Proxy
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Direct adapter for the Gwell Android SDK family with AccountMgr and IoTVideoInitializer.
 * The vendor's developer distribution and client registration are provisioned privately
 * at build time. No extracted APK classes, third-party app identity or demo key is bundled.
 */
internal class GwellSdkClient(private val application: Application) {
    private val config by lazy {
        Json.parseToJsonElement(application.assets.open("enterprise-vendor/gwell.json").bufferedReader().use { it.readText() }).jsonObject
    }
    private fun required(key: String) = config[key]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        ?: error("Configuração de desenvolvimento Gwell incompleta.")
    private val initializerClass = "com.jwkj.iotvideo.init.IoTVideoInitializer"
    private val accountClass = "com.tencentcs.iotvideo.accountmgr.AccountMgr"
    private val abilityClass = "com.tencentcs.iotvideo.accountmgr.IIoTVideoAbility"
    private val callbackClass = "com.tencentcs.iotvideo.utils.rxjava.SubscriberListener"
    private fun type(name: String): Class<*> = Class.forName(name)
    private val stringType = String::class.java
    private var initializer: Any? = null
    private var manager: Any? = null
    private var service: Any? = null
    private var session: GwellSession? = null
    private var httpSessionClient: GwellHttpClient? = null
    private var mediaRegistered = false
    private val httpServiceClass = "com.tencentcs.iotvideo.accountmgr.HttpService"
    private fun hasFlowApi(): Boolean = runCatching {
        Flow::class.java.isAssignableFrom(type(httpServiceClass).getMethod("emailLogin",
            stringType, stringType, stringType, stringType).returnType)
    }.getOrDefault(false)
    private fun loginRegion(): String = GwellLoginRegion.resolve(
        config["loginRegion"]?.jsonPrimitive?.contentOrNull,
        java.util.Locale.getDefault().country,
        config["region"]?.jsonPrimitive?.contentOrNull
    )

    private fun callbackLoginUsesRegion(): Boolean = runCatching {
        type("com.tencentcs.iotvideo.accountmgr.HttpServiceBase").getMethod(
            "emailLogin", stringType, stringType, stringType, stringType, type(callbackClass))
    }.isSuccess

    private fun playerWithChannelAndMode(): Boolean = runCatching {
        type("com.jwkj.iotvideo.player.LivePlayer").getConstructor(
            stringType, Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)
    }.isSuccess
    private var cameraIds: Set<String> = emptySet()
    private val installationId: String by lazy {
        val prefs = application.getSharedPreferences("enterprise-gwell-installation", Context.MODE_PRIVATE)
        prefs.getString("id", null) ?: UUID.randomUUID().toString().also { prefs.edit().putString("id", it).apply() }
    }

    fun isProvisioned(): Boolean = httpRegistrationReady() || sdkReady()

    private fun httpRegistrationReady(): Boolean = try {
        val registration = config["httpRegistration"] as? JsonObject
        registration != null && GwellHttpClient.fromRegistration(registration, installationId, loginRegion()).let { true }
    } catch (_: Exception) { false }

    fun isMediaAvailable(): Boolean = mediaRegistered

    private fun sdkReady(): Boolean = try {
        GwellPlatformArguments.from(config)
        for (key in listOf("productId", "appVersion", "language", "region")) required(key)
        required("platform").toInt()
        required("versionFuncSupport").toLong()
        GwellRegistration.resolve(Class.forName(initializerClass, false, application.classLoader))
        Class.forName(accountClass, false, application.classLoader)
        if (hasFlowApi()) {
            loginRegion()
            type(httpServiceClass).getMethod("deviceList")
            type(httpServiceClass).getMethod("userLogout", stringType)
        } else {
            val listener = type(callbackClass)
            val args = List(if (callbackLoginUsesRegion()) 4 else 3) { stringType } + listener
            type("com.tencentcs.iotvideo.accountmgr.HttpServiceBase").getMethod("emailLogin", *args.toTypedArray())
            if (callbackLoginUsesRegion()) loginRegion()
        }
        val player = type("com.jwkj.iotvideo.player.LivePlayer")
        if (playerWithChannelAndMode()) player.getConstructor(stringType, Int::class.javaPrimitiveType, Int::class.javaPrimitiveType)
        else player.getConstructor(stringType)
        Class.forName("com.gw.player.render.GwVideoView", false, application.classLoader)
        true
    } catch (_: Exception) { false } catch (_: LinkageError) { false }

    private fun setup() {
        if (service != null) return
        check(sdkReady()) { "SDK e cadastro de desenvolvimento Gwell ainda não provisionados." }
        val init = type(initializerClass).getField("INSTANCE").get(null)
        val params = config["sdkInit"]?.jsonObject?.mapValues { it.value.jsonPrimitive.content } ?: emptyMap()
        type(initializerClass).getMethod("initIot", Application::class.java, Map::class.java).invoke(init, application, params)
        val algorithm = type(initializerClass).getMethod("getP2pAlgorithm").invoke(init)
        val algorithmType = type("com.jwkj.iotvideo.api.IP2PAlgorithm")
        val abilityType = type(abilityClass)
        val ability = Proxy.newProxyInstance(abilityType.classLoader, arrayOf(abilityType)) { proxy, method, args ->
            when (method.name) {
                "getAnonymousSecureKey" -> algorithmType.getMethod("getAnonymousSecureKey", stringType).invoke(algorithm, required("appId"))
                "sha1WithBase256" -> algorithmType.getMethod("sha1WithBase256", stringType, stringType).invoke(algorithm, args!![0], args[1])
                "getVersionFuncSupport" -> required("versionFuncSupport").toLong()
                "onRedirectRequest" -> {
                    val destination = config["redirects"]?.jsonObject?.get(args?.firstOrNull().toString())?.jsonPrimitive?.contentOrNull
                    require(!destination.isNullOrBlank()) { "Rota regional do SDK não provisionada." }
                    val url = java.net.URI(destination)
                    require(url.scheme == "https" && url.userInfo == null && url.port in listOf(-1, 443) &&
                        (url.host == "cloudlinks.cn" || url.host?.endsWith(".cloudlinks.cn") == true))
                    destination
                }
                "toString" -> "EnterpriseGwellAbility"
                "hashCode" -> System.identityHashCode(proxy)
                "equals" -> proxy === args?.firstOrNull()
                else -> error("Método de SDK não reconhecido.")
            }
        }
        val accountType = type(accountClass)
        val mgr = accountType.getMethod("get", stringType).invoke(null, "enterprise-cams")
        accountType.getMethod("init", stringType, stringType, stringType, Int::class.javaPrimitiveType,
            Boolean::class.javaPrimitiveType, stringType, stringType, abilityType)
            .invoke(mgr, required("productId"), application.packageName, required("appVersion"),
                required("platform").toInt(), false, required("language"), required("region"), ability)
        accountType.getMethod("setPlatformInfo", stringType, stringType, stringType)
            .invoke(mgr, *GwellPlatformArguments.from(config))
        accountType.getMethod("setBaseUrl", stringType).invoke(mgr, "https://openapi-iot.cloudlinks.cn/")
        accountType.getMethod("setGlobalUniqueId", stringType).invoke(mgr, installationId)
        initializer = init
        manager = mgr
        service = accountType.getMethod("getHttpService").invoke(mgr)
    }

    private suspend fun request(name: String, vararg arguments: String): JsonObject = withTimeout(30_000) {
        // 6.48 AccountMgr.getHttpService() exposes Flow, not the legacy callback interface.
        if (hasFlowApi()) {
            val method = type(httpServiceClass).getMethod(name, *Array(arguments.size) { stringType })
            val flow = method.invoke(checkNotNull(service), *arguments) as? Flow<*>
                ?: error("O SDK Gwell não retornou um fluxo compatível.")
            val response = flow.first() ?: error("O serviço Gwell não retornou dados.")
            return@withTimeout Json.parseToJsonElement(response.toString()).jsonObject
        }
        suspendCancellableCoroutine { continuation ->
            val done = AtomicBoolean(false)
            val listener = type(callbackClass)
            val callback = Proxy.newProxyInstance(listener.classLoader, arrayOf(listener)) { proxy, method, args ->
                when (method.name) {
                    "onSuccess" -> { if (done.compareAndSet(false, true) && continuation.isActive) {
                        try { continuation.resume(Json.parseToJsonElement(args!![0].toString()).jsonObject) }
                        catch (e: Exception) { continuation.resumeWithException(e) }
                    }; null }
                    "onFail" -> { if (done.compareAndSet(false, true) && continuation.isActive)
                        continuation.resumeWithException(IllegalStateException("O serviço Gwell recusou a operação ou não respondeu.")); null }
                    "onStart" -> null
                    "toString" -> "EnterpriseGwellCallback"
                    "hashCode" -> System.identityHashCode(proxy)
                    "equals" -> proxy === args?.firstOrNull()
                    else -> null
                }
            }
            continuation.invokeOnCancellation { done.set(true) }
            try {
                val signature = Array<Class<*>>(arguments.size + 1) { if (it == arguments.size) listener else stringType }
                val args = arguments.map { it as Any }.toMutableList().apply { add(callback) }.toTypedArray()
                val api = type("com.tencentcs.iotvideo.accountmgr.HttpServiceBase")
                api.getMethod(name, *signature).invoke(checkNotNull(service), *args)
            } catch (e: Exception) {
                if (done.compareAndSet(false, true) && continuation.isActive)
                    continuation.resumeWithException(IllegalStateException("Falha ao chamar a API do SDK Gwell.", e))
            }
        }
    }

    suspend fun login(account: String, password: String, phoneArea: String? = null): List<GwellCamera> =
        withContext(Dispatchers.Main.immediate) {
            require(account.isNotBlank() && password.isNotEmpty())
            check(session == null) { "Encerre a sessão anterior." }
            val user = account.trim()
            val mode = when {
                '@' in user -> GwellHttpContract.LoginMode.EMAIL
                phoneArea != null -> GwellHttpContract.LoginMode.MOBILE
                user.all { it in '0'..'9' } -> GwellHttpContract.LoginMode.USER_ID
                else -> error("Informe ID numérico, e-mail ou telefone com DDI.")
            }
            // HTTP login and inventory must not depend on loading the media SDK.
            // A provisioned SDK can attach to the returned session for video.
            val registration = config["httpRegistration"] as? JsonObject
            val http = registration?.let { GwellHttpClient.fromRegistration(it, installationId, loginRegion()) }
            val opened = if (http != null) {
                http.login(mode, user, password, installationId, loginRegion(),
                    phoneArea.takeIf { mode == GwellHttpContract.LoginMode.MOBILE })
            } else {
                setup()
                val pwd = type("com.tencentcs.iotvideo.http.utils.HttpUtils").getMethod("md5", stringType)
                    .invoke(null, password) as String
                val (method, args) = when (mode) {
                    GwellHttpContract.LoginMode.EMAIL -> "emailLogin" to listOf(user, pwd, installationId)
                    GwellHttpContract.LoginMode.MOBILE -> "mobileLogin" to listOf(user, checkNotNull(phoneArea), pwd, installationId)
                    GwellHttpContract.LoginMode.USER_ID -> "userIdLogin" to listOf(user, pwd, installationId)
                }
                val requestArgs = if (hasFlowApi() || callbackLoginUsesRegion()) args + loginRegion() else args
                GwellResponse.session(request(method, *requestArgs.toTypedArray()))
            }
            session = opened
            httpSessionClient = http
            try {
                val httpCameras = if (http != null) refresh() else null
                if (http == null || sdkReady()) {
                    setup()
                    val mgr = checkNotNull(manager)
                    type(accountClass).getMethod("setAccessInfo", stringType, stringType).invoke(mgr, opened.accessId, opened.token)
                    GwellRegistration.resolve(type(initializerClass))
                        .invoke(checkNotNull(initializer), opened.accessId.toLong(), opened.token)
                    mediaRegistered = true
                }
                httpCameras ?: refresh()
            } catch (e: Throwable) {
                try { clearSession() } catch (_: Exception) {}
                throw e
            }
        }

    suspend fun refresh(): List<GwellCamera> = withContext(Dispatchers.Main.immediate) {
        val active = checkNotNull(session)
        val cameras = httpSessionClient?.inventoryPage(active) ?: GwellResponse.cameras(request("deviceList"))
        cameraIds = cameras.map { it.id }.toSet()
        cameras
    }

    fun openVideo(context: Context, camera: GwellCamera): GwellVideo {
        checkNotNull(session)
        check(mediaRegistered) { "A reprodução Yoosee ainda não está provisionada." }
        require(camera.id in cameraIds) { "Câmera não pertence ao inventário da sessão." }
        val playerClass = type("com.jwkj.iotvideo.player.LivePlayer")
        // The Kotlin default constructor of LivePlayer in 6.48 supplies 0 and 18.
        val player = if (playerWithChannelAndMode()) playerClass.getConstructor(stringType,
            Int::class.javaPrimitiveType, Int::class.javaPrimitiveType).newInstance(camera.id, 0, 18)
        else playerClass.getConstructor(stringType).newInstance(camera.id)
        try {
            val view = type("com.gw.player.render.GwVideoView").getConstructor(Context::class.java).newInstance(context) as View
            playerClass.getMethod("setVideoView", type("com.gw.player.render.view.IGwVideoView")).invoke(player, view)
            playerClass.getMethod("play", Long::class.javaPrimitiveType).invoke(player, 0L)
            return GwellVideo(view, player)
        } catch (e: Throwable) {
            try { playerClass.getMethod("shutdown").invoke(player) } catch (_: Exception) {}
            throw e
        }
    }

    suspend fun logout() = withContext(Dispatchers.Main.immediate) {
        try {
            val active = session
            if (active != null) {
                val http = httpSessionClient
                if (http != null) http.logout(active, installationId)
                else request("userLogout", installationId)
            }
        } finally { clearSession() }
    }

    fun clearSession() {
        session = null
        httpSessionClient = null
        mediaRegistered = false
        cameraIds = emptySet()
        try { initializer?.let { type(initializerClass).getMethod("unregister").invoke(it) } }
        finally {
            try { manager?.let { type(accountClass).getMethod("setAccessInfo", stringType, stringType).invoke(it, "", "") } }
            finally { service = null; manager = null; initializer = null }
        }
    }
}

internal class GwellVideo(val view: View, private val player: Any) : AutoCloseable {
    private var closed = false
    override fun close() {
        if (closed) return
        closed = true
        try { player.javaClass.getMethod("stop").invoke(player) }
        finally { player.javaClass.getMethod("shutdown").invoke(player) }
    }
}
