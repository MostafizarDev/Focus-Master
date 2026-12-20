package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.sync.SyncUserProfile
import com.example.ui.theme.LocalFocusPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun upgradeGooglePhotoUrl(raw: String?): String? {
    val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return trimmed
        .replace("=s96-c", "=s256-c")
        .replace("/s96-c/", "/s256-c/")
}

fun focusRankForScore(score: Int): String = when {
    score >= 85 -> "Grandmaster"
    score >= 70 -> "Disciplined"
    score >= 50 -> "Steady"
    score >= 25 -> "Rising"
    else -> "Starter"
}

/**
 * Circular Google profile avatar with a crisp monogram/icon fallback layered underneath
 * so offline or slow image loads never render a blank circle.
 */
@Composable
fun GoogleProfileAvatar(
    photoUrl: String?,
    displayName: String?,
    email: String?,
    sizeDp: Int,
    isSignedIn: Boolean,
    showVerifiedDot: Boolean = false,
    dotRingColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusPalette.current
    val resolvedPhoto = remember(photoUrl) { upgradeGooglePhotoUrl(photoUrl) }
    val ringBrush = if (isSignedIn) {
        Brush.linearGradient(listOf(palette.tealPrimary, palette.emeraldSuccess))
    } else {
        Brush.linearGradient(listOf(palette.outline, palette.outline.copy(alpha = 0.7f)))
    }
    val initial = remember(displayName, email) {
        (displayName?.takeIf { it.isNotBlank() } ?: email?.takeIf { it.isNotBlank() } ?: "F")
            .trim()
            .firstOrNull()
            ?.uppercase() ?: "F"
    }

    Box(modifier = modifier.size(sizeDp.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            palette.tealPrimary.copy(alpha = 0.22f),
                            palette.blueSecondary.copy(alpha = 0.22f)
                        )
                    )
                )
                .border(if (sizeDp >= 48) 2.dp else 1.5.dp, ringBrush, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isSignedIn) {
                Text(
                    text = initial,
                    style = if (sizeDp >= 52) MaterialTheme.typography.headlineSmall
                    else if (sizeDp >= 40) MaterialTheme.typography.titleMedium
                    else MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.tealPrimary
                )
            } else {
                Icon(
                    imageVector = Icons.Default.AccountCircle,
                    contentDescription = null,
                    tint = palette.tealPrimary,
                    modifier = Modifier.size((sizeDp * 0.68f).dp)
                )
            }
            if (!resolvedPhoto.isNullOrBlank()) {
                AsyncImage(
                    model = resolvedPhoto,
                    contentDescription = "Profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (sizeDp >= 48) 2.dp else 1.5.dp)
                        .clip(CircleShape)
                )
            }
        }
        if (showVerifiedDot && isSignedIn) {
            val dotSize = if (sizeDp >= 52) 15.dp else 10.dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(palette.emeraldSuccess)
                    .border(2.dp, dotRingColor ?: palette.card, CircleShape)
            )
        }
    }
}

@Composable
fun ProfileQuickDialog(
    profile: SyncUserProfile?,
    focusScore: Int,
    streakDays: Int,
    todayFocusMinutes: Int,
    lastCloudSyncAtMillis: Long,
    isSyncing: Boolean,
    onDismiss: () -> Unit,
    onSignInGoogle: () -> Unit,
    onBackupNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val palette = LocalFocusPalette.current
    val context = LocalContext.current
    val rank = remember(focusScore) { focusRankForScore(focusScore) }
    val lastSyncLabel = remember(lastCloudSyncAtMillis) {
        if (lastCloudSyncAtMillis > 0L) {
            "Last backup: " + SimpleDateFormat("MMM dd, hh:mm a", Locale.US)
                .format(Date(lastCloudSyncAtMillis))
        } else {
            "Not backed up yet"
        }
    }
    val displayName = profile?.displayName?.takeIf { it.isNotBlank() }
        ?: if (profile != null) "Focus Master Member" else "Guest Profile"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        shape = RoundedCornerShape(22.dp),
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GoogleProfileAvatar(
                    photoUrl = profile?.photoUrl,
                    displayName = profile?.displayName,
                    email = profile?.email,
                    sizeDp = 72,
                    isSignedIn = profile != null,
                    showVerifiedDot = true,
                    dotRingColor = palette.card
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        if (profile != null) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = "Verified Google account",
                                tint = palette.emeraldSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = profile?.email?.takeIf { it.isNotBlank() }
                            ?: "Sign in with Google to sync & back up your progress",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(text = rank, accent = palette.tealPrimary)
                    StatusPill(
                        text = if (profile != null) "Google Connected" else "Local Only",
                        accent = if (profile != null) palette.emeraldSuccess else palette.blueSecondary,
                        icon = if (profile != null) Icons.Default.CloudDone else null
                    )
                }

                Surface(
                    color = palette.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, palette.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStatColumn(label = "Score", value = "$focusScore/100", accent = palette.tealPrimary)
                        ProfileStatColumn(label = "Streak", value = "${streakDays}d", accent = palette.amberWarning)
                        ProfileStatColumn(label = "Focus", value = "${todayFocusMinutes}m", accent = palette.blueSecondary)
                    }
                }

                if (profile != null) {
                    Text(
                        text = lastSyncLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }

                HorizontalDivider(color = palette.outline.copy(alpha = 0.45f))

                if (profile == null) {
                    CommandPrimaryButton(
                        text = "Sign in with Google",
                        icon = Icons.Default.CloudUpload,
                        loading = isSyncing,
                        onClick = {
                            onDismiss()
                            onSignInGoogle()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_dialog_signin_btn")
                    )
                } else {
                    CommandPrimaryButton(
                        text = "Backup Now",
                        icon = Icons.Default.CloudUpload,
                        loading = isSyncing,
                        onClick = onBackupNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_dialog_backup_btn")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CommandTonalButton(
                        text = "Share",
                        icon = Icons.Default.Share,
                        accent = palette.blueSecondary,
                        onClick = {
                            val shareText = buildString {
                                append("Focus Master — $displayName ($rank)\n")
                                append("Focus Score: $focusScore/100\n")
                                append("Streak: $streakDays days\n")
                                append("Focused Today: ${todayFocusMinutes}m")
                            }
                            runCatching {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Focus Progress"))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_dialog_share_btn")
                    )
                    CommandTonalButton(
                        text = "Settings",
                        icon = Icons.Default.Settings,
                        accent = palette.tealPrimary,
                        onClick = {
                            onDismiss()
                            onOpenSettings()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_dialog_settings_btn")
                    )
                }

                if (profile != null) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onSignOut()
                        },
                        modifier = Modifier.testTag("profile_dialog_signout_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = null,
                            tint = palette.crimsonError,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.size(6.dp))
                        Text("Sign Out", color = palette.crimsonError, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Spacer(Modifier.height(0.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun ProfileStatColumn(label: String, value: String, accent: Color) {
    val palette = LocalFocusPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
    }
}
