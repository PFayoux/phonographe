package com.pfayoux.phonographe.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pfayoux.phonographe.R
import com.pfayoux.phonographe.ui.components.FillScrollColumn
import com.pfayoux.phonographe.ui.components.PrimaryButton
import com.pfayoux.phonographe.ui.components.SecondaryButton
import com.pfayoux.phonographe.ui.components.SoftCard
import com.pfayoux.phonographe.ui.theme.Palette

/** Où en est une autorisation. */
enum class PermissionStatus {
    Granted,

    /** Pas encore accordée : Android peut encore la demander. */
    Askable,

    /** Refusée pour de bon : seuls les réglages Android peuvent l'accorder. */
    Blocked,
}

data class PermissionsState(val microphone: PermissionStatus, val notifications: PermissionStatus)

/**
 * Les deux autorisations. Affiché à chaque ouverture tant que le micro n'est pas autorisé ;
 * les notifications ne bloquent pas : « Continuer » ne dépend que du micro.
 */
@Composable
fun PermissionsScreen(
    permissions: PermissionsState,
    onRequestMicrophone: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onContinue: () -> Unit,
) {
    FillScrollColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp)) {
        Text(
            stringResource(R.string.permissions_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.permissions_lead), style = MaterialTheme.typography.bodyLarge, color = Palette.TextSecondary)
        PermissionCard(
            icon = Icons.Rounded.Mic,
            title = stringResource(R.string.permission_mic_title),
            body = stringResource(R.string.permission_mic_body),
            status = permissions.microphone,
            onRequest = onRequestMicrophone,
            onOpenAppSettings = onOpenAppSettings,
        )
        PermissionCard(
            icon = Icons.Rounded.Notifications,
            title = stringResource(R.string.permission_notifications_title),
            body = stringResource(R.string.permission_notifications_body),
            status = permissions.notifications,
            onRequest = onRequestNotifications,
            onOpenAppSettings = onOpenAppSettings,
        )
        Spacer(Modifier.weight(1f))
        PrimaryButton(
            text = stringResource(R.string.action_continue),
            onClick = onContinue,
            enabled = permissions.microphone == PermissionStatus.Granted,
        )
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    body: String,
    status: PermissionStatus,
    onRequest: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    SoftCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Palette.TextSecondary)
        when (status) {
            PermissionStatus.Granted -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = Palette.Ok, modifier = Modifier.size(22.dp))
                Text(stringResource(R.string.permission_granted), style = MaterialTheme.typography.labelMedium, color = Palette.Ok)
            }
            PermissionStatus.Askable -> SecondaryButton(stringResource(R.string.action_allow), onClick = onRequest)
            PermissionStatus.Blocked -> SecondaryButton(stringResource(R.string.permission_open_settings), onClick = onOpenAppSettings)
        }
    }
}
