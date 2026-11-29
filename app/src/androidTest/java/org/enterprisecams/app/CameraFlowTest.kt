package org.enterprisecams.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.enterprisecams.app.data.CameraRepository
import org.enterprisecams.app.data.HubState
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CameraFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before fun reset() {
        runBlocking { CameraRepository(context).update { HubState() } }
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Suas câmeras, no mesmo lugar.").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test fun launcherUsesProjectBadgeAndAccountIsAccessibleFromHome() {
        val app = context.applicationInfo
        Assert.assertEquals(R.drawable.enterprise_badge, app.icon)
        rule.onNodeWithText("Conectar conta Yoosee").performScrollTo().performClick()
        rule.onNodeWithText("Conta Yoosee").assertExists()
        rule.onNodeWithText("Fechar").performClick()
        rule.onNodeWithText("Conectar conta Yoosee").assertExists()
    }

    @Test fun hilevelAccountIsAccessibleWithoutManualStreamUrl() {
        rule.onNodeWithText("Conectar conta Hilevel").performScrollTo().performClick()
        rule.onNodeWithText("Conta Hilevel").assertExists()
        rule.onNodeWithText("Fechar").performClick()
    }

    @Test fun manufacturerSelectionDoesNotRequireOrLaunchVendorApp() {
        rule.onNodeWithText("Adicionar câmera").performScrollTo().performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Nome da câmera").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Nome da câmera").performScrollTo().performTextInput("Portão")
        rule.onNodeWithText("Yoosee", useUnmergedTree = true).performScrollTo().performClick()
        rule.onNodeWithText("Continuar").performScrollTo().performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Integração direta com Yoosee ainda não disponível nesta compilação. Seu cadastro permanece como rascunho.").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Abrir Yoosee").assertDoesNotExist()
        rule.onNodeWithText("Instalar Yoosee").assertDoesNotExist()
        rule.onNodeWithText("Concluí a configuração").assertDoesNotExist()
        rule.onNodeWithContentDescription("Voltar ao painel").performClick()
        rule.onNodeWithText("Continuar cadastro").performScrollTo().performClick()
        rule.onNodeWithText("Portão").assertExists()
    }
}
