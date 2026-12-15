package com.aistudio.constitutionng.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.constitutionng.core.data.preferences.PreferencesRepository
import com.aistudio.constitutionng.core.data.repository.ConstitutionRepository
import com.aistudio.constitutionng.core.data.repository.StudyRepository
import com.aistudio.constitutionng.core.model.Bookmark
import com.aistudio.constitutionng.core.model.BookmarkFolder
import com.aistudio.constitutionng.core.model.ConstitutionSection
import com.aistudio.constitutionng.core.model.PersonalNote
import com.aistudio.constitutionng.core.model.ReaderThemeMode
import com.aistudio.constitutionng.core.model.SectionHighlight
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

data class ReaderUiState(
  val isLoading: Boolean = true,
  val section: ConstitutionSection? = null,
  val previousSectionNumber: String? = null,
  val nextSectionNumber: String? = null,
  val isLastSectionInChapter: Boolean = false,
  val bookmark: Bookmark? = null,
  val folders: List<BookmarkFolder> = emptyList(),
  val highlights: List<SectionHighlight> = emptyList(),
  val note: PersonalNote? = null,
  val preferences: UserPreferences = UserPreferences(),
)

@HiltViewModel
class ReaderViewModel @Inject constructor(
  private val constitutionRepository: ConstitutionRepository,
  private val studyRepository: StudyRepository,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  private val currentSectionNumber = MutableStateFlow<String?>(null)

  fun loadSection(sectionNumber: String) {
    if (currentSectionNumber.value != sectionNumber) {
      currentSectionNumber.value = sectionNumber
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  val uiState: StateFlow<ReaderUiState> =
    currentSectionNumber
      .flatMapLatest { secNum ->
        if (secNum == null) {
          flowOf(ReaderUiState())
        } else {
          val sectionFlow = constitutionRepository.observeSection(secNum)
          val allFlow = constitutionRepository.observeAllSections()
          val bookmarkFlow = studyRepository.observeBookmarkForSection(secNum)
          val foldersFlow = studyRepository.observeFolders()
          val highlightsFlow = studyRepository.observeHighlightsForSection(secNum)
          val noteFlow = studyRepository.observeNoteForSection(secNum)
          val prefsFlow = preferencesRepository.preferences

          combine(
            combine(sectionFlow, allFlow, bookmarkFlow) { sec, all, bm -> Triple(sec, all, bm) },
            combine(foldersFlow, highlightsFlow, noteFlow, prefsFlow) { f, h, n, p ->
              Quad(f, h, n, p)
            },
          ) { (section, allSections, bookmark), (folders, highlights, note, prefs) ->
            val idx = if (section != null) allSections.indexOfFirst { it.sectionNumber == section.sectionNumber } else -1
            val prev = if (idx > 0) allSections[idx - 1].sectionNumber else null
            val nextSec = if (idx >= 0 && idx + 1 < allSections.size) allSections[idx + 1] else null
            val isEndOfChapter =
              section != null &&
                !section.isSchedule &&
                (nextSec == null || nextSec.chapter != section.chapter)

            ReaderUiState(
              isLoading = false,
              section = section,
              previousSectionNumber = prev,
              nextSectionNumber = nextSec?.sectionNumber,
              isLastSectionInChapter = isEndOfChapter,
              bookmark = bookmark,
              folders = folders,
              highlights = highlights,
              note = note,
              preferences = prefs,
            )
          }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReaderUiState(),
      )

  fun recordProgress(section: ConstitutionSection, scrollIndex: Int) {
    viewModelScope.launch {
      studyRepository.recordReadingProgress(section, scrollIndex)
    }
  }

  fun setFontScale(scale: Float) {
    viewModelScope.launch { preferencesRepository.setFontScale(scale) }
  }

  fun setThemeMode(mode: ReaderThemeMode) {
    viewModelScope.launch { preferencesRepository.setReaderThemeMode(mode) }
  }

  fun toggleBookmark(section: ConstitutionSection) {
    viewModelScope.launch { studyRepository.toggleBookmark(section) }
  }

  fun assignBookmarkFolder(sectionNumber: String, folderId: Long?) {
    viewModelScope.launch { studyRepository.assignBookmarkFolder(sectionNumber, folderId) }
  }

  fun createFolder(name: String, sectionNumber: String) {
    viewModelScope.launch {
      if (name.isNotBlank()) {
        val id = studyRepository.createFolder(name)
        studyRepository.assignBookmarkFolder(sectionNumber, id)
      }
    }
  }

  fun toggleHighlight(sectionNumber: String, paragraphIndex: Int, snippet: String) {
    viewModelScope.launch { studyRepository.toggleHighlight(sectionNumber, paragraphIndex, snippet) }
  }

  fun saveNote(sectionNumber: String, sectionTitle: String, text: String) {
    viewModelScope.launch { studyRepository.saveNote(sectionNumber, sectionTitle, text) }
  }

  private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
