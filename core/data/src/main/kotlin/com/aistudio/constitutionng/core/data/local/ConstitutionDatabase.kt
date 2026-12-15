package com.aistudio.constitutionng.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.aistudio.constitutionng.core.model.AlterationAct
import com.aistudio.constitutionng.core.model.AlterationStatus
import com.aistudio.constitutionng.core.model.Bookmark
import com.aistudio.constitutionng.core.model.BookmarkFolder
import com.aistudio.constitutionng.core.model.ConstitutionSection
import com.aistudio.constitutionng.core.model.PersonalNote
import com.aistudio.constitutionng.core.model.RecentSearch
import com.aistudio.constitutionng.core.model.RightsCard
import com.aistudio.constitutionng.core.model.SectionHighlight
import kotlinx.serialization.json.Json

@Database(
  entities = [
    ConstitutionSectionEntity::class,
    ConstitutionSectionFtsEntity::class,
    RightsCardEntity::class,
    RightsCardFtsEntity::class,
    AlterationActEntity::class,
    BookmarkFolderEntity::class,
    BookmarkEntity::class,
    SectionHighlightEntity::class,
    PersonalNoteEntity::class,
    ReadSectionEntity::class,
    ReadingProgressEntity::class,
    RecentSearchEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class ConstitutionDatabase : RoomDatabase() {
  abstract fun constitutionDao(): ConstitutionDao
  abstract fun studyDao(): StudyDao
}

private val mapperJson = Json { ignoreUnknownKeys = true }

fun ConstitutionSectionEntity.toDomain(): ConstitutionSection =
  ConstitutionSection(
    sectionNumber = sectionNumber,
    subsections = mapperJson.decodeFromString(subsectionsJson),
    chapter = chapter,
    part = part,
    title = title,
    body = mapperJson.decodeFromString(bodyJson),
    amendmentHistory = mapperJson.decodeFromString(amendmentHistoryJson),
    isSchedule = isSchedule,
    displayOrder = displayOrder,
  )

fun ConstitutionSection.toEntity(): ConstitutionSectionEntity =
  ConstitutionSectionEntity(
    sectionNumber = sectionNumber,
    chapter = chapter,
    part = part,
    title = title,
    bodyJson = mapperJson.encodeToString(body),
    subsectionsJson = mapperJson.encodeToString(subsections),
    plainBodyText = body.joinToString("\n"),
    amendmentHistoryJson = mapperJson.encodeToString(amendmentHistory),
    isSchedule = isSchedule,
    displayOrder = displayOrder,
  )

fun RightsCardEntity.toDomain(): RightsCard =
  RightsCard(
    id = id,
    category = category,
    situation = situation,
    plainSummary = plainSummary,
    keyTakeaway = keyTakeaway,
    citedSections = mapperJson.decodeFromString(citedSectionsJson),
    primarySection = primarySection,
    verifiedNote = verifiedNote,
  )

fun RightsCard.toEntity(order: Int): RightsCardEntity =
  RightsCardEntity(
    id = id,
    category = category,
    situation = situation,
    plainSummary = plainSummary,
    keyTakeaway = keyTakeaway,
    citedSectionsJson = mapperJson.encodeToString(citedSections),
    primarySection = primarySection,
    verifiedNote = verifiedNote,
    displayOrder = order,
  )

fun AlterationActEntity.toDomain(): AlterationAct =
  AlterationAct(
    id = id,
    title = title,
    assentDate = assentDate,
    status = AlterationStatus.valueOf(status),
    summary = summary,
    affectedSections = mapperJson.decodeFromString(affectedSectionsJson),
  )

fun AlterationAct.toEntity(order: Int): AlterationActEntity =
  AlterationActEntity(
    id = id,
    title = title,
    assentDate = assentDate,
    status = status.name,
    summary = summary,
    affectedSectionsJson = mapperJson.encodeToString(affectedSections),
    displayOrder = order,
  )

fun BookmarkFolderEntity.toDomain(): BookmarkFolder =
  BookmarkFolder(id = id, name = name, colorHex = colorHex, createdAt = createdAt)

fun BookmarkEntity.toDomain(): Bookmark =
  Bookmark(
    sectionNumber = sectionNumber,
    title = title,
    chapter = chapter,
    folderId = folderId,
    createdAt = createdAt,
  )

fun SectionHighlightEntity.toDomain(): SectionHighlight =
  SectionHighlight(
    id = id,
    sectionNumber = sectionNumber,
    paragraphIndex = paragraphIndex,
    snippet = snippet,
    colorIndex = colorIndex,
    createdAt = createdAt,
  )

fun PersonalNoteEntity.toDomain(): PersonalNote =
  PersonalNote(
    sectionNumber = sectionNumber,
    sectionTitle = sectionTitle,
    noteText = noteText,
    updatedAt = updatedAt,
  )

fun RecentSearchEntity.toDomain(): RecentSearch =
  RecentSearch(query = query, searchedAt = searchedAt)
