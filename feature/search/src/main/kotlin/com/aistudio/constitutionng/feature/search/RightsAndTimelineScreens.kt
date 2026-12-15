package com.aistudio.constitutionng.feature.search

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.constitutionng.core.designsystem.components.CivicSurfaceCard
import com.aistudio.constitutionng.core.designsystem.components.SectionNumberBadge
import com.aistudio.constitutionng.core.designsystem.components.StatusPill
import com.aistudio.constitutionng.core.model.AlterationStatus

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RightsScreen(
  onOpenSection: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: SearchViewModel = hiltViewModel(),
) {
  val cards by viewModel.rightsCards.collectAsStateWithLifecycle()
  val categories = remember(cards) { cards.map { it.category }.distinct() }
  var selectedCategory by remember { mutableStateOf<String?>(null) }

  val filtered = remember(cards, selectedCategory) {
    if (selectedCategory == null) cards else cards.filter { it.category == selectedCategory }
  }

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
            Text("Know Your Rights", style = MaterialTheme.typography.titleLarge)
            Text(
              "25 plain-English guides · Not legal advice",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (categories.isNotEmpty()) {
          item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              item {
                FilterChip(
                  selected = selectedCategory == null,
                  onClick = { selectedCategory = null },
                  modifier = Modifier.height(48.dp),
                  label = { Text("All (${cards.size})") },
                )
              }
              items(categories) { cat ->
                FilterChip(
                  selected = selectedCategory == cat,
                  onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                  modifier = Modifier.height(48.dp),
                  label = { Text(cat) },
                )
              }
            }
          }
        }

        items(filtered, key = { it.id }) { card ->
          CivicSurfaceCard(
            onClick = { onOpenSection(card.primarySection) },
            modifier = Modifier.testTag("rights_card_${card.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusPill(text = card.category)
              SectionNumberBadge(
                label = card.citedSections.joinToString(", ") { "s.$it" },
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(card.situation, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              card.plainSummary,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Takeaway: ${card.keyTakeaway}",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = card.verifiedNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Read Section ${card.primarySection}",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimelineScreen(
  onBack: () -> Unit,
  onOpenSection: (String) -> Unit,
  modifier: Modifier = Modifier,
  viewModel: SearchViewModel = hiltViewModel(),
) {
  val acts by viewModel.alterations.collectAsStateWithLifecycle()

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("timeline_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
        },
        title = {
          Column {
            Text("Amendment Timeline", style = MaterialTheme.typography.titleLarge)
            Text(
              "1st–5th Alterations packaged · 6th Alteration tracked",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(acts, key = { it.id }) { act ->
          val pending = act.status == AlterationStatus.GAZETTE_PENDING
          CivicSurfaceCard(
            containerColor =
              if (pending) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
              else MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("timeline_${act.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusPill(
                text = if (pending) "Assented · Gazette Pending" else "Verified in Text",
                containerColor =
                  if (pending) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primaryContainer,
                contentColor =
                  if (pending) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = act.assentDate,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(act.title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              act.summary,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              act.affectedSections.forEach { sec ->
                FilterChip(
                  selected = false,
                  onClick = { onOpenSection(sec) },
                  modifier = Modifier.height(48.dp),
                  label = { Text(if (sec.startsWith("Schedule")) sec else "s.$sec") },
                )
              }
            }
          }
        }
      }
    }
  }
}
