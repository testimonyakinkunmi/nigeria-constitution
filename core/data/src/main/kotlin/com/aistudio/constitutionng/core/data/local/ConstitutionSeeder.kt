package com.aistudio.constitutionng.core.data.local

import android.content.Context
import androidx.room.withTransaction
import com.aistudio.constitutionng.core.model.AlterationAct
import com.aistudio.constitutionng.core.model.ConstitutionSection
import com.aistudio.constitutionng.core.model.RightsCard
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConstitutionSeeder @Inject constructor(
  @ApplicationContext private val context: Context,
  private val database: ConstitutionDatabase,
  private val json: Json,
) {
  private val mutex = Mutex()

  suspend fun ensureSeededAndHealthy(): Unit = mutex.withLock {
    withContext(Dispatchers.IO) {
      val dao = database.constitutionDao()
      val isHealthy =
        try {
          val sectionsCount = dao.countNonScheduleSections()
          val schedulesCount = dao.countSchedules()
          val chaptersCount = dao.countChapters()
          val rightsCount = dao.countRightsCards()
          val alterationsCount = dao.countAlterationActs()
          val ftsProbe = dao.searchSectionsFts("Constitution*", limit = 1)
          sectionsCount == EXPECTED_SECTIONS &&
            schedulesCount == EXPECTED_SCHEDULES &&
            chaptersCount == EXPECTED_CHAPTERS &&
            rightsCount == EXPECTED_RIGHTS_CARDS &&
            alterationsCount == EXPECTED_ALTERATIONS &&
            ftsProbe.isNotEmpty()
        } catch (_: Exception) {
          false
        }

      if (!isHealthy) {
        rebuildFromAssets()
      }
    }
  }

  suspend fun rebuildFromAssets() {
    val sections: List<ConstitutionSection> =
      context.assets.open(ASSET_CONSTITUTION).bufferedReader().use {
        json.decodeFromString(it.readText())
      }
    val rights: List<RightsCard> =
      context.assets.open(ASSET_RIGHTS).bufferedReader().use {
        json.decodeFromString(it.readText())
      }
    val alterations: List<AlterationAct> =
      context.assets.open(ASSET_ALTERATIONS).bufferedReader().use {
        json.decodeFromString(it.readText())
      }

    val dao = database.constitutionDao()
    database.withTransaction {
      dao.deleteAllSections()
      dao.deleteAllRightsCards()
      dao.deleteAllAlterations()

      dao.insertSections(sections.map { it.toEntity() })
      dao.insertRightsCards(rights.mapIndexed { idx, card -> card.toEntity(idx + 1) })
      dao.insertAlterationActs(alterations.mapIndexed { idx, act -> act.toEntity(idx + 1) })

      dao.rebuildSectionsFts()
      dao.rebuildRightsFts()
    }
  }

  companion object {
    const val EXPECTED_CHAPTERS = 8
    const val EXPECTED_SECTIONS = 328
    const val EXPECTED_SCHEDULES = 7
    const val EXPECTED_TOTAL_UNITS = EXPECTED_SECTIONS + EXPECTED_SCHEDULES
    const val EXPECTED_RIGHTS_CARDS = 25
    const val EXPECTED_ALTERATIONS = 7

    private const val ASSET_CONSTITUTION = "constitution_cfrn_1999.json"
    private const val ASSET_RIGHTS = "rights_cards.json"
    private const val ASSET_ALTERATIONS = "alteration_timeline.json"
  }
}
