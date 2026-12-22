package com.pfayoux.phonographe.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import com.android.resources.ScreenRatio
import com.android.resources.ScreenSize
import com.pfayoux.phonographe.ui.screens.PermissionStatus
import com.pfayoux.phonographe.ui.screens.RecordActions
import com.pfayoux.phonographe.ui.screens.RecordScreen
import com.pfayoux.phonographe.ui.theme.PhonographeTheme
import org.junit.Rule
import org.junit.Test

/**
 * Captures de tous les écrans sur le téléphone de référence : Pixel 10, réglages d'affichage par défaut.
 * `./gradlew :app:recordPaparazziDebug` puis regarder app/src/test/snapshots/images.
 */
class ScreensSnapshotTest {

    companion object {
        /** Pixel 10 : 1080 × 2424 px, densité 420 dpi, soit environ 411 × 923 dp. */
        val PIXEL_10 = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 2424,
            xdpi = 422,
            ydpi = 422,
            density = Density.create(420),
            size = ScreenSize.NORMAL,
            ratio = ScreenRatio.LONG,
            locale = "fr",
        )

        /** Paparazzi ne dessine pas les barres système : on réserve leur place (barre d'état, barre de gestes). */
        val STATUS_BAR = 52.dp
        val GESTURE_BAR = 24.dp
    }

    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = PIXEL_10, maxPercentDifference = 0.1)

    private fun snap(screen: String, content: @Composable () -> Unit) {
        paparazzi.snapshot(screen) {
            PhonographeTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.padding(top = STATUS_BAR, bottom = GESTURE_BAR)) { content() }
                }
            }
        }
    }

    @Test
    fun recordStates() {
        Samples.recordStates.forEach { (state, value) -> snap("record_$state") { RecordScreen(value, RecordActions()) } }
    }

    @Test
    fun permissions() {
        snap("permissions_a_demander") { SamplePermissions(PermissionStatus.Askable, PermissionStatus.Askable) }
        snap("permissions_micro_accorde") { SamplePermissions(PermissionStatus.Granted, PermissionStatus.Askable) }
        snap("permissions_bloquees") { SamplePermissions(PermissionStatus.Blocked, PermissionStatus.Blocked) }
    }

    @Test
    fun recordings() = snap("recordings") { SampleRecordings() }

    // La boîte de dialogue de suppression n'est pas capturée : Paparazzi ne sait pas dessiner les fenêtres de dialogue.

    @Test
    fun player() = snap("player") { SamplePlayer() }

    @Test
    fun settings() = snap("settings") { SampleSettings() }
}
