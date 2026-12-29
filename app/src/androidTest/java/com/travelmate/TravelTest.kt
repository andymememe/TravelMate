package com.travelmate

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import android.content.Context
import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class TravelTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    private fun text(value: String) = ui.onNodeWithText(value)
    private fun tap(value: String) = text(value).performScrollTo().performClick()
    private fun fill(label: String, value: String) =
        ui.onNodeWithTag(label).performScrollTo().performTextReplacement(value)

    private fun shown(value: String) {
        ui.waitUntil(10000) { ui.onAllNodesWithText(value).fetchSemanticsNodes().size == 1 }
        text(value).performScrollTo().assertIsDisplayed()
    }

    private fun create(name: String, destination: String, first: String, last: String) {
        shown("新增旅行")
        tap("新增旅行")
        fill("旅行名稱", name)
        fill("目的地", destination)
        fill("開始日期 YYYY-MM-DD", first)
        fill("結束日期 YYYY-MM-DD", last)
        tap("儲存")
        shown("我的旅行")
        shown(name)
    }

    @Test fun tripEditing() {
        create("甲旅行", "東京", "2027-04-01", "2027-04-06")
        create("乙旅行", "京都", "2027-04-03", "2027-04-05")
        tap("甲旅行")
        shown("尚無安排")
        tap("編輯旅行")
        fill("旅行名稱", "東京春遊 B")
        fill("結束日期 YYYY-MM-DD", "2027-03-31")
        tap("儲存")
        shown("請輸入有效日期，結束日不得早於開始日")
        fill("結束日期 YYYY-MM-DD", "2027-04-06")
        tap("儲存")
        shown("尚無安排")
        shown("東京春遊 B")
        tap("旅行清單")
        ui.activityRule.scenario.recreate()
        shown("東京春遊 B")
        shown("乙旅行")
        text("甲旅行").assertDoesNotExist()
    }

    private fun goToDay(offset: Int) {
        shown("前一天")
        repeat(5) {
            if (ui.onAllNodes(hasText("前一天") and isEnabled()).fetchSemanticsNodes().isNotEmpty())
                tap("前一天")
        }
        repeat(offset) { tap("後一天") }
    }

    private fun addStop(name: String) {
        tap("新增活動")
        fill("活動名稱", name)
        fill("當地時間 HH:mm", "10:00")
        if (name == "庭園") {
            fill("地點", "北門")
            fill("備註", "帶水")
        }
        tap("儲存")
        shown("旅行清單")
        shown(name)
    }

    @Test fun moveAndProtect() {
        create("京都散步", "京都", "2027-04-03", "2027-04-05")
        tap("京都散步")
        goToDay(1)
        addStop("市集")
        tap("旅行清單")
        create("東京春遊 A", "東京", "2027-04-01", "2027-04-06")
        tap("東京春遊 A")
        goToDay(2)
        addStop("庭園")
        tap("庭園")
        fill("活動日期 YYYY-MM-DD", "2027-04-07")
        tap("儲存")
        shown("活動日期須在 2027-04-01 至 2027-04-06 之間")
        fill("活動日期 YYYY-MM-DD", "2027-04-04")
        tap("儲存")
        shown("2027-04-04")
        shown("庭園")
        shown("北門")
        shown("帶水")
        text("市集").assertDoesNotExist()
        tap("前一天")
        shown("尚無安排")
        tap("編輯旅行")
        fill("結束日期 YYYY-MM-DD", "2027-04-03")
        tap("儲存")
        shown("請先移動或移除以下活動：\n2027-04-04　庭園")
        tap("取消")
        shown("2027-04-01  –  2027-04-06")
        tap("旅行清單")
        tap("京都散步")
        goToDay(1)
        shown("市集")
        text("庭園").assertDoesNotExist()
    }

    @Test fun cancelAndConfirmDeletion() {
        create("保留", "京都", "2027-04-04", "2027-04-04")
        tap("保留")
        addStop("市集乙")
        tap("旅行清單")
        create("刪除測試", "東京", "2027-04-04", "2027-04-04")
        tap("刪除測試")
        addStop("庭園甲")
        tap("刪除旅行")
        ui.onNodeWithText("將一併刪除 1 筆活動", substring = true).assertIsDisplayed()
        text("取消").performClick()
        shown("庭園甲")
        tap("刪除旅行")
        text("確認刪除").performClick()
        shown("我的旅行")
        text("刪除測試").assertDoesNotExist()
        tap("保留")
        shown("市集乙")
        tap("市集乙")
        tap("刪除活動")
        text("確認刪除").performClick()
        shown("尚無安排")
        tap("刪除旅行")
        ui.onNodeWithText("將一併刪除 0 筆活動", substring = true).assertIsDisplayed()
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        text("確認刪除").assertDoesNotExist()
        shown("尚無安排")
        tap("刪除旅行")
        text("確認刪除").performClick()
        shown("我的旅行")
        text("保留").assertDoesNotExist()
    }

    private fun addFlight() {
        tap("新增航班")
        fill("航班號", "TM101")
        fill("出發機場", "台北桃園")
        fill("出發時間 HH:mm", "23:30")
        fill("出發時區", "Asia/Taipei")
        fill("抵達機場", "東京羽田")
        fill("抵達日期 YYYY-MM-DD", "2027-04-02")
        fill("抵達時間 HH:mm", "03:30")
        fill("抵達時區", "Asia/Tokyo")
        tap("儲存")
        shown("23:30　出發　TM101")
    }

    private fun hotel(name: String, street: Int, end: String) {
        tap("新增住宿")
        fill("住宿名稱", name)
        fill("住宿地址", "東京示例路 $street 號")
        fill("退房日 YYYY-MM-DD", end)
        tap("儲存")
        shown("今晚住處　$name")
    }

    @Test fun tokyoJourney() {
        create("京都散步 B", "京都", "2027-04-03", "2027-04-05")
        tap("京都散步 B")
        goToDay(1)
        addStop("市集")
        tap("旅行清單")
        create("東京春遊", "東京", "2027-04-01", "2027-04-06")
        tap("東京春遊")
        goToDay(1)
        shown("尚無安排")
        tap("新增車班")
        fill("車班名稱", "T02")
        fill("上車站", "羽田機場站")
        fill("上車時間 HH:mm", "06:00")
        fill("上車時區", "Asia/Tokyo")
        fill("下車站", "東京站")
        fill("下車時間 HH:mm", "05:40")
        fill("下車時區", "Asia/Tokyo")
        tap("儲存")
        shown("抵達時間須晚於出發時間")
        fill("下車時間 HH:mm", "06:40")
        tap("儲存")
        shown("06:40　下車　T02")
        tap("前一天")
        shown("尚無安排")
        addFlight()
        tap("後一天")
        shown("03:30　抵達　TM101")
        shown("06:00　上車　T02")
        val arrival = text("03:30　抵達　TM101").getUnclippedBoundsInRoot()
        assertTrue(arrival.top < text("06:00　上車　T02").getUnclippedBoundsInRoot().top)
        tap("羽田機場站")
        fill("上車時間 HH:mm", "07:00")
        fill("下車時間 HH:mm", "07:40")
        tap("儲存")
        shown("07:00　上車　T02")
        shown("07:40　下車　T02")
        text("06:00　上車　T02").assertDoesNotExist()
        text("06:40　下車　T02").assertDoesNotExist()
        shown("東京羽田")
        hotel("甲飯店", 1, "2027-04-04")
        shown("入住　甲飯店")
        tap("後一天")
        shown("2027-04-03")
        shown("東京示例路 1 號")
        shown("尚無安排")
        tap("後一天")
        shown("退房　甲飯店")
        addStop("庭園")
        hotel("乙飯店", 2, "2027-04-06")
        shown("入住　乙飯店")
        shown("退房　甲飯店")
        shown("庭園")
        text("今晚住處　甲飯店").assertDoesNotExist()
        text("市集").assertDoesNotExist()
        tap("後一天")
        shown("2027-04-05")
        shown("東京示例路 2 號")
        tap("後一天")
        shown("退房　乙飯店")
        shown("今晚未訂房")
        tap("退房　乙飯店")
        fill("入住日 YYYY-MM-DD", "2027-04-03")
        shown("與「甲飯店」住宿重疊，儲存會保留兩筆。")
        tap("儲存")
        shown("今晚住宿重疊")
        shown("今晚住處　甲飯店")
        tap("今晚住處　乙飯店")
        fill("入住日 YYYY-MM-DD", "2027-04-04")
        tap("儲存")
        shown("退房　甲飯店")
        shown("今晚住處　乙飯店")
        text("今晚住宿重疊").assertDoesNotExist()
        tap("編輯旅行")
        fill("結束日期 YYYY-MM-DD", "2027-04-05")
        tap("儲存")
        shown("請先移動或移除以下紀錄：\n2027-04-06　乙飯店")
        tap("取消")
        shown("旅行清單")
        tap("刪除旅行")
        ui.onNodeWithText("1 筆活動、2 筆交通、2 筆住宿", substring = true).assertIsDisplayed()
        text("取消").performClick()
        shown("今晚住處　乙飯店")
    }

    @Test fun overnightFlight() {
        create("航班測試", "東京", "2027-04-01", "2027-04-06")
        tap("航班測試")
        goToDay(0)
        shown("尚無安排")
        addFlight()
        text("東京羽田").assertDoesNotExist()
        tap("後一天")
        shown("03:30　抵達　TM101")
        repeat(2) { index ->
            tap("東京羽田")
            val target = if (index % 2 == 0) "2027-04-03" else "2027-04-02"
            fill("抵達日期 YYYY-MM-DD", target)
            tap("儲存")
            shown("23:30　出發　TM101")
            tap("後一天")
            if (index % 2 == 0) tap("後一天")
            shown("東京羽田")
        }
        tap("東京羽田")
        fill("抵達日期 YYYY-MM-DD", "2027-04-03")
        tap("儲存")
        shown("23:30　出發　TM101")
        tap("後一天")
        shown("尚無安排")
        tap("後一天")
        shown("東京羽田")
        tap("東京羽田")
        tap("移除航班")
        ui.onNode(hasText("取消") and hasAnyAncestor(isDialog()) and
            hasAnySibling(hasText("確認刪除"))).performClick()
        tap("移除航班")
        text("確認刪除").performClick()
        shown("尚無安排")
        goToDay(0)
        shown("2027-04-01")
        shown("尚無安排")
    }

    @Test fun reopenDatabase() = runBlocking {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "synthetic.db"
        var removedId = 0L
        fun open() = Room.databaseBuilder(context, TravelDatabase::class.java, file).build()
        suspend fun withDatabase(block: suspend (TravelDatabase) -> Unit) {
            val db = open()
            try { block(db) } finally { db.close() }
        }
        try {
            val trip = Trip("甲", "東京", "2027-04-01", "2027-04-06")
            withDatabase { db ->
                val repo = TravelRepository(db.dao())
                repo.save(trip)
                repo.save(trip.copy(name = "乙"))
                val saved = repo.trips.first().first()
                repo.save(saved.copy(name = "春遊"))
                val invalid = runCatching { repo.save(saved.copy(end = "2027-03-01")) }
                assertTrue(invalid.exceptionOrNull() is IllegalArgumentException)
                val other = repo.trips.first().last()
                val day = "2027-04-03"
                val origin = Endpoint("桃園", trip.start, "23:30", "Asia/Taipei")
                val flight = Transport(saved.id, "TM101", true, origin,
                    Endpoint("羽田", "2027-04-02", "03:30", "Asia/Tokyo"))
                val before = repo.counts(saved)
                assertNull(repo.save(flight))
                assertEquals(0, repo.remove(saved, before))
                val ticket = repo.rides(saved.id, trip.start).first().single()
                assertNotNull(repo.save(ticket.copy(tripId = other.id)))
                assertEquals(0, repo.remove(ticket.copy(tripId = other.id)))
                assertTrue(repo.save(saved.copy(start = day))!!.contains(trip.start))
                assertEquals(1, repo.remove(ticket))
                val hotel = Stay(saved.id, "甲飯店", "地址", day, trip.end)
                assertNotNull(repo.save(hotel.copy(checkOut = day)))
                assertNotNull(repo.save(hotel.copy(checkOut = "2027-04-07")))
                assertNull(repo.save(hotel))
                val booking = repo.stays(saved.id).first().single()
                assertNotNull(repo.save(booking.copy(tripId = other.id)))
                assertEquals(0, repo.remove(booking.copy(tripId = other.id)))
                assertEquals(0, repo.remove(saved, before))
                assertEquals(1, repo.remove(booking))
                val garden = Stop(saved.id, "庭園", day, "10:00", "北門", "帶水")
                assertNull(repo.save(garden))
                repo.save(garden.copy(name = "早餐", time = "08:00"))
                repo.save(garden.copy(name = "散步"))
                repo.save(garden.copy(tripId = other.id, name = "市集"))
                val ordered = repo.stops(saved.id, day).first()
                assertEquals(listOf("早餐", "庭園", "散步"), ordered.map { it.name })
                val moved = ordered[1].copy(day = "2027-04-04")
                assertNotNull(repo.save(moved.copy(tripId = other.id)))
                assertNull(repo.save(moved))
                assertNotNull(repo.save(saved.copy(start = "2027-04-04")))
                assertNotNull(repo.save(saved.copy(end = "2027-04-03")))
                assertEquals(0, repo.remove(ordered[0].copy(tripId = other.id)))
                assertEquals(1, repo.remove(ordered[0]))
                assertEquals(1, repo.remove(ordered[2]))
                assertNull(repo.save(saved.copy(name = "春遊", start = "2027-04-04")))
                assertEquals("市集", repo.stops(other.id, day).first().single().name)
            }
            withDatabase { db ->
                val trips = db.dao().trips().first()
                assertEquals(listOf("乙", "春遊"), trips.map { it.name })
                val id = trips.last().id
                removedId = id
                assertTrue(db.dao().stops(id, "2027-04-03").first().isEmpty())
                assertEquals("庭園", db.dao().stops(id, "2027-04-04").first().single().name)
                val repo = TravelRepository(db.dao())
                assertEquals(0, repo.remove(trips.last(), Counts(0, 0, 0)))
                val point = Endpoint("上車站", "2027-04-04", "07:00", "Asia/Tokyo")
                assertNull(repo.save(Transport(id, "車", false, point, point.copy(time = "08:00"))))
                assertNull(repo.save(Stay(id, "乙飯店", "地址", point.day, trip.end)))
                assertEquals(0, repo.remove(trips.last(), Counts(1, 0, 0)))
                assertEquals(1, repo.remove(trips.last(), Counts(1, 1, 1)))
                assertTrue(repo.stays(id).first().isEmpty())
                assertTrue(repo.rides(id, point.day).first().isEmpty())
            }
            withDatabase { db ->
                val kept = db.dao().trips().first().single()
                assertEquals("乙", kept.name)
                assertEquals("市集", db.dao().stops(kept.id, "2027-04-03").first().single().name)
                assertEquals(0, db.dao().countStops(removedId).first())
            }
        } finally {
            context.deleteDatabase(file)
        }
    }
}
