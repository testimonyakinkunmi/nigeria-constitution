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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.constitutionng.core.designsystem.components.CivicEmptyState
import com.aistudio.constitutionng.core.designsystem.components.CivicSurfaceCard
import com.aistudio.constitutionng.core.designsystem.components.SectionNumberBadge
import com.aistudio.constitutionng.core.designsystem.components.StatusPill
import com.aistudio.constitutionng.core.model.SearchHit

/**
 * 100% ad-free offline FTS4 Search across all 335 constitutional units and 25 rights cards.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
  onOpenSection: (String) -> Unit,
  onOpenRightsTab: () -> Unit,
  modifier: Modifier = Modifier,
  viewModel: SearchViewModel = hiltViewModel(),
) {
  val query by viewModel.query.collectAsStateWithLifecycle()
  val results by viewModel.results.collectAsStateWithLifecycle()
  val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
  val recents by viewModel.recentSearches.collectAsStateWithLifecycle()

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
            Text("Search Constitution", style = MaterialTheme.typography.titleLarge)
            Text(
              "Offline FTS4 · Sections & Know Your Rights",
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
      Column(
        modifier = Modifier
          .widthIn(max = 720.dp)
          .fillMaxSize(),
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = viewModel::updateQuery,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("search_input"),
          placeholder = { Text("e.g. s.35, bail, arrested without being told why") },
          leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
          trailingIcon = {
            if (query.isNotEmpty()) {
              IconButton(
                onClick = { viewModel.updateQuery("") },
                modifier = Modifier.testTag("search_clear_button"),
              ) {
                Icon(Icons.Outlined.Clear, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
        )

        if (isSearching) {
          LinearProgressIndicator(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
          )
        }

        if (query.isBlank()) {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            if (recents.isNotEmpty()) {
              item {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text("Recent Searches", style = MaterialTheme.typography.titleMedium)
                  TextButton(onClick = viewModel::clearRecentSearches) {
                    Text("Clear")
                  }
                }
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  recents.forEach { item ->
                    FilterChip(
                      selected = false,
                      onClick = { viewModel.submitSearch(item.query) },
                      modifier = Modifier.height(48.dp),
                      label = { Text(item.query) },
                    )
                  }
                }
              }
            }

            item {
              Text("Common Civic Queries", style = MaterialTheme.typography.titleMedium)
              Spacer(modifier = Modifier.height(8.dp))
              val suggestions = listOf(
                "arrested without being told why",
                "s.35",
                "search my phone",
                "bail",
                "right to life",
                "food security",
                "state police",
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                suggestions.forEach { term ->
                  SuggestionChip(
                    onClick = { viewModel.submitSearch(term) },
                    modifier = Modifier.height(48.dp),
                    label = { Text(term) },
                  )
                }
              }
            }
          }
        } else if (!isSearching && results.isEmpty()) {
          CivicEmptyState(
            title = "No matching provisions found",
            message = "Try simpler keywords like \"arrest\", \"bail\", \"privacy\", \"land\", or a section number like \"s.35\".",
            icon = Icons.Outlined.SearchOff,
            action = {
              OutlinedButton(
                onClick = onOpenRightsTab,
                modifier = Modifier.height(48.dp),
              ) {
                Icon(Icons.Outlined.Gavel, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Browse Know Your Rights")
              }
            },
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(results) { hit ->
              when (hit) {
                is SearchHit.RightsHit -> {
                  CivicSurfaceCard(
                    onClick = {
                      viewModel.submitSearch(query)
                      onOpenSection(hit.card.primarySection)
                    },
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.testTag("search_hit_rights_${hit.card.id}"),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      StatusPill(text = "Know Your Right · ${hit.card.category}")
                      SectionNumberBadge(label = "s.${hit.card.primarySection}")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(hit.card.situation, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                      hit.card.plainSummary,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 3,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                is SearchHit.SectionHit -> {
                  CivicSurfaceCard(
                    onClick = {
                      viewModel.submitSearch(query)
                      onOpenSection(hit.section.sectionNumber)
                    },
                    modifier = Modifier.testTag("search_hit_section_${hit.section.sectionNumber}"),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      SectionNumberBadge(
                        label = if (hit.section.isSchedule) hit.section.sectionNumber else "Section ${hit.section.sectionNumber}",
                      )
                      StatusPill(text = hit.section.chapter.substringBefore(" — "))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(hit.section.title, style = MaterialTheme.typography.titleMedium)
                    if (hit.snippet.isNotBlank()) {
                      Spacer(modifier = Modifier.height(4.dp))
                      Text(
                        hit.snippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
