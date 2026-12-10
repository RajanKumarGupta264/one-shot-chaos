package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.game.data.GameDatabase
import com.example.game.data.SaveRepository
import com.example.game.level.LevelGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: GameDatabase
    private lateinit var repo: SaveRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, GameDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SaveRepository(db.gameDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun appNameMatchesOneShotChaosBranding() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("One Shot Chaos", context.getString(R.string.app_name))
    }

    @Test
    fun saveProgressionUnlocksNextLevelPreventsDuplicateRewardsAndSupportsJsonRoundTrip() = runTest {
        repo.ensureInitialized()
        val level1 = LevelGenerator.getCampaignLevel(1)

        // First clear grants full reward & unlocks Level 2
        val firstClear = repo.recordLevelVictory(level1, starsEarned = 3, shotsUsed = 1, ricochets = 0, chains = 0, portals = 0, gravityFlips = 0)
        assertTrue(firstClear.isFirstClear)
        assertTrue(firstClear.coinsEarned > 0)
        assertEquals(2, repo.profileFlow.first().highestUnlockedLevel)

        // Replaying with same stars must NOT award duplicate first-clear coins
        val replay = repo.recordLevelVictory(level1, starsEarned = 3, shotsUsed = 1, ricochets = 0, chains = 0, portals = 0, gravityFlips = 0)
        assertFalse(replay.isFirstClear)
        assertEquals(0, replay.coinsEarned)

        // Versioned JSON export & import restores progress cleanly
        val exportedJson = repo.exportSaveJson()
        val imported = repo.importSaveJson(exportedJson)
        assertTrue(imported.isSuccess)
        assertEquals(1, imported.getOrNull())
        assertEquals(2, repo.profileFlow.first().highestUnlockedLevel)
    }
}
