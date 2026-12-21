package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.UiLanguage
import com.example.sync.ActivePairSession
import com.example.sync.WebPairManager
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WebPairDialog(
    state: MainUiState,
    displayName: String,
    uiLanguage: UiLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val scope = rememberCoroutineScope()

    var session by remember { mutableStateOf<ActivePairSession?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var remainingSec by remember { mutableLongStateOf(0L) }

    suspend fun generateNewSession() {
        val oldId = session?.sessionId
        isLoading = true
        errorMsg = null
        if (oldId != null) {
            WebPairManager.deletePairSession(context, oldId)
        }
        val res = WebPairManager.createPairSession(context, state, displayName)
        res.onSuccess { created ->
            session = created
            remainingSec = ((created.expiresAtMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
        }.onFailure { err ->
            errorMsg = err.message ?: "Failed to generate pairing session."
        }
        isLoading = false
    }

    LaunchedEffect(Unit) {
        generateNewSession()
    }

    LaunchedEffect(session?.sessionId) {
        val active = session ?: return@LaunchedEffect
        while (true) {
            val left = ((active.expiresAtMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            remainingSec = left
            if (left <= 0L) break
            delay(1000L)
        }
    }

    val title = when (uiLanguage) {
        UiLanguage.BANGLA -> "PC / Web কানেক্ট করুন (QR ও Temp Key)"
        UiLanguage.BANGLISH -> "Connect PC / Web (QR & Temp Key)"
        UiLanguage.ENGLISH -> "Connect PC / Web (QR & Temp Key)"
    }
    val guideText = when (uiLanguage) {
        UiLanguage.BANGLA -> "ফোনের ক্যামেরা দিয়ে QR স্ক্যান করুন অথবা PC-তে focusmaster-app.vercel.app/dashboard.html খুলে নিচের ১০-অক্ষরের অস্থায়ী কোডটি লিখুন।"
        UiLanguage.BANGLISH -> "Camera diye QR scan korun ba PC-te focusmaster-app.vercel.app/dashboard.html khule nicher 10-char temporary key ti likhun."
        UiLanguage.ENGLISH -> "Scan this QR code or open focusmaster-app.vercel.app/dashboard.html on your PC and enter the temporary key below."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.QrCode2, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(24.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = guideText,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .size(190.dp)
                                .background(palette.surface, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = palette.tealPrimary)
                        }
                    }
                    errorMsg != null -> {
                        CommandGlassCard(borderColor = palette.crimsonError.copy(alpha = 0.5f)) {
                            Text(
                                text = errorMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.crimsonError,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    session != null -> {
                        val active = session!!
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.size(204.dp)
                        ) {
                            Image(
                                bitmap = active.qrBitmap.asImageBitmap(),
                                contentDescription = "QR code to connect Focus Master web dashboard",
                                modifier = Modifier.padding(10.dp)
                            )
                        }

                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = active.formattedCode,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.5.sp,
                                    color = palette.tealPrimary,
                                    modifier = Modifier.testTag("pair_temp_key_text")
                                )
                                val mins = remainingSec / 60
                                val secs = remainingSec % 60
                                val expiryLabel = if (remainingSec > 0L) {
                                    "AES-256 Encrypted • Expires in %02d:%02d".format(mins, secs)
                                } else {
                                    "Expired — tap Refresh Key"
                                }
                                Text(
                                    text = expiryLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (remainingSec > 60L) palette.emeraldSuccess else palette.amberWarning
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CommandTonalButton(
                                text = "Copy Key",
                                icon = Icons.Default.ContentCopy,
                                accent = palette.tealPrimary,
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Focus Master Temp Key", active.formattedCode))
                                    Toast.makeText(context, "Temp key copied!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pair_copy_key_btn")
                            )
                            CommandTonalButton(
                                text = "Share Link",
                                icon = Icons.Default.Share,
                                accent = palette.blueSecondary,
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Focus Master Web Access (expires in 10 min)\nKey: ${active.formattedCode}\n${active.pairUrl}"
                                        )
                                    }
                                    runCatching { context.startActivity(Intent.createChooser(intent, "Send Pairing Link")) }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pair_share_link_btn")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CommandTonalButton(
                                text = "Refresh",
                                icon = Icons.Default.Refresh,
                                accent = palette.emeraldSuccess,
                                onClick = { scope.launch { generateNewSession() } },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pair_refresh_key_btn")
                            )
                            CommandTonalButton(
                                text = "Disconnect",
                                icon = Icons.Default.DeleteOutline,
                                accent = palette.crimsonError,
                                onClick = {
                                    scope.launch {
                                        WebPairManager.deletePairSession(context, active.sessionId)
                                        Toast.makeText(context, "Temp key revoked.", Toast.LENGTH_SHORT).show()
                                        onDismiss()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pair_disconnect_btn")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
