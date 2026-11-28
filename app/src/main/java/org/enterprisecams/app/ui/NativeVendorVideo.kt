package org.enterprisecams.app.ui

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import org.enterprisecams.app.cloud.NativeVendorPlayback

/** Owns the SDK view lifetime, not the manufacturer's login session. */
private class NativePlaybackMount(private val playback: NativeVendorPlayback) {
    private var released = false

    fun create(context: Context): View {
        check(!released)
        return playback.createView(context).also { check(it.parent == null) }
    }

    fun release() {
        if (released) return
        released = true
        try { playback.release() }
        catch (_: Exception) { /* SDK error must not leak a token or crash navigation. */ }
        catch (_: LinkageError) { /* An unavailable SDK must not crash navigation. */ }
    }
}

@Composable
internal fun NativeVendorVideo(playback: NativeVendorPlayback) {
    key(playback) {
        val mount = remember { NativePlaybackMount(playback) }
        var failed by remember { mutableStateOf(false) }
        DisposableEffect(mount) {
            onDispose { mount.release() }
        }
        Column {
            AndroidView(
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                factory = { context ->
                    try {
                        mount.create(context)
                    } catch (_: Exception) {
                        failed = true
                        mount.release()
                        FrameLayout(context)
                    } catch (_: LinkageError) {
                        failed = true
                        mount.release()
                        FrameLayout(context)
                    }
                }
            )
            if (failed) {
                Text(
                    "Não foi possível iniciar o vídeo P2P. Encerre o vídeo e tente novamente.",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
