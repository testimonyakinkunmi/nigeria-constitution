package com.aistudio.constitutionng.core.data.repository

import com.aistudio.constitutionng.core.data.local.ConstitutionDao
import com.aistudio.constitutionng.core.data.local.ConstitutionSeeder
import com.aistudio.constitutionng.core.data.local.RecentSearchEntity
import com.aistudio.constitutionng.core.data.local.StudyDao
import com.aistudio.constitutionng.core.data.local.toDomain
import com.aistudio.constitutionng.core.data.search.SearchQueryNormalizer
import com.aistudio.constitutionng.core.model.AlterationAct
import com.aistudio.constitutionng.core.model.ChapterSummary
import com.aistudio.constitutionng.core.model.ConstitutionSection
import com.aistudio.constitutionng.core.model.RecentSearch
import com.aistudio.constitutionng.core.model.RightsCard
import com.aistudio.constitutionng.core.model.SearchHit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConstitutionRepository @Inject constructor(
  private val constitutionDao: ConstitutionDao,
  private val studyDao: StudyDao,
  private val seeder: ConstitutionSeeder,
) {
  suspend fun ensureSeeded() {
    seeder.ensureSeededAndHealthy()
  }

  fun observeChapters(): Flow<List<ChapterSummary>> =
    combine(
      constitutionDao.observeChapters(),
      constitutionDao.observeAllSections(),
      studyDao.observeReadSectionNumbers(),
    ) { rows, allSections, readList ->
      val readSet = readList.toSet()
      val byChapter = allSections.groupBy { it.chapter }
      rows.map { row ->
        val chapterSections = byChapter[row.chapter].orEmpty()
        val firstNum = chapterSections.firstOrNull()?.sectionNumber ?: row.firstSectionNumber
        val readInChapter = chapterSections.count { it.sectionNumber in readSet }
        ChapterSummary(
          chapter = row.chapter,
          firstSectionNumber = firstNum,
          sectionCount = row.sectionCount,
          readCount = readInChapter,
          isScheduleGroup = row.isScheduleGroup,
        )
      }
    }

  fun observeSectionsByChapter(chapter: String): Flow<List<ConstitutionSection>> =
    constitutionDao.observeSectionsByChapter(chapter).map { list -> list.map { it.toDomain() } }

  fun observeAllSections(): Flow<List<ConstitutionSection>> =
    constitutionDao.observeAllSections().map { list -> list.map { it.toDomain() } }

  fun observeSection(sectionNumber: String): Flow<ConstitutionSection?> =
    constitutionDao.observeSection(sectionNumber).map { it?.toDomain() }

  suspend fun getSection(sectionNumber: String): ConstitutionSection? =
    constitutionDao.getSection(sectionNumber)?.toDomain()

  fun observeRightsCards(): Flow<List<RightsCard>> =
    constitutionDao.observeRightsCards().map { list -> list.map { it.toDomain() } }

  fun observeAlterations(): Flow<List<AlterationAct>> =
    constitutionDao.observeAlterations().map { list -> list.map { it.toDomain() } }

  fun observeRecentSearches(): Flow<List<RecentSearch>> =
    studyDao.observeRecentSearches().map { list -> list.map { it.toDomain() } }

  suspend fun recordSearch(query: String) {
    val clean = query.trim()
    if (clean.length < 2) return
    studyDao.insertRecentSearch(RecentSearchEntity(query = clean, searchedAt = System.currentTimeMillis()))
  }

  suspend fun clearRecentSearches() {
    studyDao.clearRecentSearches()
  }

  suspend fun search(rawQuery: String): List<SearchHit> = withContext(Dispatchers.IO) {
    seeder.ensureSeededAndHealthy()
    val norm = SearchQueryNormalizer.normalize(rawQuery)
    if (norm.raw.isBlank()) return@withContext emptyList()

    val hits = mutableListOf<SearchHit>()
    val seenSectionKeys = mutableSetOf<String>()
    val seenRightsIds = mutableSetOf<String>()

    // 1. Direct section number hit
    norm.directSectionCandidate?.let { secNum ->
      constitutionDao.getSection(secNum)?.toDomain()?.let { sec ->
        hits.add(
          SearchHit.SectionHit(
            section = sec,
            snippet = sec.body.firstOrNull().orEmpty().take(180),
            score = 10_000,
          )
        )
        seenSectionKeys.add(sec.sectionNumber)
      }
    }

    // 2. Rights Cards FTS + token relevance (promotes primarySection too)
    val rightsScores = mutableMapOf<String, Int>()
    val allRights = constitutionDao.getAllRightsCards().map { it.toDomain() }
    val andRightsQuery = SearchQueryNormalizer.toFtsAndQuery(norm.expandedTokens)
    val orRightsQuery = SearchQueryNormalizer.toFtsOrQuery(norm.expandedTokens)

    val ftsRights = buildList {
      if (andRightsQuery != null) addAll(runCatching { constitutionDao.searchRightsFts(andRightsQuery, 10) }.getOrDefault(emptyList()))
      if (orRightsQuery != null) addAll(runCatching { constitutionDao.searchRightsFts(orRightsQuery, 15) }.getOrDefault(emptyList()))
    }
    ftsRights.forEach { entity ->
      val card = entity.toDomain()
      if (seenRightsIds.add(card.id)) {
        val haystack = "${card.situation} ${card.plainSummary} ${card.keyTakeaway} ${card.category}".lowercase()
        val overlap = norm.expandedTokens.count { haystack.contains(it) }
        val score = 700 + overlap * 180
        hits.add(SearchHit.RightsHit(card = card, score = score))
        rightsScores[card.primarySection] = maxOf(rightsScores[card.primarySection] ?: 0, score + 120)
      }
    }
    // Lightweight fallback substring matching on rights cards for partial misspellings
    if (seenRightsIds.isEmpty() && norm.expandedTokens.isNotEmpty()) {
      allRights.forEach { card ->
        val haystack = "${card.situation} ${card.plainSummary} ${card.keyTakeaway}".lowercase()
        val overlap = norm.expandedTokens.count { tok -> tok.length >= 3 && haystack.contains(tok.take(4)) }
        if (overlap > 0 && seenRightsIds.add(card.id)) {
          val score = 500 + overlap * 150
          hits.add(SearchHit.RightsHit(card = card, score = score))
          rightsScores[card.primarySection] = maxOf(rightsScores[card.primarySection] ?: 0, score + 100)
        }
      }
    }

    // Ensure sections linked by top matched rights cards are included & boosted
    rightsScores.entries.sortedByDescending { it.value }.take(3).forEach { (secNum, boost) ->
      if (seenSectionKeys.add(secNum)) {
        constitutionDao.getSection(secNum)?.toDomain()?.let { sec ->
          hits.add(
            SearchHit.SectionHit(
              section = sec,
              snippet = sec.body.firstOrNull().orEmpty().take(180),
              score = boost,
            )
          )
        }
      }
    }

    // 3. Constitutional sections FTS AND -> FTS OR -> LIKE fallback
    val ftsAnd = SearchQueryNormalizer.toFtsAndQuery(norm.contentTokens)
    val ftsAndExpanded = SearchQueryNormalizer.toFtsAndQuery(norm.expandedTokens)
    val ftsOrExpanded = SearchQueryNormalizer.toFtsOrQuery(norm.expandedTokens)

    val candidateSections = buildList {
      if (ftsAnd != null) addAll(runCatching { constitutionDao.searchSectionsFts(ftsAnd, 25) }.getOrDefault(emptyList()))
      if (ftsAndExpanded != null) addAll(runCatching { constitutionDao.searchSectionsFts(ftsAndExpanded, 25) }.getOrDefault(emptyList()))
      if (size < 10 && ftsOrExpanded != null) addAll(runCatching { constitutionDao.searchSectionsFts(ftsOrExpanded, 35) }.getOrDefault(emptyList()))
      if (isEmpty()) addAll(constitutionDao.searchSectionsLike("%${norm.raw}%", 20))
    }

    candidateSections.forEach { entity ->
      val sec = entity.toDomain()
      if (seenSectionKeys.add(sec.sectionNumber)) {
        val titleLower = sec.title.lowercase()
        val bodyLower = entity.plainBodyText.lowercase()
        val titleOverlap = norm.expandedTokens.count { titleLower.contains(it) }
        val bodyOverlap = norm.expandedTokens.count { bodyLower.contains(it) }
        val phraseBonus = if (bodyLower.contains(norm.raw.lowercase()) || titleLower.contains(norm.raw.lowercase())) 500 else 0
        val rightsBoost = rightsScores[sec.sectionNumber] ?: 0
        val score = 300 + phraseBonus + titleOverlap * 240 + bodyOverlap * 90 + rightsBoost

        val matchingParagraph =
          sec.body.firstOrNull { para ->
            val pLower = para.lowercase()
            norm.expandedTokens.any { pLower.contains(it) }
          } ?: sec.body.firstOrNull().orEmpty()

        hits.add(
          SearchHit.SectionHit(
            section = sec,
            snippet = matchingParagraph.take(180),
            score = score,
          )
        )
      }
    }

    hits.sortedByDescending { it.score }
  }
}
