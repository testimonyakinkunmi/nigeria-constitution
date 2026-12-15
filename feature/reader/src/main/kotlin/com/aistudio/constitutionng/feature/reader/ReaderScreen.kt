package com.aistudio.constitutionng.feature.reader

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.constitutionng.core.ads.AdController
import com.aistudio.constitutionng.core.ads.RewardPerk
import com.aistudio.constitutionng.core.designsystem.components.CivicSurfaceCard
import com.aistudio.constitutionng.core.designsystem.components.SectionNumberBadge
import com.aistudio.constitutionng.core.designsystem.components.SixthAlterationCutoffBanner
import com.aistudio.constitutionng.core.designsystem.components.StatusPill
import com.aistudio.constitutionng.core.model.CitationFormatter
import com.aistudio.constitutionng.core.model.ReaderThemeMode
import com.aistudio.constitutionng.core.model.SixthAlterationCutoff
import kotlinx.coroutines.delay

/**
 * Ad-free Reader screen. Full-screen exit interstitials/rewarded-interstitials only fire
 * on exit back to Browse/Home, mediated strictly by AdPolicy.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReaderScreen(
  sectionNumber: String,
  adController: AdController,
  onNavigateBack: () -> Unit,
  onNavigateToSection: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: ReaderViewModel = hiltViewModel(),
) {
  LaunchedEffect(sectionNumber) {
    viewModel.loadSection(sectionNumber)
  }

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val activity = context as? Activity

  var showDisplaySheet by remember { mutableStateOf(false) }
  var showNoteSheet by remember { mutableStateOf(false) }
  var showFolderSheet by remember { mutableStateOf(false) }
  var showExitRewardedOffer by remember { mutableStateOf(false) }
  var showGoldUnlockPrompt by remember { mutableStateOf(false) }

  // Track active reading seconds for AdPolicy 60s reading gate
  LaunchedEffect(sectionNumber) {
    while (true) {
      delay(5_000L)
      adController.adPolicy.recordReadingSeconds(5L)
    }
  }

  LaunchedEffect(uiState.section?.sectionNumber) {
    uiState.section?.let { sec ->
      viewModel.recordProgress(sec, 0)
    }
  }

  val handleBackExit: () -> Unit = {
    if (activity != null) {
      adController.onReaderExitTransition(
        activity = activity,
        onOfferRewardedInterstitialFallback = { showExitRewardedOffer = true },
        onCompleted = onNavigateBack,
      )
    } else {
      onNavigateBack()
    }
  }

  BackHandler(onBack = handleBackExit)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        navigationIcon = {
          IconButton(
            onClick = handleBackExit,
            modifier = Modifier.testTag("reader_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
        },
        title = {
          val sec = uiState.section
          Column {
            Text(
              text = if (sec?.isSchedule == true) sec.sectionNumber else "Section $sectionNumber",
              style = MaterialTheme.typography.titleMedium,
            )
            if (sec != null) {
              Text(
                text = sec.chapter.substringBefore(" — "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        actions = {
          val sec = uiState.section
          if (sec != null) {
            IconButton(
              onClick = { viewModel.toggleBookmark(sec) },
              modifier = Modifier.testTag("reader_bookmark_button"),
            ) {
              Icon(
                imageVector = if (uiState.bookmark != null) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (uiState.bookmark != null) "Remove bookmark" else "Bookmark section",
                tint = if (uiState.bookmark != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              )
            }
            IconButton(
              onClick = { CitationImageRenderer.shareSectionAsImage(context, sec) },
              modifier = Modifier.testTag("reader_share_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = "Share section card image",
              )
            }
          }
        },
      )
    },
    bottomBar = {
      val sec = uiState.section ?: return@Scaffold
      Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = { showDisplaySheet = true },
            modifier = Modifier.testTag("reader_font_theme_button"),
          ) {
            Icon(Icons.Outlined.FormatSize, contentDescription = "Font size and reader theme")
          }
          IconButton(
            onClick = { showNoteSheet = true },
            modifier = Modifier.testTag("reader_note_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.EditNote,
              contentDescription = "Personal note",
              tint = if (uiState.note != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
          }
          IconButton(
            onClick = { showFolderSheet = true },
            modifier = Modifier.testTag("reader_folder_button"),
          ) {
            Icon(Icons.Outlined.FolderOpen, contentDescription = "Organize bookmark folder")
          }
          IconButton(
            onClick = {
              val citation = CitationFormatter.format(sec.sectionNumber, isSchedule = sec.isSchedule)
              val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
              clipboard.setPrimaryClip(ClipData.newPlainText("CFRN Citation", citation))
              Toast.makeText(context, "Copied: $citation", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.testTag("reader_copy_citation_button"),
          ) {
            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy citation")
          }
        }
      }
    },
  ) { innerPadding ->
    val sec = uiState.section
    if (uiState.isLoading || sec == null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        if (uiState.isLoading) CircularProgressIndicator() else Text("Section not found.")
      }
      return@Scaffold
    }

    val fontScale = uiState.preferences.fontScale
    val highlightedIndices = remember(uiState.highlights) {
      uiState.highlights.map { it.paragraphIndex }.toSet()
    }
    val connected = adController.refreshNetworkStatus()
    val chapterRewardEligible =
      uiState.isLastSectionInChapter &&
        adController.adPolicy.canShowChapterRewardedInterstitialOffer(connected) &&
        adController.isRewardedInterstitialReady()

    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 720.dp)
          .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              SectionNumberBadge(
                label = if (sec.isSchedule) sec.sectionNumber else "Section ${sec.sectionNumber}",
              )
              StatusPill(text = sec.part.substringBefore(" ("))
            }

            Text(
              text = sec.title,
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )

            if (sec.amendmentHistory.isNotEmpty()) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                sec.amendmentHistory.forEach { amend ->
                  StatusPill(
                    text = amend,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
              }
            }
          }
        }

        if (SixthAlterationCutoff.isAffected(sec.sectionNumber)) {
          item {
            SixthAlterationCutoffBanner()
          }
        }

        item {
          Text(
            text = "Tap any paragraph to highlight · Citation: ${CitationFormatter.format(sec.sectionNumber, isSchedule = sec.isSchedule)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        itemsIndexed(sec.body) { index, paragraph ->
          val isHighlighted = index in highlightedIndices
          val bgColor =
            if (isHighlighted) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
            else MaterialTheme.colorScheme.surface

          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable { viewModel.toggleHighlight(sec.sectionNumber, index, paragraph) }
              .testTag("reader_paragraph_$index"),
            shape = RoundedCornerShape(14.dp),
            color = bgColor,
            border = BorderStroke(
              1.dp,
              if (isHighlighted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
            ),
          ) {
            Text(
              text = paragraph,
              style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = (16f * fontScale).sp,
                lineHeight = (25f * fontScale).sp,
              ),
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(14.dp),
            )
          }
        }

        if (uiState.note != null) {
          item {
            CivicSurfaceCard(
              containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
              onClick = { showNoteSheet = true },
            ) {
              Text(
                text = "Personal Note",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = uiState.note?.noteText.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        if (chapterRewardEligible && activity != null) {
          item {
            CivicSurfaceCard(
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text = "You completed ${sec.chapter.substringBefore(" — ")}",
                style = MaterialTheme.typography.titleMedium,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Watch a short opt-in ad to enjoy 1 hour of ad-free browsing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(10.dp))
              Button(
                onClick = {
                  adController.showRewardedInterstitialOptIn(
                    activity = activity,
                    onRewardGranted = {
                      Toast.makeText(context, "1 hour ad-free unlocked!", Toast.LENGTH_SHORT).show()
                    },
                    onClosed = {},
                  )
                },
                modifier = Modifier.height(48.dp),
              ) {
                Text("Watch Ad → 1h Ad-Free")
              }
            }
          }
        }

        item {
          HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            OutlinedButton(
              onClick = { uiState.previousSectionNumber?.let(onNavigateToSection) },
              enabled = uiState.previousSectionNumber != null,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("reader_prev_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.size(6.dp))
              Text("Previous")
            }
            Button(
              onClick = { uiState.nextSectionNumber?.let(onNavigateToSection) },
              enabled = uiState.nextSectionNumber != null,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("reader_next_button"),
            ) {
              Text("Next")
              Spacer(modifier = Modifier.size(6.dp))
              Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }
  }

  // Font Scale & Theme Modal Sheet (font scale & dark mode NEVER gated)
  if (showDisplaySheet) {
    ModalBottomSheet(onDismissRequest = { showDisplaySheet = false }) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text("Reader Display", style = MaterialTheme.typography.titleLarge)
        Text(
          text = "Text Size (${(uiState.preferences.fontScale * 100).toInt()}%)",
          style = MaterialTheme.typography.labelLarge,
        )
        Slider(
          value = uiState.preferences.fontScale,
          onValueChange = { viewModel.setFontScale(it) },
          valueRange = 0.85f..1.50f,
        )
        Text("Reader Theme", style = MaterialTheme.typography.labelLarge)
        val goldUnlocked = System.currentTimeMillis() < uiState.preferences.goldThemeUnlockedUntilEpochMs
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(
            ReaderThemeMode.SYSTEM to "System",
            ReaderThemeMode.LIGHT to "Light",
            ReaderThemeMode.DARK to "Dark",
            ReaderThemeMode.GOLD to if (goldUnlocked) "Gold" else "Gold (Ad)",
          ).forEach { (mode, label) ->
            FilterChip(
              selected = uiState.preferences.readerThemeMode == mode,
              onClick = {
                if (mode == ReaderThemeMode.GOLD && !goldUnlocked) {
                  showDisplaySheet = false
                  showGoldUnlockPrompt = true
                } else {
                  viewModel.setThemeMode(mode)
                }
              },
              modifier = Modifier.height(48.dp),
              label = { Text(label) },
            )
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }

  // Personal Note Sheet
  if (showNoteSheet) {
    val sec = uiState.section
    if (sec != null) {
      var noteDraft by remember(sec.sectionNumber, uiState.note?.noteText) {
        mutableStateOf(uiState.note?.noteText.orEmpty())
      }
      ModalBottomSheet(onDismissRequest = { showNoteSheet = false }) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text("Note · Section ${sec.sectionNumber}", style = MaterialTheme.typography.titleLarge)
          OutlinedTextField(
            value = noteDraft,
            onValueChange = { noteDraft = it },
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp)
              .testTag("reader_note_input"),
            label = { Text("Write your personal case note or summary...") },
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(onClick = {
              viewModel.saveNote(sec.sectionNumber, sec.title, "")
              showNoteSheet = false
            }) {
              Text("Clear")
            }
            Button(
              onClick = {
                viewModel.saveNote(sec.sectionNumber, sec.title, noteDraft)
                showNoteSheet = false
              },
              modifier = Modifier.testTag("reader_save_note_button"),
            ) {
              Text("Save Offline")
            }
          }
          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }
  }

  // Bookmark Folder Sheet
  if (showFolderSheet) {
    val sec = uiState.section
    if (sec != null) {
      var newFolderName by remember { mutableStateOf("") }
      ModalBottomSheet(onDismissRequest = { showFolderSheet = false }) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text("Bookmark Folders", style = MaterialTheme.typography.titleLarge)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = newFolderName,
              onValueChange = { newFolderName = it },
              modifier = Modifier.weight(1f),
              singleLine = true,
              label = { Text("New folder (e.g. Police Stops)") },
            )
            Button(
              onClick = {
                viewModel.createFolder(newFolderName, sec.sectionNumber)
                newFolderName = ""
              },
              modifier = Modifier.height(48.dp),
            ) {
              Text("Add")
            }
          }
          if (uiState.folders.isEmpty()) {
            Text(
              text = "No folders yet. Create one above to organize citations.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            uiState.folders.forEach { folder ->
              val selected = uiState.bookmark?.folderId == folder.id
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    viewModel.assignBookmarkFolder(sec.sectionNumber, if (selected) null else folder.id)
                    showFolderSheet = false
                  },
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(folder.name, style = MaterialTheme.typography.titleSmall)
                  if (selected) {
                    Text("Selected", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                  }
                }
              }
            }
          }
          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }
  }

  // Opt-in Rewarded Interstitial Fallback Dialog (never forced)
  if (showExitRewardedOffer) {
    AlertDialog(
      onDismissRequest = {
        showExitRewardedOffer = false
        onNavigateBack()
      },
      title = { Text("Enjoy 1 Hour Ad-Free?") },
      text = {
        Text("Watch a short optional ad now to browse and read without interruptions for the next 60 minutes.")
      },
      confirmButton = {
        Button(onClick = {
          showExitRewardedOffer = false
          if (activity != null) {
            adController.showRewardedInterstitialOptIn(
              activity = activity,
              onRewardGranted = {
                Toast.makeText(context, "1 hour ad-free unlocked!", Toast.LENGTH_SHORT).show()
              },
              onClosed = onNavigateBack,
            )
          } else {
            onNavigateBack()
          }
        }) {
          Text("Watch Ad")
        }
      },
      dismissButton = {
        TextButton(onClick = {
          showExitRewardedOffer = false
          onNavigateBack()
        }) {
          Text("No Thanks")
        }
      },
    )
  }

  // Optional Cosmetic Gold Theme Rewarded Ad Prompt
  if (showGoldUnlockPrompt) {
    val connectedNow = adController.refreshNetworkStatus()
    AlertDialog(
      onDismissRequest = { showGoldUnlockPrompt = false },
      icon = { Icon(Icons.Outlined.StarOutline, contentDescription = null) },
      title = { Text("Unlock Gold Reader Theme") },
      text = {
        Text(
          if (connectedNow) "Watch one short rewarded ad to unlock the warm parchment Gold Reader theme for 24 hours. Light and Dark themes are always free."
          else "Connect to the internet to watch a short rewarded ad and unlock the cosmetic Gold Reader theme. Light and Dark modes work offline anytime."
        )
      },
      confirmButton = {
        Button(
          enabled = connectedNow && activity != null,
          onClick = {
            showGoldUnlockPrompt = false
            if (activity != null) {
              adController.launchUserRewardedAd(
                activity = activity,
                perk = RewardPerk.GOLD_THEME_24H,
                onRewardGranted = {
                  viewModel.setThemeMode(ReaderThemeMode.GOLD)
                  Toast.makeText(context, "Gold Reader theme unlocked for 24h!", Toast.LENGTH_SHORT).show()
                },
                onUnavailable = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
              )
            }
          },
        ) {
          Text(if (connectedNow) "Watch Short Ad" else "Needs Internet")
        }
      },
      dismissButton = {
        TextButton(onClick = { showGoldUnlockPrompt = false }) {
          Text("Cancel")
        }
      },
    )
  }
}
