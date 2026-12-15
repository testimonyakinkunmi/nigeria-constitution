package com.aistudio.constitutionng.feature.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.constitutionng.core.data.repository.StudyRepository
import com.aistudio.constitutionng.core.model.Bookmark
import com.aistudio.constitutionng.core.model.BookmarkFolder
import com.aistudio.constitutionng.core.model.PersonalNote
import com.aistudio.constitutionng.core.model.SectionHighlight
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SavedUiState(
  val bookmarks: List<Bookmark> = emptyList(),
  val folders: List<BookmarkFolder> = emptyList(),
  val highlights: List<SectionHighlight> = emptyList(),
  val notes: List<PersonalNote> = emptyList(),
)

@HiltViewModel
class SavedViewModel @Inject constructor(
  private val studyRepository: StudyRepository,
) : ViewModel() {

  val uiState: StateFlow<SavedUiState> =
    combine(
      studyRepository.observeBookmarks(),
      studyRepository.observeFolders(),
      studyRepository.observeAllHighlights(),
      studyRepository.observeAllNotes(),
    ) { bookmarks, folders, highlights, notes ->
      SavedUiState(
        bookmarks = bookmarks,
        folders = folders,
        highlights = highlights,
        notes = notes,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = SavedUiState(),
    )

  fun createFolder(name: String) {
    viewModelScope.launch {
      if (name.isNotBlank()) studyRepository.createFolder(name)
    }
  }

  fun deleteFolder(folderId: Long) {
    viewModelScope.launch { studyRepository.deleteFolder(folderId) }
  }

  fun deleteNote(sectionNumber: String) {
    viewModelScope.launch { studyRepository.deleteNote(sectionNumber) }
  }

  suspend fun buildExportText(): String = studyRepository.exportStudyBundleText()
}
