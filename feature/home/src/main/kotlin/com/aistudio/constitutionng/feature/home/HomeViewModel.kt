package com.aistudio.constitutionng.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.constitutionng.core.data.preferences.PreferencesRepository
import com.aistudio.constitutionng.core.data.repository.ConstitutionRepository
import com.aistudio.constitutionng.core.data.repository.StudyRepository
import com.aistudio.constitutionng.core.model.ChapterSummary
import com.aistudio.constitutionng.core.model.ConstitutionSection
import com.aistudio.constitutionng.core.model.ReadingProgress
import com.aistudio.constitutionng.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
  val isLoading: Boolean = true,
  val chapters: List<ChapterSummary> = emptyList(),
  val progress: ReadingProgress = ReadingProgress(),
  val preferences: UserPreferences = UserPreferences(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
  private val constitutionRepository: ConstitutionRepository,
  studyRepository: StudyRepository,
  preferencesRepository: PreferencesRepository,
) : ViewModel() {

  private val seeded = MutableStateFlow(false)
  private val selectedChapter = MutableStateFlow<String?>(null)

  init {
    viewModelScope.launch {
      constitutionRepository.ensureSeeded()
      seeded.value = true
    }
  }

  val uiState: StateFlow<HomeUiState> =
    combine(
      seeded,
      constitutionRepository.observeChapters(),
      studyRepository.observeReadingProgress(),
      preferencesRepository.preferences,
    ) { isSeeded, chapters, progress, prefs ->
      HomeUiState(
        isLoading = !isSeeded && chapters.isEmpty(),
        chapters = chapters,
        progress = progress,
        preferences = prefs,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = HomeUiState(),
    )

  fun setChapter(chapter: String) {
    selectedChapter.value = chapter
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  val chapterSections: StateFlow<List<ConstitutionSection>> =
    selectedChapter
      .flatMapLatest { chapter ->
        if (chapter == null) flowOf(emptyList())
        else constitutionRepository.observeSectionsByChapter(chapter)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
      )
}
