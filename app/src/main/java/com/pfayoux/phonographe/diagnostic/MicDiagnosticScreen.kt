package com.pfayoux.phonographe.diagnostic

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pfayoux.phonographe.ui.components.BackTopBar
import com.pfayoux.phonographe.ui.components.PrimaryButton
import com.pfayoux.phonographe.ui.components.SecondaryButton
import com.pfayoux.phonographe.ui.theme.Palette
import kotlinx.coroutines.launch

/**
 * Écran de diagnostic du micro (outil de développement, textes non traduits volontairement) :
 * liste les micros vus par Android, enregistre 10 s de trois façons et permet de réécouter.
 */
@Composable
fun MicDiagnosticScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val probe = remember { MicProbe(context) }
    val scope = rememberCoroutineScope()
    val results = remember { mutableStateListOf<MicProbe.Result>() }
    var running by remember { mutableStateOf<MicProbe.Strategy?>(null) }
    var elapsed by remember { mutableIntStateOf(0) }
    var level by remember { mutableIntStateOf(0) }
    var report by remember { mutableStateOf(probe.report(emptyList())) }
    var hasMic by remember {
        mutableStateOf(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasMic = it }
    val player = remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) { onDispose { player.value?.release() } }

    fun run(strategy: MicProbe.Strategy) {
        player.value?.release()
        player.value = null
        running = strategy
        scope.launch {
            val result = probe.record(strategy) { s, amp -> elapsed = s; level = amp }
            results.removeAll { it.strategy == strategy }
            results.add(result)
            report = probe.report(results)
            running = null
        }
    }

    Column(Modifier.fillMaxHeight()) {
        BackTopBar("Diagnostic micro", onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Appareils dans les oreilles, parle normalement pendant chaque essai de 10 s, téléphone posé loin de toi (ou dans une autre pièce) pour les essais « Appareils ».",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (!hasMic) {
                PrimaryButton("Autoriser le micro", onClick = { permission.launch(Manifest.permission.RECORD_AUDIO) })
            }
            MicProbe.Strategy.entries.forEach { strategy ->
                SecondaryButton(
                    text = if (running == strategy) "Enregistrement… ${elapsed + 1} s" else "Essai : ${strategy.label}",
                    onClick = { if (running == null && hasMic) run(strategy) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (running != null) {
                LinearProgressIndicator(
                    progress = { (level / 32767f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = Palette.Primary,
                    trackColor = Palette.ProgressTrack,
                )
            }
            results.forEach { r ->
                Row(
                    Modifier.fillMaxWidth().background(Palette.SurfaceSoft, RoundedCornerShape(16.dp)).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(r.strategy.label, style = MaterialTheme.typography.titleSmall)
                        Text("Utilisé : ${r.routed ?: "inconnu"}", style = MaterialTheme.typography.bodySmall)
                        Text("Pic ${r.peakAmplitude} · moyenne ${r.meanAmplitude}", style = MaterialTheme.typography.bodySmall)
                        r.error?.let { Text("Erreur : $it", style = MaterialTheme.typography.bodySmall, color = Palette.OnRecordContainer) }
                    }
                    r.file?.let { file ->
                        SecondaryButton("Écouter", onClick = {
                            player.value?.release()
                            player.value = MediaPlayer().apply {
                                setDataSource(file.path)
                                prepare()
                                start()
                            }
                        })
                    }
                }
            }
            SecondaryButton(
                text = "Copier le rapport",
                onClick = {
                    report = probe.report(results)
                    context.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("Diagnostic micro", report))
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(report, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}
