package com.aistudio.constitutionng.feature.home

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.constitutionng.core.designsystem.components.CivicSurfaceCard
import com.aistudio.constitutionng.core.designsystem.components.SectionNumberBadge
import com.aistudio.constitutionng.core.designsystem.components.StatusPill

/**
 * Clean, ad-free Home trust dashboard borrowing the layered task-card hierarchy.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  onOpenSection: (String) -> Unit,
  onOpenChapter: (String) -> Unit,
  onOpenRights: () -> Unit,
  onOpenTimeline: () -> Unit,
  onOpenSearch: () -> Unit,
  onOpenSaved: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenAbout: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: HomeViewModel = hiltViewModel(),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
            Text(
              text = "Constitution NG",
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "CFRN 1999 · Current through 5th Alt. (2023)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        actions = {
          IconButton(
            onClick = onOpenAbout,
            modifier = Modifier.testTag("home_about_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Info,
              contentDescription = "About and legal sources",
            )
          }
          IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("home_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Settings,
              contentDescription = "Settings and preferences",
            )
          }
        },
      )
    },
  ) { innerPadding ->
    if (uiState.isLoading) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator()
      }
      return@Scaffold
    }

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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Search Shortcut Bar
        item {
          CivicSurfaceCard(
            onClick = onOpenSearch,
            modifier = Modifier.testTag("home_search_card"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Search sections or situations...",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Try \"s.35\" or \"arrested without being told why\"",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        // Continue Reading & Progress Hero Card
        item {
          val progress = uiState.progress
          val pct =
            if (progress.totalSections > 0) {
              (progress.sectionsReadCount.toFloat() / progress.totalSections.toFloat()).coerceIn(0f, 1f)
            } else 0f
          val pctInt = (pct * 100).toInt()

          CivicSurfaceCard(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusPill(
                text = "Offline Ready · $pctInt% Read",
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "${progress.sectionsReadCount} / ${progress.totalSections}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
              progress = { pct },
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
              color = MaterialTheme.colorScheme.primary,
              trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
              text = "Continue Reading · Section ${progress.lastSectionNumber}",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = progress.lastSectionTitle,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(14.dp))

            Button(
              onClick = { onOpenSection(progress.lastSectionNumber) },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("continue_reading_button"),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
              ),
            ) {
              Text(
                text = if (progress.updatedAt == 0L) "Start Reading Section 1" else "Resume Section ${progress.lastSectionNumber}",
                style = MaterialTheme.typography.labelLarge,
              )
              Spacer(modifier = Modifier.size(8.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        // Quick-Action Pills (Figma task-tag style)
        item {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            item {
              QuickHubPill(
                label = "Know Your Rights",
                icon = Icons.Outlined.Gavel,
                tag = "quick_rights_button",
                onClick = onOpenRights,
              )
            }
            item {
              QuickHubPill(
                label = "Alteration Timeline",
                icon = Icons.Outlined.History,
                tag = "quick_timeline_button",
                onClick = onOpenTimeline,
              )
            }
            item {
              QuickHubPill(
                label = "Saved & Notes",
                icon = Icons.Outlined.BookmarkBorder,
                tag = "quick_saved_button",
                onClick = onOpenSaved,
              )
            }
          }
        }

        // Section Heading: Chapters & Schedules
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Browse Constitution",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "8 Chapters · 7 Schedules",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        items(uiState.chapters, key = { it.chapter }) { chapterSummary ->
          val parts = chapterSummary.chapter.split(" — ", limit = 2)
          val code = parts.firstOrNull() ?: chapterSummary.chapter
          val subtitle = parts.getOrNull(1) ?: "Constitutional Schedules (I–VII)"

          CivicSurfaceCard(
            onClick = { onOpenChapter(chapterSummary.chapter) },
            modifier = Modifier.testTag("chapter_card_${code.replace(" ", "_")}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              SectionNumberBadge(label = code)
              StatusPill(
                text = "${chapterSummary.readCount}/${chapterSummary.sectionCount} read",
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = subtitle,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text =
                  if (chapterSummary.isScheduleGroup) "Schedules 1–7"
                  else "Starts at Section ${chapterSummary.firstSectionNumber} · ${chapterSummary.sectionCount} sections",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickHubPill(
  label: String,
  icon: ImageVector,
  tag: String,
  onClick: () -> Unit,
) {
  FilterChip(
    selected = false,
    onClick = onClick,
    modifier = Modifier
      .height(48.dp)
      .testTag(tag),
    leadingIcon = {
      Icon(
        imageVector = icon,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
      )
    },
  )
}
