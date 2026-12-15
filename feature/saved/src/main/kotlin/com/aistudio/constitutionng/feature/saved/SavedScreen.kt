package com.aistudio.constitutionng.feature.saved

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.constitutionng.core.designsystem.components.CivicEmptyState
import com.aistudio.constitutionng.core.designsystem.components.CivicSurfaceCard
import com.aistudio.constitutionng.core.designsystem.components.SectionNumberBadge
import com.aistudio.constitutionng.core.designsystem.components.StatusPill
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(
  onOpenSection: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: SavedViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var selectedTab by remember { mutableIntStateOf(0) }
  var selectedFolderId by remember { mutableStateOf<Long?>(null) }
  var showNewFolderDialog by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        title = {
          Column {
            Text("Saved & Notes", style = MaterialTheme.typography.titleLarge)
            Text(
              "Stored offline on device · Free export",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        actions = {
          IconButton(
            onClick = { showNewFolderDialog = true },
            modifier = Modifier.testTag("saved_new_folder_button"),
          ) {
            Icon(Icons.Outlined.CreateNewFolder, contentDescription = "Create bookmark folder")
          }
          IconButton(
            onClick = {
              scope.launch {
                val bundle = viewModel.buildExportText()
                val intent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Constitution NG — Study Notes Export")
                    putExtra(Intent.EXTRA_TEXT, bundle)
                  }
                context.startActivity(Intent.createChooser(intent, "Export Study Notes"))
              }
            },
            modifier = Modifier.testTag("saved_export_button"),
          ) {
            Icon(Icons.Outlined.IosShare, contentDescription = "Export notes and bookmarks offline")
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .widthIn(max = 720.dp)
          .fillMaxSize(),
      ) {
        TabRow(selectedTabIndex = selectedTab) {
          Tab(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            text = { Text("Bookmarks (${uiState.bookmarks.size})") },
          )
          Tab(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            text = { Text("Highlights (${uiState.highlights.size})") },
          )
          Tab(
            selected = selectedTab == 2,
            onClick = { selectedTab = 2 },
            text = { Text("Notes (${uiState.notes.size})") },
          )
        }

        when (selectedTab) {
          0 -> {
            val filtered =
              remember(uiState.bookmarks, selectedFolderId) {
                if (selectedFolderId == null) uiState.bookmarks
                else uiState.bookmarks.filter { it.folderId == selectedFolderId }
              }
            Column(modifier = Modifier.fillMaxSize()) {
              if (uiState.folders.isNotEmpty()) {
                LazyRow(
                  contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  item {
                    FilterChip(
                      selected = selectedFolderId == null,
                      onClick = { selectedFolderId = null },
                      modifier = Modifier.height(48.dp),
                      label = { Text("All") },
                    )
                  }
                  items(uiState.folders, key = { it.id }) { folder ->
                    FilterChip(
                      selected = selectedFolderId == folder.id,
                      onClick = { selectedFolderId = if (selectedFolderId == folder.id) null else folder.id },
                      modifier = Modifier.height(48.dp),
                      label = { Text(folder.name) },
                      trailingIcon = {
                        IconButton(
                          onClick = {
                            if (selectedFolderId == folder.id) selectedFolderId = null
                            viewModel.deleteFolder(folder.id)
                          },
                        ) {
                          Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete folder")
                        }
                      },
                    )
                  }
                }
              }

              if (filtered.isEmpty()) {
                CivicEmptyState(
                  title = "No bookmarks yet",
                  message = "Tap the bookmark icon inside any constitutional section to save it here for quick offline citation.",
                  icon = Icons.Outlined.BookmarkBorder,
                )
              } else {
                LazyColumn(
                  contentPadding = PaddingValues(16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  items(filtered, key = { it.sectionNumber }) { bm ->
                    val folderName = uiState.folders.firstOrNull { it.id == bm.folderId }?.name
                    CivicSurfaceCard(
                      onClick = { onOpenSection(bm.sectionNumber) },
                      modifier = Modifier.testTag("saved_bookmark_${bm.sectionNumber}"),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        SectionNumberBadge(label = "Section ${bm.sectionNumber}")
                        if (folderName != null) {
                          StatusPill(text = folderName)
                        }
                      }
                      Spacer(modifier = Modifier.height(8.dp))
                      Text(bm.title, style = MaterialTheme.typography.titleMedium)
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        bm.chapter,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
              }
            }
          }

          1 -> {
            if (uiState.highlights.isEmpty()) {
              CivicEmptyState(
                title = "No highlights yet",
                message = "Tap any paragraph while reading a section to highlight key clauses.",
                icon = Icons.Outlined.Highlight,
              )
            } else {
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(uiState.highlights, key = { it.id }) { hl ->
                  CivicSurfaceCard(
                    onClick = { onOpenSection(hl.sectionNumber) },
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                  ) {
                    SectionNumberBadge(label = "Section ${hl.sectionNumber} · Para ${hl.paragraphIndex + 1}")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                      "\"${hl.snippet}\"",
                      style = MaterialTheme.typography.bodyMedium,
                      maxLines = 4,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }

          else -> {
            if (uiState.notes.isEmpty()) {
              CivicEmptyState(
                title = "No personal notes yet",
                message = "Add case notes or exam mnemonics inside the Reader note drawer.",
                icon = Icons.Outlined.EditNote,
              )
            } else {
              LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                items(uiState.notes, key = { it.sectionNumber }) { note ->
                  CivicSurfaceCard(onClick = { onOpenSection(note.sectionNumber) }) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      SectionNumberBadge(label = "Section ${note.sectionNumber}")
                      IconButton(onClick = { viewModel.deleteNote(note.sectionNumber) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete note")
                      }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(note.sectionTitle, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(note.noteText, style = MaterialTheme.typography.bodyMedium)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showNewFolderDialog) {
    var folderName by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showNewFolderDialog = false },
      title = { Text("Create Bookmark Folder") },
      text = {
        OutlinedTextField(
          value = folderName,
          onValueChange = { folderName = it },
          singleLine = true,
          label = { Text("Folder name (e.g. Law School Exam)") },
        )
      },
      confirmButton = {
        Button(onClick = {
          viewModel.createFolder(folderName)
          showNewFolderDialog = false
        }) {
          Text("Create")
        }
      },
      dismissButton = {
        TextButton(onClick = { showNewFolderDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }
}
