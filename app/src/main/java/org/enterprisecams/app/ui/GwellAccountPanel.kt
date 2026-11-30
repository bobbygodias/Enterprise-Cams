package org.enterprisecams.app.ui

import android.app.Application
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.enterprisecams.app.cloud.*

@Composable
internal fun GwellAccountPanel(
    visible: Boolean,
    cameras: List<GwellCamera>?,
    onCameras: (List<GwellCamera>?) -> Unit,
    selected: GwellCamera?,
    onSelected: (GwellCamera?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val client = remember { GwellSdkClient(context.applicationContext as Application) }
    val scope = rememberCoroutineScope()
    val provisioned = remember { client.isProvisioned() }
    var account by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var phoneLogin by remember { mutableStateOf(false) }
    var area by remember { mutableStateOf("55") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    DisposableEffect(client) {
        onDispose { runCatching { client.clearSession() } }
    }
    if (visible) Dialog(onDismissRequest = { if (!busy) { password = ""; onDismiss() } }) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Conta Yoosee", style = MaterialTheme.typography.headlineSmall)
                if (!provisioned) {
                    Text("Esta compilação não contém a configuração de integração necessária para autenticar no serviço Gwell.")
                } else if (cameras == null) {
                    Text("Entre com sua conta existente. A autenticação é realizada pelo serviço Gwell.")
                    OutlinedTextField(account, { account = it }, label = { Text("ID ou e-mail da conta") }, singleLine = true,
                        enabled = !busy, modifier = Modifier.fillMaxWidth())
                    Row { Checkbox(phoneLogin, { phoneLogin = it }, enabled = !busy); Text("Login por telefone") }
                    if (phoneLogin) OutlinedTextField(area, { area = it.filter(Char::isDigit).take(4) },
                        label = { Text("DDI") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = !busy, singleLine = true)
                    OutlinedTextField(password, { password = it }, label = { Text("Senha") },
                        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        enabled = !busy, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(enabled = !busy && account.isNotBlank() && password.isNotEmpty(), modifier = Modifier.fillMaxWidth(), onClick = {
                        val pass = password
                        password = ""
                        busy = true; error = null
                        scope.launch {
                            try { onCameras(client.login(account, pass, if (phoneLogin) area else null)) }
                            catch (_: kotlinx.coroutines.TimeoutCancellationException) { error = "O serviço não respondeu a tempo." }
                            catch (e: CancellationException) { throw e }
                            catch (_: Exception) { error = "Não foi possível autenticar e obter as câmeras no serviço Gwell." }
                            catch (_: LinkageError) { error = "Bibliotecas do SDK incompatíveis com este aparelho." }
                            finally { busy = false }
                        }
                    }) { Text("Entrar") }
                } else {
                    Text("Câmeras da conta")
                    if (!client.isMediaAvailable()) Text("Conta conectada. Reprodução de vídeo ainda indisponível nesta compilação.")
                    if (cameras.isEmpty()) Text("Nenhuma câmera retornada pelo fabricante.")
                    cameras.forEach { camera ->
                        OutlinedButton(onClick = { onSelected(camera); onDismiss() }, enabled = !busy && client.isMediaAvailable(), modifier = Modifier.fillMaxWidth()) { Text(camera.name) }
                    }
                    TextButton(enabled = !busy, onClick = {
                        busy = true; error = null
                        scope.launch {
                            try { onCameras(client.refresh()) }
                            catch (_: kotlinx.coroutines.TimeoutCancellationException) { error = "O serviço não respondeu a tempo." }
                            catch (e: CancellationException) { throw e }
                            catch (_: Exception) { error = "Não foi possível atualizar o inventário." }
                            finally { busy = false }
                        }
                    }) { Text("Atualizar") }
                    TextButton(enabled = !busy, onClick = {
                        busy = true
                        scope.launch {
                            try { client.logout() }
                            catch (_: kotlinx.coroutines.TimeoutCancellationException) { error = "O serviço não respondeu a tempo." }
                            catch (e: CancellationException) { throw e }
                            catch (_: Exception) { error = "Sessão local encerrada; saída remota não confirmada." }
                            finally { onSelected(null); onCameras(null); busy = false }
                        }
                    }) { Text("Sair da conta") }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                TextButton(enabled = !busy, onClick = { password = ""; onDismiss() }) { Text("Fechar") }
            }
        }
    }
    selected?.let { camera -> GwellLivePanel(client, camera, onDismiss = { onSelected(null) }) }
}

@Composable
private fun GwellLivePanel(client: GwellSdkClient, camera: GwellCamera, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var video by remember(camera) { mutableStateOf<GwellVideo?>(null) }
    var error by remember(camera) { mutableStateOf(false) }
    DisposableEffect(owner, camera) {
        fun release() { video?.let { runCatching { it.close() } }; video = null }
        fun start() {
            if (video != null) return
            try { video = client.openVideo(context, camera); error = false }
            catch (_: Exception) { error = true }
            catch (_: LinkageError) { error = true }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> start()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> release()
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) start()
        onDispose { owner.lifecycle.removeObserver(observer); release() }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(12.dp), shape = MaterialTheme.shapes.large) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(camera.name, style = MaterialTheme.typography.titleLarge)
                val active = video
                if (active != null) key(active) {
                    AndroidView(factory = { active.view }, modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f))
                } else Text(if (error) "Não foi possível iniciar o player Gwell." else "Conectando à câmera…")
                TextButton(onClick = onDismiss) { Text("Fechar vídeo") }
            }
        }
    }
}
