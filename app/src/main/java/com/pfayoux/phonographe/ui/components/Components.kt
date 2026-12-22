package com.pfayoux.phonographe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pfayoux.phonographe.R
import com.pfayoux.phonographe.recording.Mic
import com.pfayoux.phonographe.ui.theme.Palette

/** Barre de titre de l'écran principal : titre et actions à droite. */
@Composable
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun MainTopBar(title: String, onTitleLongPress: () -> Unit = {}, actions: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(64.dp).padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f).combinedClickable(onClick = {}, onLongClick = onTitleLongPress),
        )
        actions()
    }
}

/** Barre de titre des écrans secondaires : retour puis titre. */
@Composable
fun BackTopBar(title: String, onBack: () -> Unit, backLabel: String = stringResource(R.string.cd_back)) {
    Row(
        Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = backLabel)
        }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
    }
}

/**
 * Colonne qui défile si le contenu dépasse (grandes polices), et qui sinon remplit l'écran :
 * un `Modifier.weight(1f)` dans [content] pousse alors la suite vers le bas.
 */
@Composable
fun FillScrollColumn(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    spacing: Dp = 16.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val minHeight = maxHeight
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = minHeight)
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing),
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }
}

/** Bordure pointillée : signe distinctif du micro du téléphone, en plus de la couleur. */
fun Modifier.dashedBorder(color: Color, width: Dp, radius: Dp): Modifier = drawBehind {
    val stroke = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius.toPx() - stroke / 2),
        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
    )
}

/** Fond et bordure d'un élément qui désigne un micro : plein bleu pour les appareils, pointillé brun pour le téléphone. */
fun Modifier.micSurface(mic: Mic, shape: Shape, radius: Dp): Modifier = when (mic) {
    Mic.HearingAids -> background(Palette.PrimaryContainer, shape).border(2.dp, Palette.Primary, shape)
    Mic.Phone -> background(Palette.PhoneContainer, shape).dashedBorder(Palette.Phone, 2.dp, radius)
}

fun micIcon(mic: Mic): ImageVector = when (mic) {
    Mic.HearingAids -> Icons.Rounded.Hearing
    Mic.Phone -> Icons.Rounded.Smartphone
}

/** Pastille compacte du micro actif (transcription, liste). */
@Composable
fun MicChip(mic: Mic, label: String, modifier: Modifier = Modifier, icon: ImageVector = micIcon(mic)) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier.heightIn(min = 36.dp).micSurface(mic, shape, 18.dp).padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 15.sp),
            color = if (mic == Mic.HearingAids) Palette.OnPrimaryContainer else Palette.OnPhoneContainer,
        )
    }
}

/** Pastille rouge « Enregistrement en cours » ou chronomètre, avec son point blanc. */
@Composable
fun LivePill(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.heightIn(min = 36.dp).background(Palette.Record, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(10.dp).background(Color.White, CircleShape))
        Text(text, style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

/** Bouton principal plein, pleine largeur (Continuer, Commencer). */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Palette.Primary, contentColor = Color.White),
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

/** Bouton secondaire : fond blanc, bordure bleue de 2 dp. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    minHeight: Dp = 48.dp,
    textSize: Int = 16,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = minHeight),
        shape = RoundedCornerShape(minHeight / 2),
        border = BorderStroke(2.dp, Palette.Primary),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Palette.PrimaryText),
        contentPadding = PaddingValues(horizontal = 18.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
        }
        Text(text, fontSize = textSize.sp, fontWeight = FontWeight.Bold)
    }
}

/** Carte grise arrondie (aide, autorisations, éléments de liste). */
@Composable
fun SoftCard(modifier: Modifier = Modifier, spacing: Dp = 10.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().background(Palette.SurfaceSoft, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}
