package org.enterprisecams.app

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.enterprisecams.app.cloud.NativeVendorPlayback
import org.enterprisecams.app.ui.NativeVendorVideo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class NativeVendorVideoTest {
    @get:Rule val rule = createComposeRule()

    private class Playback(private val fail: Boolean = false) : NativeVendorPlayback {
        val creates = AtomicInteger()
        val releases = AtomicInteger()
        override fun createView(context: Context): View {
            creates.incrementAndGet()
            if (fail) error("synthetic SDK failure")
            return FrameLayout(context)
        }
        override fun release() { releases.incrementAndGet() }
    }

    @Test fun mountsNativeViewAndReleasesOnSwitchAndClose() {
        val first = Playback()
        val second = Playback()
        val selected = mutableStateOf<Playback?>(first)
        rule.setContent { selected.value?.let { NativeVendorVideo(it) } }
        rule.runOnIdle {
            assertEquals(1, first.creates.get())
            assertEquals(0, first.releases.get())
            selected.value = second
        }
        rule.runOnIdle {
            assertEquals(1, first.releases.get())
            assertEquals(1, second.creates.get())
            selected.value = null
        }
        rule.runOnIdle { assertEquals(1, second.releases.get()) }
    }

    @Test fun sdkMountFailureReleasesOnceAndShowsError() {
        val broken = Playback(fail = true)
        val show = mutableStateOf(true)
        rule.setContent { if (show.value) NativeVendorVideo(broken) }
        rule.onNodeWithText("Não foi possível iniciar o vídeo P2P. Encerre o vídeo e tente novamente.").assertIsDisplayed()
        rule.runOnIdle {
            assertEquals(1, broken.creates.get())
            assertEquals(1, broken.releases.get())
            show.value = false
        }
        rule.runOnIdle { assertEquals(1, broken.releases.get()) }
    }
}
