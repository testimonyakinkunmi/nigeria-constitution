package com.aistudio.constitutionng.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.constitutionng.core.data.repository.ConstitutionRepository
import com.aistudio.constitutionng.core.model.AlterationAct
import com.aistudio.constitutionng.core.model.RecentSearch
import com.aistudio.constitutionng.core.model.RightsCard
import com.aistudio.constitutionng.core.model.SearchHit
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
  private val repository: ConstitutionRepository,
) : ViewModel() {

  private val _query = MutableStateFlow("")
  val query: StateFlow<String> = _query.asStateFlow()

  private val _results = MutableStateFlow<List<SearchHit>>(emptyList())
  val results: StateFlow<List<SearchHit>> = _results.asStateFlow()

  private val _isSearching = MutableStateFlow(false)
  val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

  val recentSearches: StateFlow<List<RecentSearch>> =
    repository.observeRecentSearches().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList(),
    )

  val rightsCards: StateFlow<List<RightsCard>> =
    repository.observeRightsCards().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList(),
    )

  val alterations: StateFlow<List<AlterationAct>> =
    repository.observeAlterations().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList(),
    )

  init {
    viewModelScope.launch { repository.ensureSeeded() }

    _query
      .debounce(180L)
      .distinctUntilChanged()
      .onEach { q ->
        if (q.isBlank()) {
          _results.value = emptyList()
          _isSearching.value = false
        } else {
          _isSearching.value = true
          _results.value = repository.search(q)
          _isSearching.value = false
        }
      }
      .launchIn(viewModelScope)
  }

  fun updateQuery(newQuery: String) {
    _query.value = newQuery
  }

  fun submitSearch(submitted: String = _query.value) {
    val clean = submitted.trim()
    if (clean.isNotEmpty()) {
      _query.value = clean
      viewModelScope.launch {
        repository.recordSearch(clean)
        _results.value = repository.search(clean)
      }
    }
  }

  fun clearRecentSearches() {
    viewModelScope.launch { repository.clearRecentSearches() }
  }
}
