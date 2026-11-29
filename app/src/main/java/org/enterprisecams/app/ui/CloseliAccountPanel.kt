package org.enterprisecams.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.SurfaceView
import android.view.SurfaceHolder
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.enterprisecams.app.cloud.*
import java.util.UUID

@Composable
internal fun CloseliAccountPanel(
    visible: Boolean,
    cameras: List<CloseliCloudClient.Camera>?,
    onCameras: (List<CloseliCloudClient.Camera>?) -> Unit,
    selected: CloseliCloudClient.Camera?,
    onSelected: (CloseliCloudClient.Camera?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val client = remember { CloseliClientConfig.load(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var session by remember { mutableStateOf<CloseliCloudClient.Session?>(null) }
    val installationId = remember {
        val prefs = context.getSharedPreferences("closeli_installation", android.content.Context.MODE_PRIVATE)
        prefs.getString("id", null) ?: UUID.randomUUID().toString().also { prefs.edit().putString("id", it).apply() }
    }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    if (visible) Dialog(onDismissRequest = { if (!busy) { password = ""; onDismiss() } }) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Conta Hilevel", style = MaterialTheme.typography.headlineSmall)
                if (client == null) {
                    Text("A configuração de integração Closeli não está incluída nesta compilação.")
                } else if (session == null) {
                    OutlinedTextField(email, { email = it }, label = { Text("E-mail da conta") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        enabled = !busy, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(password, { password = it }, label = { Text("Senha") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !busy, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(enabled = !busy && email.isNotBlank() && password.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(), onClick = {
                            val pass = password; password = ""; busy = true; error = null
                            scope.launch {
                                try {
                                    val authenticated = client.login(email, pass, installationId)
                                    val inventory = client.cameras(authenticated)
                                    session = authenticated
                                    onCameras(inventory)
                                } catch (e: CancellationException) { throw e }
                                catch (_: Exception) { error = "Não foi possível acessar sua conta Hilevel." }
                                finally { busy = false }
                            }
                        }) { Text("Entrar") }
                } else {
                    Text("Câmeras da conta")
                    cameras.orEmpty().forEach { camera ->
                        OutlinedButton(enabled = !busy, onClick = { onSelected(camera); onDismiss() },
                            modifier = Modifier.fillMaxWidth()) { Text(camera.name) }
                    }
                    if (cameras.isNullOrEmpty()) Text("Nenhuma câmera retornada pela nuvem.")
                    TextButton(enabled = !busy, onClick = {
                        val active = session ?: return@TextButton
                        busy = true; error = null
                        scope.launch {
                            try { onCameras(client.cameras(active)) }
                            catch (e: CancellationException) { throw e }
                            catch (_: Exception) { error = "Não foi possível atualizar o inventário Hilevel." }
                            finally { busy = false }
                        }
                    }) { Text("Atualizar") }
                    TextButton(enabled = !busy, onClick = {
                        onSelected(null); onCameras(null); session = null; password = ""; error = null
                    }) { Text("Sair da conta") }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                TextButton(enabled = !busy, onClick = { password = ""; onDismiss() }) { Text("Fechar") }
            }
        }
    }
    val active = session
    if (client != null && active != null && selected != null) {
        CloseliVideoPanel(client, active, selected) { onSelected(null) }
    }
}

@Composable
private fun CloseliVideoPanel(client: CloseliCloudClient, session: CloseliCloudClient.Session,
                              camera: CloseliCloudClient.Camera, dismiss: () -> Unit) {
    val owner = LocalLifecycleOwner.current
    var frame by remember(camera) { mutableStateOf<Bitmap?>(null) }
    var error by remember(camera) { mutableStateOf(false) }
    var retry by remember(camera) { mutableIntStateOf(0) }
    var surface by remember(camera) { mutableStateOf<android.view.Surface?>(null) }
    var live by remember(camera) { mutableStateOf(false) }
    LaunchedEffect(owner, camera, retry, surface) {
        val target = surface ?: return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            frame = null; error = false; live = false
            val decoder = CloseliVideoDecoder(target)
            try {
                client.liveFrames(session, camera).collect { packet ->
                    val jpeg = CloseliRelayWire.jpegBytes(packet)
                    if (jpeg != null) {
                        val bitmap = withContext(Dispatchers.Default) { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size) }
                        if (bitmap != null) { frame = bitmap; live = true }
                    } else {
                        val rendered = withContext(Dispatchers.Default) { decoder.decode(packet) }
                        if (rendered) { frame = null; live = true }
                    }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = true; live = false }
            finally {
                withContext(NonCancellable + Dispatchers.Default) { decoder.close() }
                frame = null
            }
        }
    }
    Dialog(onDismissRequest = dismiss) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(camera.name, style = MaterialTheme.typography.titleLarge)
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                    AndroidView(factory = { context ->
                        SurfaceView(context).apply {
                            holder.addCallback(object : SurfaceHolder.Callback {
                                override fun surfaceCreated(holder: SurfaceHolder) { surface = holder.surface }
                                override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit
                                override fun surfaceDestroyed(holder: SurfaceHolder) { surface = null }
                            })
                        }
                    }, modifier = Modifier.fillMaxSize())
                    frame?.let { Image(it.asImageBitmap(), "Vídeo da câmera", Modifier.fillMaxSize()) }
                }
                if (!live) Text(if (error) "A transmissão Hilevel não pôde ser iniciada." else "Conectando à câmera…")
                if (error) TextButton(onClick = { retry++ }) { Text("Tentar novamente") }
                TextButton(onClick = dismiss) { Text("Fechar vídeo") }
            }
        }
    }
}
