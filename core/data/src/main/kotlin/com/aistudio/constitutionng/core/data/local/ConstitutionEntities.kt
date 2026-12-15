package com.aistudio.constitutionng.core.data.local

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.PrimaryKey

@Entity(tableName = "constitution_sections")
data class ConstitutionSectionEntity(
  @PrimaryKey val sectionNumber: String,
  val chapter: String,
  val part: String,
  val title: String,
  val bodyJson: String,
  val subsectionsJson: String,
  val plainBodyText: String,
  val amendmentHistoryJson: String,
  val isSchedule: Boolean,
  val displayOrder: Int,
)

@Fts4(contentEntity = ConstitutionSectionEntity::class)
@Entity(tableName = "constitution_sections_fts")
data class ConstitutionSectionFtsEntity(
  val sectionNumber: String,
  val chapter: String,
  val part: String,
  val title: String,
  val plainBodyText: String,
)

@Entity(tableName = "rights_cards")
data class RightsCardEntity(
  @PrimaryKey val id: String,
  val category: String,
  val situation: String,
  val plainSummary: String,
  val keyTakeaway: String,
  val citedSectionsJson: String,
  val primarySection: String,
  val verifiedNote: String,
  val displayOrder: Int,
)

@Fts4(contentEntity = RightsCardEntity::class)
@Entity(tableName = "rights_cards_fts")
data class RightsCardFtsEntity(
  val category: String,
  val situation: String,
  val plainSummary: String,
  val keyTakeaway: String,
  val primarySection: String,
)

@Entity(tableName = "alteration_acts")
data class AlterationActEntity(
  @PrimaryKey val id: String,
  val title: String,
  val assentDate: String,
  val status: String,
  val summary: String,
  val affectedSectionsJson: String,
  val displayOrder: Int,
)

@Entity(tableName = "bookmark_folders")
data class BookmarkFolderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val colorHex: Long,
  val createdAt: Long,
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
  @PrimaryKey val sectionNumber: String,
  val title: String,
  val chapter: String,
  val folderId: Long?,
  val createdAt: Long,
)

@Entity(tableName = "section_highlights")
data class SectionHighlightEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val sectionNumber: String,
  val paragraphIndex: Int,
  val snippet: String,
  val colorIndex: Int,
  val createdAt: Long,
)

@Entity(tableName = "personal_notes")
data class PersonalNoteEntity(
  @PrimaryKey val sectionNumber: String,
  val sectionTitle: String,
  val noteText: String,
  val updatedAt: Long,
)

@Entity(tableName = "read_sections")
data class ReadSectionEntity(
  @PrimaryKey val sectionNumber: String,
  val readAt: Long,
)

@Entity(tableName = "reading_progress")
data class ReadingProgressEntity(
  @PrimaryKey val id: Int = 1,
  val lastSectionNumber: String,
  val lastSectionTitle: String,
  val lastChapter: String,
  val scrollIndex: Int,
  val updatedAt: Long,
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
  @PrimaryKey val query: String,
  val searchedAt: Long,
)
