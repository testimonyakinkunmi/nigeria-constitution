package com.aistudio.constitutionng.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class ChapterCountRow(
  val chapter: String,
  val firstSectionNumber: String,
  val sectionCount: Int,
  val isScheduleGroup: Boolean,
  val minOrder: Int,
)

@Dao
interface ConstitutionDao {
  @Query("SELECT COUNT(*) FROM constitution_sections WHERE isSchedule = 0")
  suspend fun countNonScheduleSections(): Int

  @Query("SELECT COUNT(*) FROM constitution_sections WHERE isSchedule = 1")
  suspend fun countSchedules(): Int

  @Query("SELECT COUNT(DISTINCT chapter) FROM constitution_sections WHERE isSchedule = 0")
  suspend fun countChapters(): Int

  @Query("SELECT COUNT(*) FROM rights_cards")
  suspend fun countRightsCards(): Int

  @Query("SELECT COUNT(*) FROM alteration_acts")
  suspend fun countAlterationActs(): Int

  @Query(
    """
    SELECT chapter,
           MIN(sectionNumber) AS firstSectionNumber,
           COUNT(*) AS sectionCount,
           MAX(CASE WHEN isSchedule = 1 THEN 1 ELSE 0 END) AS isScheduleGroup,
           MIN(displayOrder) AS minOrder
    FROM constitution_sections
    GROUP BY chapter
    ORDER BY minOrder ASC
    """
  )
  fun observeChapters(): Flow<List<ChapterCountRow>>

  @Query("SELECT * FROM constitution_sections WHERE chapter = :chapter ORDER BY displayOrder ASC")
  fun observeSectionsByChapter(chapter: String): Flow<List<ConstitutionSectionEntity>>

  @Query("SELECT * FROM constitution_sections ORDER BY displayOrder ASC")
  fun observeAllSections(): Flow<List<ConstitutionSectionEntity>>

  @Query("SELECT * FROM constitution_sections WHERE sectionNumber = :sectionNumber LIMIT 1")
  fun observeSection(sectionNumber: String): Flow<ConstitutionSectionEntity?>

  @Query("SELECT * FROM constitution_sections WHERE sectionNumber = :sectionNumber LIMIT 1")
  suspend fun getSection(sectionNumber: String): ConstitutionSectionEntity?

  @Query(
    """
    SELECT cs.* FROM constitution_sections cs
    JOIN constitution_sections_fts fts ON cs.rowid = fts.rowid
    WHERE constitution_sections_fts MATCH :ftsQuery
    LIMIT :limit
    """
  )
  suspend fun searchSectionsFts(ftsQuery: String, limit: Int = 40): List<ConstitutionSectionEntity>

  @Query(
    """
    SELECT * FROM constitution_sections
    WHERE sectionNumber LIKE :likeQuery
       OR title LIKE :likeQuery
       OR plainBodyText LIKE :likeQuery
    ORDER BY displayOrder ASC
    LIMIT :limit
    """
  )
  suspend fun searchSectionsLike(likeQuery: String, limit: Int = 30): List<ConstitutionSectionEntity>

  @Query("SELECT * FROM rights_cards ORDER BY displayOrder ASC")
  fun observeRightsCards(): Flow<List<RightsCardEntity>>

  @Query("SELECT * FROM rights_cards ORDER BY displayOrder ASC")
  suspend fun getAllRightsCards(): List<RightsCardEntity>

  @Query(
    """
    SELECT rc.* FROM rights_cards rc
    JOIN rights_cards_fts fts ON rc.rowid = fts.rowid
    WHERE rights_cards_fts MATCH :ftsQuery
    LIMIT :limit
    """
  )
  suspend fun searchRightsFts(ftsQuery: String, limit: Int = 20): List<RightsCardEntity>

