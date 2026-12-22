package com.chori503.netpilot.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.chori503.netpilot.core.data.db.NetPilotDatabase
import com.chori503.netpilot.core.data.repository.RoomActivityLogRepository
import com.chori503.netpilot.core.data.repository.RoomManagedRuleRepository
import com.chori503.netpilot.core.data.repository.RoomProtectedDeviceRepository
import com.chori503.netpilot.domain.access.AccessAction
import com.chori503.netpilot.domain.access.ProtectedDevice
import com.chori503.netpilot.domain.activity.ActivityEntry
import com.chori503.netpilot.domain.activity.ActivityOutcome
import com.chori503.netpilot.domain.model.AccessRule
import com.chori503.netpilot.domain.model.AccessRuleType
import com.chori503.netpilot.domain.model.MacAddress
import com.chori503.netpilot.domain.router.RouterId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class RepositoriesInstrumentedTest {

    private lateinit var db: NetPilotDatabase
    private val mac = MacAddress.parse("A4:5E:60:0B:1C:2D")!!
    private val now = Instant.parse("2026-11-26T18:00:00Z")

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), NetPilotDatabase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun protectedDevicesAreSavedRelabelledAndRemoved() = runTest {
        val repo = RoomProtectedDeviceRepository(db.protectedDeviceDao())

        repo.save(ProtectedDevice(mac, "PC", now))
        repo.save(ProtectedDevice(mac, "PC de Jorge", now))

        assertEquals(listOf("PC de Jorge"), repo.observeAll().first().map { it.label })
        assertEquals(setOf(mac), repo.protectedMacs())

        repo.remove(mac)
        assertTrue(repo.protectedMacs().isEmpty())
    }

    @Test
    fun managedRulesAreScopedPerRouter() = runTest {
        val repo = RoomManagedRuleRepository(db.managedRuleDao(), Clock.fixed(now, ZoneOffset.UTC))
        val rule = AccessRule(mac, AccessRuleType.WIFI_DENY)

        repo.markApplied(RouterId(1), rule)

        assertEquals(setOf(rule), repo.rulesFor(RouterId(1)))
        assertTrue(repo.rulesFor(RouterId(2)).isEmpty())

        repo.markRemoved(RouterId(1), rule)
        assertTrue(repo.rulesFor(RouterId(1)).isEmpty())
    }

    @Test
    fun activityLogReturnsMostRecentFirst() = runTest {
        val repo = RoomActivityLogRepository(db.activityLogDao())
        val older = ActivityEntry(now, RouterId(1), null, AccessAction.BLOCK_INTERNET, mac, ActivityOutcome.Confirmed)
        val newer = older.copy(timestamp = now.plusSeconds(60), action = AccessAction.UNBLOCK_INTERNET)

        repo.record(older)
        repo.record(newer)

        assertEquals(listOf(newer, older), repo.observeRecent(limit = 10).first())
    }
}
