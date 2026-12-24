package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.hub.PersonalNote
import com.example.export.ExportPreviewPayload
import com.example.export.PersonalHubExportHelper
import com.example.model.UiLanguage
import com.example.ui.components.CommandGlassCard
import com.example.ui.components.CommandPrimaryButton
import com.example.ui.components.CommandTonalButton
import com.example.ui.components.CompactSearchField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FixedScreenHeader
import com.example.ui.components.HubExportPreviewSheet
import com.example.ui.theme.LocalFocusPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotesScreen(
    notes: List<PersonalNote>,
    uiLanguage: UiLanguage,
    onBack: () -> Unit,
    onSaveNote: (Long?, String, String, String) -> Unit,
    onTogglePin: (Long) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onConvertToTask: (PersonalNote) -> Unit
) {
    BackHandler(onBack = onBack)
    val palette = LocalFocusPalette.current
    val isBn = uiLanguage == UiLanguage.BANGLA
    var query by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<PersonalNote?>(null) }
    var exportPayload by remember { mutableStateOf<ExportPreviewPayload?>(null) }

    val filteredNotes = remember(notes, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) notes
        else notes.filter { n ->
            n.title.lowercase().contains(q) || n.content.lowercase().contains(q)
        }
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FixedScreenHeader(
            title = if (isBn) "পার্সোনাল নোটস" else "Notes",
            subtitle = if (isBn) "যেকোনো নোট, লেখা বা আইডিয়া" else "Private notebook & quick drafts",
            leadingIcon = Icons.Default.Description,
            onBack = onBack,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val bmp = PersonalHubExportHelper.renderNotesSummaryBitmap(filteredNotes, isBn)
                            val txt = PersonalHubExportHelper.buildNotesText(filteredNotes)
                            exportPayload = ExportPreviewPayload(
                                sheetTitle = if (isBn) "নোটস প্রিভিউ ও এক্সপোর্ট" else "Notes Preview & Export",
                                fileBaseName = "my_notes",
                                bitmap = bmp,
                                textContent = txt,
                                textFileExt = "txt",
                                textMimeType = "text/plain",
                                textActionLabel = "TXT"
                            )
                        },
                        modifier = Modifier.testTag("notes_export_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = if (isBn) "এক্সপোর্ট / ইমেজ সেভ" else "Preview & Export",
                            tint = palette.tealPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            editingNote = null
                            showEditor = true
                        },
                        modifier = Modifier.testTag("notes_add_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = if (isBn) "নতুন নোট" else "Add note",
                            tint = palette.tealPrimary
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                CompactSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = if (isBn) "নোট খুঁজুন..." else "Search notes...",
                    testTag = "notes_search_input"
                )
            }

            if (filteredNotes.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Description,
                        title = if (isBn) "কোনো নোট নেই" else "No notes yet",
                        subtitle = if (isBn) "পরে দেখার বা কাজ করার জন্য যেকোনো নোট লিখে রাখুন — এক ট্যাপেই টাস্ক বানানো যাবে।" else "Capture thoughts or details you want to revisit. Turn any note into a task in one tap.",
                        accent = palette.tealPrimary,
                        actionLabel = if (isBn) "নতুন নোট লিখুন" else "New Note",
                        onAction = {
                            editingNote = null
                            showEditor = true
                        }
                    )
                }
            } else {
                items(filteredNotes, key = { it.id }) { note ->
                    CommandGlassCard(
                        borderColor = if (note.isPinned) palette.amberWarning.copy(alpha = 0.55f) else palette.outline.copy(alpha = 0.3f),
                        contentPadding = PaddingValues(14.dp),
                        onClick = {
                            editingNote = note
                            showEditor = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dateFmt.format(Date(note.updatedAtMillis)),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (note.isPinned) palette.amberWarning else palette.textMuted,
                                fontWeight = if (note.isPinned) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onTogglePin(note.id) },
                                    modifier = Modifier.testTag("note_pin_${note.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = if (note.isPinned) "Unpin" else "Pin note",
                                        tint = if (note.isPinned) palette.amberWarning else palette.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val bmp = PersonalHubExportHelper.renderNoteBitmap(note, isBn)
                                        val txt = PersonalHubExportHelper.buildNoteText(note)
                                        exportPayload = ExportPreviewPayload(
                                            sheetTitle = if (isBn) "নোট ইমেজ প্রিভিউ" else "Note Image Preview",
                                            fileBaseName = "note_${note.id}",
                                            bitmap = bmp,
                                            textContent = txt,
                                            textFileExt = "txt",
                                            textMimeType = "text/plain",
                                            textActionLabel = "TXT"
                                        )
                                    },
                                    modifier = Modifier.testTag("note_export_${note.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = if (isBn) "নোট শেয়ার / ইমেজ" else "Export note image",
                                        tint = palette.tealPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteNote(note.id) },
                                    modifier = Modifier.testTag("note_delete_${note.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = if (isBn) "মুছে ফেলুন" else "Delete note",
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (note.content.isNotBlank()) {
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 5,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CommandTonalButton(
                                text = if (isBn) "টাস্ক বানান" else "Make Task",
                                icon = Icons.Default.TaskAlt,
                                accent = palette.emeraldSuccess,
                                onClick = { onConvertToTask(note) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("note_to_task_${note.id}")
                            )
                            CommandTonalButton(
                                text = if (isBn) "এডিট" else "Edit",
                                icon = Icons.Default.Edit,
                                accent = palette.blueSecondary,
                                onClick = {
                                    editingNote = note
                                    showEditor = true
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                CommandPrimaryButton(
                    text = if (isBn) "নতুন নোট লিখুন" else "New Note",
                    icon = Icons.Default.Add,
                    onClick = {
                        editingNote = null
                        showEditor = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notes_bottom_add_btn")
                )
            }
        }
    }

    if (showEditor) {
        NoteEditorSheet(
            existing = editingNote,
            isBn = isBn,
            onDismiss = { showEditor = false },
            onSave = { title, content ->
                onSaveNote(editingNote?.id, title, content, "")
                showEditor = false
            }
        )
    }

    exportPayload?.let { payload ->
        HubExportPreviewSheet(
            payload = payload,
            isBn = isBn,
            onDismiss = { exportPayload = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteEditorSheet(
    existing: PersonalNote?,
    isBn: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val palette = LocalFocusPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var content by remember { mutableStateOf(existing?.content.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing != null) (if (isBn) "নোট এডিট" else "Edit Note")
                else (if (isBn) "নতুন নোট" else "New Note"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                label = { Text(if (isBn) "শিরোনাম" else "Title") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_title_input")
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                shape = RoundedCornerShape(14.dp),
                label = { Text(if (isBn) "বিস্তারিত লিখুন..." else "Write your note...") },
                minLines = 5,
                maxLines = 10,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_content_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
                CommandPrimaryButton(
                    text = if (isBn) "সেভ করুন" else "Save Note",
                    enabled = title.isNotBlank(),
                    onClick = {
                        if (title.isNotBlank()) onSave(title.trim(), content.trim())
                    },
                    modifier = Modifier
                        .weight(1.8f)
                        .testTag("note_save_btn")
                )
            }
        }
    }
}
