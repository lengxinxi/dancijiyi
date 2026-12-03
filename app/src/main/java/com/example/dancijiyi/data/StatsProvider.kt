package com.example.dancijiyi.data

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import kotlinx.coroutines.runBlocking

/**
 * 统计数据 ContentProvider：把主 App 的学习统计暴露给桌面小组件伴生模块跨应用读取。
 *
 * URI 形如 content://com.example.dancijiyi.stats/today，
 * 返回一行五列：today_learned / daily_goal / mastered_count / total_words / updated_at。
 */
class StatsProvider : ContentProvider() {

    private lateinit var repo: WordRepository

    override fun onCreate(): Boolean {
        repo = WordRepository.get(context!!)
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        when (MATCHER.match(uri)) {
            CODE_TODAY -> {
                // 小组件查询频率低（添加时 + 点击刷新），runBlocking 可接受
                val stats = runBlocking {
                    val today = WordRepository.todayString()
                    TodayStats(
                        todayLearned = repo.todayLearned(today),
                        dailyGoal = repo.dailyGoal(),
                        masteredCount = repo.masteredWords(),
                        totalWords = repo.totalWords()
                    )
                }
                val cursor = MatrixCursor(projection ?: DEFAULT_PROJECTION)
                cursor.addRow(
                    if (projection == null) {
                        arrayOf(
                            stats.todayLearned,
                            stats.dailyGoal,
                            stats.masteredCount,
                            stats.totalWords,
                            System.currentTimeMillis()
                        )
                    } else {
                        projection.map { col ->
                            when (col) {
                                COL_TODAY_LEARNED -> stats.todayLearned
                                COL_DAILY_GOAL -> stats.dailyGoal
                                COL_MASTERED -> stats.masteredCount
                                COL_TOTAL -> stats.totalWords
                                COL_UPDATED_AT -> System.currentTimeMillis()
                                else -> throw IllegalArgumentException("未知列: $col")
                            }
                        }.toTypedArray()
                    }
                )
                cursor.setNotificationUri(context!!.contentResolver, uri)
                return cursor
            }
            CODE_NEXT -> {
                val word = runBlocking { repo.nextStudyWords(1).firstOrNull() }
                val cursor = MatrixCursor(
                    arrayOf(COL_WORD, COL_PHONETIC, COL_MEANING)
                )
                cursor.addRow(
                    arrayOf(
                        word?.word.orEmpty(),
                        word?.phonetic.orEmpty(),
                        word?.meaning.orEmpty()
                    )
                )
                return cursor
            }
            else -> throw IllegalArgumentException("不支持的 URI: $uri")
        }
    }

    override fun getType(uri: Uri): String =
        when (MATCHER.match(uri)) {
            CODE_TODAY -> "vnd.android.cursor.item/vnd.com.example.dancijiyi.today"
            CODE_NEXT -> "vnd.android.cursor.item/vnd.com.example.dancijiyi.next"
            else -> throw IllegalArgumentException("不支持的 URI: $uri")
        }

    // 只读，写操作一律拒绝
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    private data class TodayStats(
        val todayLearned: Int,
        val dailyGoal: Int,
        val masteredCount: Int,
        val totalWords: Int
    )

    companion object {
        const val AUTHORITY = "com.example.dancijiyi.stats"
        val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/today")

        const val COL_TODAY_LEARNED = "today_learned"
        const val COL_DAILY_GOAL = "daily_goal"
        const val COL_MASTERED = "mastered_count"
        const val COL_TOTAL = "total_words"
        const val COL_UPDATED_AT = "updated_at"
        const val COL_WORD = "word"
        const val COL_PHONETIC = "phonetic"
        const val COL_MEANING = "meaning"

        val NEXT_URI: Uri = Uri.parse("content://$AUTHORITY/next")

        private val DEFAULT_PROJECTION = arrayOf(
            COL_TODAY_LEARNED, COL_DAILY_GOAL, COL_MASTERED, COL_TOTAL, COL_UPDATED_AT
        )

        private const val CODE_TODAY = 1
        private const val CODE_NEXT = 2
        private val MATCHER = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, "today", CODE_TODAY)
            addURI(AUTHORITY, "next", CODE_NEXT)
        }
    }
}
