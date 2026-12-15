package com.aistudio.constitutionng.core.model

import kotlinx.serialization.Serializable

@Serializable
data class ConstitutionSection(
  val sectionNumber: String,
  val subsections: List<String>,
  val chapter: String,
  val part: String,
  val title: String,
  val body: List<String>,
  val amendmentHistory: List<String> = emptyList(),
  val isSchedule: Boolean = false,
  val displayOrder: Int = 0,
)

@Serializable
data class RightsCard(
  val id: String,
  val category: String,
  val situation: String,
  val plainSummary: String,
  val keyTakeaway: String,
  val citedSections: List<String>,
  val primarySection: String,
  val verifiedNote: String,
)

@Serializable
enum class AlterationStatus {
  VERIFIED_IN_TEXT,
  GAZETTE_PENDING,
}

@Serializable
data class AlterationAct(
  val id: String,
  val title: String,
  val assentDate: String,
  val status: AlterationStatus,
  val summary: String,
  val affectedSections: List<String>,
)

data class ChapterSummary(
  val chapter: String,
  val firstSectionNumber: String,
  val sectionCount: Int,
  val readCount: Int,
  val isScheduleGroup: Boolean,
)

data class BookmarkFolder(
  val id: Long = 0,
  val name: String,
  val colorHex: Long = 0xFF008751,
  val createdAt: Long = System.currentTimeMillis(),
)

data class Bookmark(
  val sectionNumber: String,
  val title: String,
  val chapter: String,
  val folderId: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
)

data class SectionHighlight(
  val id: Long = 0,
  val sectionNumber: String,
  val paragraphIndex: Int,
  val snippet: String,
  val colorIndex: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
)

data class PersonalNote(
  val sectionNumber: String,
  val sectionTitle: String,
  val noteText: String,
  val updatedAt: Long = System.currentTimeMillis(),
)

data class ReadingProgress(
  val lastSectionNumber: String = "1",
  val lastSectionTitle: String = "Supremacy of the Constitution",
  val lastChapter: String = "Chapter I — General Provisions",
  val scrollIndex: Int = 0,
  val sectionsReadCount: Int = 0,
  val totalSections: Int = 335,
  val updatedAt: Long = 0L,
)

data class RecentSearch(
  val query: String,
  val searchedAt: Long = System.currentTimeMillis(),
)

sealed interface SearchHit {
  val score: Int

  data class SectionHit(
    val section: ConstitutionSection,
    val snippet: String,
    override val score: Int,
  ) : SearchHit

  data class RightsHit(
    val card: RightsCard,
    override val score: Int,
  ) : SearchHit
}

enum class ReaderThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
  GOLD,
}

data class UserPreferences(
  val disclaimerAccepted: Boolean = false,
  val fontScale: Float = 1.0f,
  val readerThemeMode: ReaderThemeMode = ReaderThemeMode.SYSTEM,
  val personalizedAdsEnabled: Boolean = true,
  val preloadAdsOnMetered: Boolean = false,
  val weeklyRightsReminderEnabled: Boolean = false,
  val adFreeUntilEpochMs: Long = 0L,
  val goldThemeUnlockedUntilEpochMs: Long = 0L,
  val appLaunchCount: Int = 0,
)

object SixthAlterationCutoff {
  val AFFECTED_SECTIONS: Set<String> =
    setOf(
      "84",
      "89",
      "121",
      "124",
      "129",
      "153",
      "157",
      "158",
      "160",
      "197",
      "201",
      "202",
      "204",
      "214",
      "215",
      "Schedule 2",
    )

  fun isAffected(sectionNumber: String): Boolean = sectionNumber in AFFECTED_SECTIONS
}

object CitationFormatter {
  fun format(sectionNumber: String, subsectionLabel: String? = null, isSchedule: Boolean = false): String {
    return if (isSchedule || sectionNumber.startsWith("Schedule", ignoreCase = true)) {
      val clean = sectionNumber.replace("Schedule ", "Schedule ")
      val ordinal =
        when (clean.removePrefix("Schedule ").trim()) {
          "1" -> "First Schedule"
          "2" -> "Second Schedule"
          "3" -> "Third Schedule"
          "4" -> "Fourth Schedule"
          "5" -> "Fifth Schedule"
          "6" -> "Sixth Schedule"
          "7" -> "Seventh Schedule"
          else -> clean
        }
      if (!subsectionLabel.isNullOrBlank()) {
        "$ordinal ($subsectionLabel), CFRN 1999 (as altered)"
      } else {
        "$ordinal, CFRN 1999 (as altered)"
      }
    } else {
      val sub = subsectionLabel?.trim().orEmpty()
      val formattedSub = if (sub.startsWith("(")) sub else if (sub.isNotEmpty()) "($sub)" else ""
      "Section $sectionNumber$formattedSub, CFRN 1999 (as altered)"
    }
  }
}
