package com.agon.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agon.app.ui.components.rememberAnnouncer
import com.agon.app.ui.components.rememberPlayerHaptics
import com.agon.app.ui.components.rememberReducedMotion
import com.agon.app.viewmodel.PlayerSession

/** Player preferences: high contrast, static background and haptics. */
@Composable
internal fun SettingsScreen(session: PlayerSession, onBack: () -> Unit) {
    val settings by session.settings.collectAsStateWithLifecycle()
    val reducedMotion = rememberReducedMotion()
    val haptics = rememberPlayerHaptics(settings.haptics)
    val announce = rememberAnnouncer()
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to player", tint = colors.onBackground)
            }
            Text("Settings", fontWeight = FontWeight.Bold, fontSize = 26.sp, color = colors.onBackground)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "PLAYER",
            fontSize = 12.sp,
            letterSpacing = 1.6.sp,
            fontWeight = FontWeight.Bold,
            color = colors.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        SettingsSwitch(
            title = "High contrast",
            description = "Stronger text, borders and darker gradients for readability.",
            checked = settings.highContrast,
            onCheckedChange = { value ->
                session.updateSettings { it.copy(highContrast = value) }
                haptics.confirm()
                announce(if (value) "High contrast on" else "High contrast off")
            },
        )
        SettingsSwitch(
            title = "Static background",
            description = if (reducedMotion) {
                "Reduced motion is on in system settings, so the background already stays still."
            } else {
                "Keep the artwork gradient still instead of letting it drift."
            },
            checked = settings.staticBackground || reducedMotion,
            enabled = !reducedMotion,
            onCheckedChange = { value ->
                session.updateSettings { it.copy(staticBackground = value) }
                haptics.confirm()
                announce(if (value) "Static background on" else "Static background off")
            },
        )
        SettingsSwitch(
            title = "Haptic feedback",
            description = "Vibrate on play, skip, shuffle, repeat and artwork actions.",
            checked = settings.haptics,
            onCheckedChange = { value ->
                session.updateSettings { it.copy(haptics = value) }
                if (value) haptics.confirm()
                announce(if (value) "Haptics on" else "Haptics off")
            },
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Player settings are stored separately from the Lyrics page, which keeps its own background and colors.",
            color = colors.onSurfaceVariant,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                color = if (enabled) colors.onBackground else colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(3.dp))
            Text(text = description, color = colors.onSurfaceVariant, fontSize = 14.sp, lineHeight = 19.sp)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
        )
    }
}
