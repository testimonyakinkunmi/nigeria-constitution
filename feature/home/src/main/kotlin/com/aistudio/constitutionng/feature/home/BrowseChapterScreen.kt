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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.constitutionng.core.ads.AdController
import com.aistudio.constitutionng.core.ads.BrowseNativeAdSlot
import com.aistudio.constitutionng.core.designsystem.components.CivicSurfaceCard
import com.aistudio.constitutionng.core.designsystem.components.SectionNumberBadge
import com.aistudio.constitutionng.core.designsystem.components.StatusPill
import com.aistudio.constitutionng.core.model.SixthAlterationCutoff

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseChapterScreen(
  chapter: String,
  adController: AdController,
  onBack: () -> Unit,
  onOpenSection: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: HomeViewModel = hiltViewModel(),
) {
  LaunchedEffect(chapter) {
    viewModel.setChapter(chapter)
  }

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val sections by viewModel.chapterSections.collectAsStateWithLifecycle()
  val parts = remember(sections) { sections.map { it.part }.distinct() }
  var selectedPart by remember(chapter) { mutableStateOf<String?>(null) }

  val filteredSections =
    remember(sections, selectedPart) {
      if (selectedPart == null) sections else sections.filter { it.part == selectedPart }
    }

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
            onClick = onBack,
            modifier = Modifier.testTag("browse_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
        },
        title = {
          Column {
            Text(
              text = chapter.substringBefore(" — "),
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = chapter.substringAfter(" — ", chapter),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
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
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 720.dp)
          .fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (parts.size > 1) {
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              item {
                FilterChip(
                  selected = selectedPart == null,
                  onClick = { selectedPart = null },
                  modifier = Modifier.height(48.dp),
                  label = { Text("All Parts (${sections.size})") },
                )
              }
              items(parts) { partLabel ->
                FilterChip(
                  selected = selectedPart == partLabel,
                  onClick = { selectedPart = if (selectedPart == partLabel) null else partLabel },
                  modifier = Modifier.height(48.dp),
                  label = {
                    Text(
                      text = partLabel.take(36),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  },
                )
              }
            }
          }
        }

        itemsIndexed(
          items = filteredSections,
          key = { _, item -> item.sectionNumber },
        ) { index, section ->
          // Browse-only native slot every 18th item; collapses cleanly offline / ad-free
          if (index > 0 && index % 18 == 0) {
            BrowseNativeAdSlot(
              adController = adController,
              personalizedAds = uiState.preferences.personalizedAdsEnabled,
              preloadMetered = uiState.preferences.preloadAdsOnMetered,
            )
          }

          CivicSurfaceCard(
            onClick = { onOpenSection(section.sectionNumber) },
            modifier = Modifier.testTag("browse_section_${section.sectionNumber}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              SectionNumberBadge(
                label = if (section.isSchedule) section.sectionNumber else "s.${section.sectionNumber}",
              )
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (SixthAlterationCutoff.isAffected(section.sectionNumber)) {
                  StatusPill(
                    text = "6th Alt. Pending",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                } else if (section.amendmentHistory.isNotEmpty()) {
                  StatusPill(text = "Altered")
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = section.title,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = section.body.firstOrNull().orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
