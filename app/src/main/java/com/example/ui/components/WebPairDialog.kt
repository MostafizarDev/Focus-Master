package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.UiLanguage
import com.example.sync.ActiveLinkQrSession
import com.example.sync.WebPairManager
import com.example.ui.theme.LocalFocusPalette
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.launch

@Composable
fun WebPairDialog(
    state: MainUiState,
    displayName: String,
    uiLanguage: UiLanguage,
    isSignedIn: Boolean = true,
    onSignInGoogle: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val scope = rememberCoroutineScope()
    val linkedDevices by WebPairManager.linkedDevicesFlow.collectAsStateWithLifecycle()

    var currentSession by remember { mutableStateOf<ActiveLinkQrSession?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    suspend fun generateFreshCode() {
        isLoading = true
        errorMsg = null
        val oldIds = linkedDevices.filter { !it.isConnected }.map { it.sessionId }
        oldIds.forEach { WebPairManager.revokeDevice(context, it) }
        val res = WebPairManager.createLinkedDevice(context, state, displayName)
        res.onSuccess { created ->
            currentSession = created
        }.onFailure { err ->
            errorMsg = err.message ?: "Failed to create secret code."
        }
        isLoading = false
    }

    LaunchedEffect(isSignedIn) {
        if (!isSignedIn) {
            currentSession = null
            errorMsg = null
            isLoading = false
            return@LaunchedEffect
        }
        WebPairManager.emitSummaries(context)
        val existing = WebPairManager.getLatestSession(context)
        if (existing != null) {
            currentSession = existing
        } else {
            generateFreshCode()
        }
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
                Icon(Icons.Default.Key, contentDescription = null, tint = palette.tealPrimary, modifier = Modifier.size(22.dp))
                Text("Secret Code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    !isSignedIn -> {
                        Text(
                            text = if (uiLanguage == UiLanguage.BANGLA) {
                                "Secret Code তৈরি করতে আগে Google দিয়ে সাইন-ইন করুন। সাইন-ইন করার পর এখানে আপনার কোডটি চলে আসবে।"
                            } else {
                                "Sign in with Google once to unlock your Secret Code. Your code will appear right here after sign-in."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        CommandPrimaryButton(
                            text = if (uiLanguage == UiLanguage.BANGLA) "Google দিয়ে সাইন-ইন করুন" else "Sign In with Google",
                            icon = Icons.Default.CloudUpload,
                            onClick = onSignInGoogle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pair_signin_required_btn")
                        )
                    }
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.surface, RoundedCornerShape(14.dp))
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = palette.tealPrimary, modifier = Modifier.size(28.dp))
                        }
                    }
                    errorMsg != null -> {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.crimsonError,
                            textAlign = TextAlign.Center
                        )
                    }
                    currentSession != null -> {
                        val active = currentSession!!
                        Surface(
                            color = palette.surface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = active.formattedCode,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.8.sp,
                                color = palette.tealPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp)
                                    .testTag("pair_temp_key_text")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CommandPrimaryButton(
                                text = "Copy",
                                icon = Icons.Default.ContentCopy,
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Secret Code", active.formattedCode))
                                    Toast.makeText(context, "Copied!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pair_copy_key_btn")
                            )
                            CommandTonalButton(
                                text = "New Code",
                                icon = Icons.Default.Refresh,
                                accent = palette.emeraldSuccess,
                                onClick = { scope.launch { generateFreshCode() } },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pair_refresh_key_btn")
                            )
                        }
                    }
                }

                val connected = linkedDevices.filter { it.isConnected }
                if (connected.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.surface, RoundedCornerShape(10.dp))
                            .padding(start = 12.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (uiLanguage == UiLanguage.BANGLA) "Web চালু আছে (${connected.size})" else "Web Active (${connected.size})",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.emeraldSuccess,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(
                            onClick = {
                                scope.launch {
                                    WebPairManager.revokeAllDevices(context)
                                    currentSession = null
                                    Toast.makeText(context, "Web logged out.", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.testTag("pair_logout_all_btn")
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = "Log out Web", tint = palette.crimsonError, modifier = Modifier.size(18.dp))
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
