package com.aistudio.constitutionng.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aistudio.constitutionng.core.data.local.ConstitutionDatabase
import com.aistudio.constitutionng.core.data.local.ConstitutionSeeder
import com.aistudio.constitutionng.core.data.repository.ConstitutionRepository
import com.aistudio.constitutionng.core.data.repository.StudyRepository
import com.aistudio.constitutionng.core.model.CitationFormatter
import com.aistudio.constitutionng.core.model.SearchHit
import com.aistudio.constitutionng.core.model.SixthAlterationCutoff
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ConstitutionDataTest {

  private lateinit var context: Context
  private lateinit var db: ConstitutionDatabase
  private lateinit var seeder: ConstitutionSeeder
  private lateinit var constitutionRepo: ConstitutionRepository
  private lateinit var studyRepo: StudyRepository

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, ConstitutionDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    val json = Json {
      ignoreUnknownKeys = true
      isLenient = true
    }
    seeder = ConstitutionSeeder(context, db, json)
    constitutionRepo = ConstitutionRepository(db.constitutionDao(), db.studyDao(), seeder)
    studyRepo = StudyRepository(db.studyDao(), db.constitutionDao())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `prepopulation asserts exact 8 chapters 328 sections 7 schedules 25 rights cards`() = runTest {
    constitutionRepo.ensureSeeded()

    val dao = db.constitutionDao()
    assertEquals(ConstitutionSeeder.EXPECTED_CHAPTERS, dao.countChapters())
    assertEquals(ConstitutionSeeder.EXPECTED_SECTIONS, dao.countNonScheduleSections())
    assertEquals(ConstitutionSeeder.EXPECTED_SCHEDULES, dao.countSchedules())
    assertEquals(ConstitutionSeeder.EXPECTED_RIGHTS_CARDS, dao.countRightsCards())
    assertEquals(ConstitutionSeeder.EXPECTED_ALTERATIONS, dao.countAlterationActs())

    // Verify inserted sections exist
    val sec16A = constitutionRepo.getSection("16A")
    val sec254C = constitutionRepo.getSection("254C")
    val sec35 = constitutionRepo.getSection("35")
    assertEquals("Food Security", sec16A?.title)
    assertEquals("Jurisdiction", sec254C?.title)
    assertEquals("Right to personal liberty", sec35?.title)
  }

  @Test
  fun `search arrested without being told why returns section 35 in top 3`() = runTest {
    constitutionRepo.ensureSeeded()

    val results = constitutionRepo.search("arrested without being told why")
    val top3Sections =
      results.take(3).mapNotNull { hit ->
        when (hit) {
          is SearchHit.SectionHit -> hit.section.sectionNumber
          is SearchHit.RightsHit -> hit.card.primarySection
        }
      }
    assertTrue("Expected s.35 in top 3, got $top3Sections", "35" in top3Sections)
  }

  @Test
  fun `search supports typo tolerance direct section lookup and zero results`() = runTest {
    constitutionRepo.ensureSeeded()

    val typoHits = constitutionRepo.search("arested by polic")
    assertTrue(typoHits.any { (it as? SearchHit.SectionHit)?.section?.sectionNumber == "35" || (it as? SearchHit.RightsHit)?.card?.primarySection == "35" })

    val directHits = constitutionRepo.search("s.35(1)")
    assertEquals("35", (directHits.first() as SearchHit.SectionHit).section.sectionNumber)

    val emptyHits = constitutionRepo.search("xyzzyplughfoobar")
    assertTrue(emptyHits.isEmpty())
  }

  @Test
  fun `database corruption rebuilds bundled text while preserving user bookmarks`() = runTest {
    constitutionRepo.ensureSeeded()
    val sec35 = constitutionRepo.getSection("35")!!
    studyRepo.toggleBookmark(sec35)

    // Simulate corrupt/missing constitutional rows
    db.constitutionDao().deleteAllSections()
    assertEquals(0, db.constitutionDao().countNonScheduleSections())

    // Recovery path
    constitutionRepo.ensureSeeded()
    assertEquals(ConstitutionSeeder.EXPECTED_SECTIONS, db.constitutionDao().countNonScheduleSections())
    assertEquals(1, studyRepo.observeBookmarks().first().size)
    assertEquals("35", studyRepo.observeBookmarks().first().first().sectionNumber)
  }

  @Test
  fun `citation formatter and sixth alteration cutoff behave accurately`() = runTest {
    assertEquals("Section 35(1), CFRN 1999 (as altered)", CitationFormatter.format("35", "1"))
    assertEquals("First Schedule, CFRN 1999 (as altered)", CitationFormatter.format("Schedule 1", isSchedule = true))
    assertTrue(SixthAlterationCutoff.isAffected("214"))
    assertTrue(SixthAlterationCutoff.isAffected("215"))
    assertTrue(SixthAlterationCutoff.isAffected("Schedule 2"))
    assertFalse(SixthAlterationCutoff.isAffected("35"))
  }

  @Test
  fun `study export generates offline markdown without network`() = runTest {
    constitutionRepo.ensureSeeded()
    val sec35 = constitutionRepo.getSection("35")!!
    studyRepo.toggleBookmark(sec35)
    studyRepo.toggleHighlight("35", 0, sec35.body.first())
    studyRepo.saveNote("35", sec35.title, "Key police detention safeguard.")

    val markdown = studyRepo.exportStudyBundleText()
    assertTrue(markdown.contains("Section 35: Right to personal liberty"))
    assertTrue(markdown.contains("Key police detention safeguard."))
  }
}
