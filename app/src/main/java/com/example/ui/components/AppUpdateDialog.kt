package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.UiLanguage
import com.example.ui.theme.LocalFocusPalette
import com.example.update.AppUpdateInfo

@Composable
fun AppUpdateDialog(
    info: AppUpdateInfo,
    uiLanguage: UiLanguage,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit
) {
    val palette = LocalFocusPalette.current

    val title = when (uiLanguage) {
        UiLanguage.BANGLA -> "নতুন আপডেট পাওয়া গেছে! (v${info.versionName})"
        UiLanguage.BANGLISH -> "Notun Update Esheche! (v${info.versionName})"
        UiLanguage.ENGLISH -> "Update Available (v${info.versionName})"
    }
    val subtitle = when (uiLanguage) {
        UiLanguage.BANGLA -> "আপনার বর্তমান ভার্সন: v${BuildConfig.VERSION_NAME} → নতুন: v${info.versionName}। আপডেট করলে আপনার কোনো ডেটা, টাস্ক বা লগইন মুছে যাবে না।"
        UiLanguage.BANGLISH -> "Bortoman version: v${BuildConfig.VERSION_NAME} → Notun: v${info.versionName}. Update korle kono data, task ba login muche jabe na."
        UiLanguage.ENGLISH -> "Current: v${BuildConfig.VERSION_NAME} → New: v${info.versionName}. Your tasks, routines, and login stay safe when updating."
    }
    val updateLabel = when (uiLanguage) {
        UiLanguage.BANGLA -> "এখনই আপডেট করুন"
        UiLanguage.BANGLISH -> "Update Now"
        UiLanguage.ENGLISH -> "Update Now"
    }
    val laterLabel = when (uiLanguage) {
        UiLanguage.BANGLA -> "পরে"
        UiLanguage.BANGLISH -> "Pore"
        UiLanguage.ENGLISH -> "Later"
    }

    AlertDialog(
        onDismissRequest = { if (!info.forceUpdate) onLater() },
        containerColor = palette.card,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = null,
                    tint = palette.tealPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                if (info.releaseNotes.isNotBlank()) {
                    CommandGlassCard(
                        borderColor = palette.tealPrimary.copy(alpha = 0.28f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = info.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                }
                CommandPrimaryButton(
                    text = updateLabel,
                    icon = Icons.Default.SystemUpdate,
                    onClick = onUpdateNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("update_dialog_update_btn")
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            if (!info.forceUpdate) {
                TextButton(
                    onClick = onLater,
                    modifier = Modifier.testTag("update_dialog_later_btn")
                ) {
                    Text(laterLabel, color = palette.textSecondary)
                }
            }
        }
    )
}
