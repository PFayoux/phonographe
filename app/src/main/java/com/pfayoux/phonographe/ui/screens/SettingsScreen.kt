package com.pfayoux.phonographe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pfayoux.phonographe.R
import com.pfayoux.phonographe.recording.MicPreference
import com.pfayoux.phonographe.recording.Settings
import com.pfayoux.phonographe.ui.components.BackTopBar
import com.pfayoux.phonographe.ui.components.FillScrollColumn
import com.pfayoux.phonographe.ui.components.SecondaryButton
import com.pfayoux.phonographe.ui.theme.Palette
import com.pfayoux.phonographe.ui.theme.SectionLabelStyle

@Composable
fun SettingsScreen(
    settings: Settings,
    saveFolder: String,
    onBack: () -> Unit,
    onMicPreferenceChange: (MicPreference) -> Unit,
    onVibrationsChange: (Boolean) -> Unit,
) {
    Column(Modifier.fillMaxHeight()) {
        BackTopBar(stringResource(R.string.settings_title), onBack)
        FillScrollColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp), spacing = 8.dp) {
            Text(
                stringResource(R.string.settings_mic_section).uppercase(),
                style = SectionLabelStyle,
                color = Palette.TextTertiary,
                modifier = Modifier.padding(top = 4.dp).semantics { heading() },
            )
            Column(Modifier.selectableGroup()) {
                MicOption(MicPreference.HearingAids, R.string.pref_aids, R.string.pref_aids_desc, settings.micPreference, onMicPreferenceChange)
                MicOption(MicPreference.Phone, R.string.pref_phone, R.string.pref_phone_desc, settings.micPreference, onMicPreferenceChange)
            }
            Divider()
            SwitchRow(R.string.settings_vibrations, R.string.settings_vibrations_desc, settings.vibrations, onVibrationsChange)
            Divider()
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_folder), style = MaterialTheme.typography.titleSmall)
                    Text(saveFolder, style = MaterialTheme.typography.bodySmall, color = Palette.TextTertiary)
                }
            }
        }
    }
}

@Composable
private fun MicOption(
    value: MicPreference,
    title: Int,
    description: Int,
    selected: MicPreference,
    onSelect: (MicPreference) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = value == selected, role = Role.RadioButton, onClick = { onSelect(value) })
            .padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) {
            RadioButton(
                selected = value == selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(selectedColor = Palette.Primary, unselectedColor = Palette.Outline),
            )
        }
        Column {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(description), style = MaterialTheme.typography.bodySmall, color = Palette.TextTertiary, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun SwitchRow(title: Int, description: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(description), style = MaterialTheme.typography.bodySmall, color = Palette.TextTertiary)
        }
        AppSwitch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Palette.Divider))
}