  @Query("SELECT * FROM alteration_acts ORDER BY displayOrder ASC")
  fun observeAlterations(): Flow<List<AlterationActEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSections(items: List<ConstitutionSectionEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRightsCards(items: List<RightsCardEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAlterationActs(items: List<AlterationActEntity>)

  @Query("DELETE FROM constitution_sections")
  suspend fun deleteAllSections()

  @Query("DELETE FROM rights_cards")
  suspend fun deleteAllRightsCards()

  @Query("DELETE FROM alteration_acts")
  suspend fun deleteAllAlterations()

  @Query("INSERT INTO constitution_sections_fts(constitution_sections_fts) VALUES('rebuild')")
  suspend fun rebuildSectionsFts()

  @Query("INSERT INTO rights_cards_fts(rights_cards_fts) VALUES('rebuild')")
  suspend fun rebuildRightsFts()
}

@Dao
interface StudyDao {
  @Query("SELECT * FROM bookmark_folders ORDER BY createdAt ASC")
  fun observeFolders(): Flow<List<BookmarkFolderEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFolder(folder: BookmarkFolderEntity): Long

  @Query("UPDATE bookmarks SET folderId = NULL WHERE folderId = :folderId")
  suspend fun clearFolderFromBookmarks(folderId: Long)

  @Query("DELETE FROM bookmark_folders WHERE id = :folderId")
  suspend fun deleteFolder(folderId: Long)

  @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
  fun observeBookmarks(): Flow<List<BookmarkEntity>>

  @Query("SELECT * FROM bookmarks WHERE sectionNumber = :sectionNumber LIMIT 1")
  fun observeBookmarkForSection(sectionNumber: String): Flow<BookmarkEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBookmark(bookmark: BookmarkEntity)

  @Query("DELETE FROM bookmarks WHERE sectionNumber = :sectionNumber")
  suspend fun deleteBookmark(sectionNumber: String)

  @Query("UPDATE bookmarks SET folderId = :folderId WHERE sectionNumber = :sectionNumber")
  suspend fun updateBookmarkFolder(sectionNumber: String, folderId: Long?)

  @Query("SELECT * FROM section_highlights WHERE sectionNumber = :sectionNumber ORDER BY paragraphIndex ASC")
  fun observeHighlightsForSection(sectionNumber: String): Flow<List<SectionHighlightEntity>>

  @Query("SELECT * FROM section_highlights ORDER BY createdAt DESC")
  fun observeAllHighlights(): Flow<List<SectionHighlightEntity>>

  @Query("SELECT * FROM section_highlights WHERE sectionNumber = :sectionNumber AND paragraphIndex = :paragraphIndex LIMIT 1")
  suspend fun getHighlight(sectionNumber: String, paragraphIndex: Int): SectionHighlightEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertHighlight(highlight: SectionHighlightEntity)

  @Query("DELETE FROM section_highlights WHERE sectionNumber = :sectionNumber AND paragraphIndex = :paragraphIndex")
  suspend fun deleteHighlight(sectionNumber: String, paragraphIndex: Int)

  @Query("SELECT * FROM personal_notes WHERE sectionNumber = :sectionNumber LIMIT 1")
  fun observeNoteForSection(sectionNumber: String): Flow<PersonalNoteEntity?>

  @Query("SELECT * FROM personal_notes ORDER BY updatedAt DESC")
  fun observeAllNotes(): Flow<List<PersonalNoteEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertNote(note: PersonalNoteEntity)

  @Query("DELETE FROM personal_notes WHERE sectionNumber = :sectionNumber")
  suspend fun deleteNote(sectionNumber: String)

  @Query("SELECT * FROM reading_progress WHERE id = 1")
  fun observeReadingProgress(): Flow<ReadingProgressEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertReadingProgress(progress: ReadingProgressEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun markSectionRead(readSection: ReadSectionEntity)

  @Query("SELECT COUNT(*) FROM read_sections")
  fun observeReadCount(): Flow<Int>

  @Query("SELECT sectionNumber FROM read_sections")
  fun observeReadSectionNumbers(): Flow<List<String>>

  @Query("SELECT * FROM recent_searches ORDER BY searchedAt DESC LIMIT 12")
  fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecentSearch(search: RecentSearchEntity)

  @Query("DELETE FROM recent_searches")
  suspend fun clearRecentSearches()
}
