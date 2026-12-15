package com.aistudio.constitutionng.core.data.repository

import com.aistudio.constitutionng.core.data.local.BookmarkEntity
import com.aistudio.constitutionng.core.data.local.BookmarkFolderEntity
import com.aistudio.constitutionng.core.data.local.ConstitutionDao
import com.aistudio.constitutionng.core.data.local.ConstitutionSeeder
import com.aistudio.constitutionng.core.data.local.PersonalNoteEntity
import com.aistudio.constitutionng.core.data.local.ReadSectionEntity
import com.aistudio.constitutionng.core.data.local.ReadingProgressEntity
import com.aistudio.constitutionng.core.data.local.SectionHighlightEntity
import com.aistudio.constitutionng.core.data.local.StudyDao
import com.aistudio.constitutionng.core.data.local.toDomain
import com.aistudio.constitutionng.core.model.Bookmark
import com.aistudio.constitutionng.core.model.BookmarkFolder
import com.aistudio.constitutionng.core.model.ConstitutionSection
import com.aistudio.constitutionng.core.model.PersonalNote
import com.aistudio.constitutionng.core.model.ReadingProgress
import com.aistudio.constitutionng.core.model.SectionHighlight
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StudyRepository @Inject constructor(
  private val studyDao: StudyDao,
  private val constitutionDao: ConstitutionDao,
) {
  fun observeReadingProgress(): Flow<ReadingProgress> =
    combine(studyDao.observeReadingProgress(), studyDao.observeReadCount()) { entity, readCount ->
      if (entity == null) {
        ReadingProgress(
          sectionsReadCount = readCount,
          totalSections = ConstitutionSeeder.EXPECTED_TOTAL_UNITS,
        )
      } else {
        ReadingProgress(
          lastSectionNumber = entity.lastSectionNumber,
          lastSectionTitle = entity.lastSectionTitle,
          lastChapter = entity.lastChapter,
          scrollIndex = entity.scrollIndex,
          sectionsReadCount = readCount,
          totalSections = ConstitutionSeeder.EXPECTED_TOTAL_UNITS,
          updatedAt = entity.updatedAt,
        )
      }
    }

  suspend fun recordReadingProgress(section: ConstitutionSection, scrollIndex: Int) {
    val now = System.currentTimeMillis()
    studyDao.upsertReadingProgress(
      ReadingProgressEntity(
        id = 1,
        lastSectionNumber = section.sectionNumber,
        lastSectionTitle = section.title,
        lastChapter = section.chapter,
        scrollIndex = scrollIndex,
        updatedAt = now,
      )
    )
    studyDao.markSectionRead(ReadSectionEntity(sectionNumber = section.sectionNumber, readAt = now))
  }

  fun observeFolders(): Flow<List<BookmarkFolder>> =
    studyDao.observeFolders().map { list -> list.map { it.toDomain() } }

  suspend fun createFolder(name: String, colorHex: Long = 0xFF008751): Long {
    val clean = name.trim()
    require(clean.isNotEmpty()) { "Folder name cannot be blank" }
    return studyDao.insertFolder(
      BookmarkFolderEntity(name = clean, colorHex = colorHex, createdAt = System.currentTimeMillis())
    )
  }

  suspend fun deleteFolder(folderId: Long) {
    studyDao.clearFolderFromBookmarks(folderId)
    studyDao.deleteFolder(folderId)
  }

  fun observeBookmarks(): Flow<List<Bookmark>> =
    studyDao.observeBookmarks().map { list -> list.map { it.toDomain() } }

  fun observeBookmarkForSection(sectionNumber: String): Flow<Bookmark?> =
    studyDao.observeBookmarkForSection(sectionNumber).map { it?.toDomain() }

  suspend fun toggleBookmark(section: ConstitutionSection, folderId: Long? = null) {
    val existing = studyDao.observeBookmarkForSection(section.sectionNumber).first()
    if (existing != null) {
      studyDao.deleteBookmark(section.sectionNumber)
    } else {
      studyDao.insertBookmark(
        BookmarkEntity(
          sectionNumber = section.sectionNumber,
          title = section.title,
          chapter = section.chapter,
          folderId = folderId,
          createdAt = System.currentTimeMillis(),
        )
      )
    }
  }

  suspend fun assignBookmarkFolder(sectionNumber: String, folderId: Long?) {
    val section = constitutionDao.getSection(sectionNumber)
    if (studyDao.observeBookmarkForSection(sectionNumber).first() == null && section != null) {
      studyDao.insertBookmark(
        BookmarkEntity(
          sectionNumber = sectionNumber,
          title = section.title,
          chapter = section.chapter,
          folderId = folderId,
          createdAt = System.currentTimeMillis(),
        )
      )
    } else {
      studyDao.updateBookmarkFolder(sectionNumber, folderId)
    }
  }

  fun observeHighlightsForSection(sectionNumber: String): Flow<List<SectionHighlight>> =
    studyDao.observeHighlightsForSection(sectionNumber).map { list -> list.map { it.toDomain() } }

  fun observeAllHighlights(): Flow<List<SectionHighlight>> =
    studyDao.observeAllHighlights().map { list -> list.map { it.toDomain() } }

  suspend fun toggleHighlight(sectionNumber: String, paragraphIndex: Int, snippet: String, colorIndex: Int = 0) {
    val existing = studyDao.getHighlight(sectionNumber, paragraphIndex)
    if (existing != null) {
      studyDao.deleteHighlight(sectionNumber, paragraphIndex)
    } else {
      studyDao.insertHighlight(
        SectionHighlightEntity(
          sectionNumber = sectionNumber,
          paragraphIndex = paragraphIndex,
          snippet = snippet.take(220),
          colorIndex = colorIndex,
          createdAt = System.currentTimeMillis(),
        )
      )
    }
  }

  fun observeNoteForSection(sectionNumber: String): Flow<PersonalNote?> =
    studyDao.observeNoteForSection(sectionNumber).map { it?.toDomain() }

  fun observeAllNotes(): Flow<List<PersonalNote>> =
    studyDao.observeAllNotes().map { list -> list.map { it.toDomain() } }

  suspend fun saveNote(sectionNumber: String, sectionTitle: String, noteText: String) {
    val trimmed = noteText.trim()
    if (trimmed.isEmpty()) {
      studyDao.deleteNote(sectionNumber)
    } else {
      studyDao.upsertNote(
        PersonalNoteEntity(
          sectionNumber = sectionNumber,
          sectionTitle = sectionTitle,
          noteText = trimmed,
          updatedAt = System.currentTimeMillis(),
        )
      )
    }
  }

  suspend fun deleteNote(sectionNumber: String) {
    studyDao.deleteNote(sectionNumber)
  }

  suspend fun exportStudyBundleText(): String {
    val bookmarks = studyDao.observeBookmarks().first()
    val highlights = studyDao.observeAllHighlights().first()
    val notes = studyDao.observeAllNotes().first()

    return buildString {
      appendLine("# Constitution NG — Personal Study Export")
      appendLine("Generated offline from CFRN 1999 (as altered through 5th Alteration, 2023)")
      appendLine()
      appendLine("## Bookmarks (${bookmarks.size})")
      if (bookmarks.isEmpty()) appendLine("- None") else bookmarks.forEach {
        appendLine("- Section ${it.sectionNumber}: ${it.title} (${it.chapter})")
      }
      appendLine()
      appendLine("## Highlights (${highlights.size})")
      if (highlights.isEmpty()) appendLine("- None") else highlights.forEach {
        appendLine("- s.${it.sectionNumber} [para ${it.paragraphIndex + 1}]: \"${it.snippet}\"")
      }
      appendLine()
      appendLine("## Personal Notes (${notes.size})")
      if (notes.isEmpty()) appendLine("- None") else notes.forEach {
        appendLine("### Section ${it.sectionNumber}: ${it.sectionTitle}")
        appendLine(it.noteText)
        appendLine()
      }
    }
  }
}
