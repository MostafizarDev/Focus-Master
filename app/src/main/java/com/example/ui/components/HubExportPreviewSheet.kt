package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.export.ExportPreviewPayload
import com.example.export.PersonalHubExportHelper
import com.example.ui.theme.LocalFocusPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubExportPreviewSheet(
    payload: ExportPreviewPayload,
    isBn: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusPalette.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var busy by remember { mutableStateOf(false) }

    val imageBitmap = remember(payload.bitmap) { payload.bitmap.asImageBitmap() }
    val aspect = remember(payload.bitmap) {
        (payload.bitmap.width.toFloat() / payload.bitmap.height.coerceAtLeast(1).toFloat())
            .coerceIn(0.25f, 2.5f)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = payload.sheetTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.45f)),
                color = palette.canvas,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(6.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = payload.sheetTitle,
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(aspect)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (busy) return@Button
                        busy = true
                        scope.launch {
                            PersonalHubExportHelper.saveBitmapToGallery(
                                context,
                                payload.bitmap,
                                payload.fileBaseName
                            ).fold(
                                onSuccess = {
                                    Toast.makeText(
                                        context,
                                        if (isBn) "গ্যালারিতে সেভ হয়েছে (Pictures/FocusMaster)" else "Saved to Gallery (Pictures/FocusMaster)",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onFailure = { e ->
                                    Toast.makeText(
                                        context,
                                        e.localizedMessage ?: "Save failed",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                            busy = false
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.tealPrimary,
                        contentColor = palette.canvas
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_save_image_btn")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = if (isBn) "সেভ" else "Save",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (busy) return@OutlinedButton
                        busy = true
                        scope.launch {
                            PersonalHubExportHelper.shareBitmap(context, payload.bitmap, payload.fileBaseName)
                                .onFailure { e ->
                                    Toast.makeText(context, e.localizedMessage ?: "Share failed", Toast.LENGTH_SHORT).show()
                                }
                            busy = false
                        }
                    },
                    enabled = !busy,
                    border = BorderStroke(1.dp, palette.blueSecondary.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_share_image_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = palette.blueSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = if (isBn) "শেয়ার" else "Share",
                        color = palette.blueSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (busy) return@OutlinedButton
                        busy = true
                        scope.launch {
                            PersonalHubExportHelper.shareTextFile(
                                context = context,
                                content = payload.textContent,
                                baseName = payload.fileBaseName,
                                ext = payload.textFileExt,
                                mimeType = payload.textMimeType,
                                chooserTitle = payload.textActionLabel
                            ).onFailure { e ->
                                Toast.makeText(context, e.localizedMessage ?: "Export failed", Toast.LENGTH_SHORT).show()
                            }
                            busy = false
                        }
                    },
                    enabled = !busy,
                    border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_data_btn")
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(
                        text = payload.textActionLabel,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
