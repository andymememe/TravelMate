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
        fill("旅行名稱", "東京春遊")
        fill("結束日期 YYYY-MM-DD", "2027-03-31")
        tap("儲存")
        shown("請輸入有效日期，結束日不得早於開始日")
        fill("結束日期 YYYY-MM-DD", "2027-04-06")
        tap("儲存")
        shown("尚無安排")
        shown("東京春遊")
        tap("旅行清單")
        ui.activityRule.scenario.recreate()
        shown("東京春遊")
        shown("乙旅行")
        text("甲旅行").assertDoesNotExist()
    }

    @Test fun reopenDatabase() = runBlocking {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "synthetic.db"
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
            }
            withDatabase { db ->
                assertEquals(listOf("春遊", "乙"), db.dao().trips().first().map { it.name })
            }
        } finally {
            context.deleteDatabase(file)
        }
    }
}
