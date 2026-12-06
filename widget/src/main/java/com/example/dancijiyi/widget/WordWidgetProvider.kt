package com.example.dancijiyi.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews

/**
 * 桌面小组件伴生模块：独立 APK，跨应用读取主 App 的 StatsProvider 数据并展示。
 *
 * 主 App 未安装时显示提示，安装后点击"开始学习"可跳转到主 App。
 * 数据刷新由系统按 updatePeriodMillis（30 分钟）触发，点击 widget 也会即时刷新。
 */
class WordWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onEnabled(context: Context) {
        // 首个 widget 添加到桌面时立即刷新一次
        refreshAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // 点击 widget 任意区域（除按钮外）触发的自定义刷新
        if (intent.action == ACTION_REFRESH) refreshAll(context)
    }

    private fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, WordWidgetProvider::class.java)
        )
        for (id in ids) updateWidget(context, manager, id)
    }

    private fun updateWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.word_widget)

        // 通过 ContentProvider 跨应用读取主 App 数据
        val stats = queryStats(context)
        val nextWord = queryNextWord(context)

        if (stats == null) {
            views.setTextViewText(R.id.tv_progress, context.getString(R.string.no_main_app))
            views.setTextViewText(R.id.tv_word, "—")
            views.setTextViewText(R.id.tv_meaning, "请先安装「单词记忆」主应用")
            views.setProgressBar(R.id.pb_goal, 1, 0, false)
        } else {
            val learned = stats.first
            val goal = stats.second.coerceAtLeast(1)
            val mastered = stats.third
            val total = stats.fourth
            views.setTextViewText(
                R.id.tv_progress,
                "今日 $learned / $goal  ·  已掌握 $mastered / $total"
            )
            views.setProgressBar(R.id.pb_goal, goal, learned.coerceAtMost(goal), false)
            views.setTextViewText(R.id.tv_word, nextWord?.first ?: "今日已全部掌握 🎉")
            views.setTextViewText(
                R.id.tv_meaning,
                listOfNotNull(nextWord?.second, nextWord?.third).joinToString("  ")
            )
        }

        // 点击"开始学习"按钮 -> 打开主 App；未安装则空白 Intent
        val launchIntent = context.packageManager
            .getLaunchIntentForPackage(MAIN_APP_PACKAGE)
            ?.apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, launchIntent ?: Intent(),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.btn_open, pendingIntent)

        // 点击 widget 其他区域 -> 即时刷新
        val refreshIntent = Intent(context, WordWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
        }
        val refreshPending = PendingIntent.getBroadcast(
            context, 1, refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, refreshPending)

        manager.updateAppWidget(appWidgetId, views)
    }

    /** 读取今日已学 / 目标 / 已掌握 / 总词数，返回 null 表示主 App 未安装或不可用 */
    private fun queryStats(context: Context): Quad<Int, Int, Int, Int>? = try {
        val cursor = context.contentResolver.query(
            Uri.parse("content://com.example.dancijiyi.stats/today"),
            null, null, null, null
        )
        cursor?.use {
            if (it.moveToFirst()) {
                Quad(
                    it.getInt(it.getColumnIndexOrThrow("today_learned")),
                    it.getInt(it.getColumnIndexOrThrow("daily_goal")),
                    it.getInt(it.getColumnIndexOrThrow("mastered_count")),
                    it.getInt(it.getColumnIndexOrThrow("total_words"))
                )
            } else null
        }
    } catch (e: Exception) {
        null
    }

    /** 读取一个待学单词（单词 / 音标 / 释义） */
    private fun queryNextWord(context: Context): Triple<String, String, String>? = try {
        val cursor = context.contentResolver.query(
            Uri.parse("content://com.example.dancijiyi.stats/next"),
            null, null, null, null
        )
        cursor?.use {
            if (it.moveToFirst() && !it.getString(it.getColumnIndexOrThrow("word")).isNullOrBlank()) {
                Triple(
                    it.getString(it.getColumnIndexOrThrow("word")),
                    it.getString(it.getColumnIndexOrThrow("phonetic")),
                    it.getString(it.getColumnIndexOrThrow("meaning"))
                )
            } else null
        }
    } catch (e: Exception) {
        null
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    companion object {
        const val MAIN_APP_PACKAGE = "com.example.dancijiyi"
        const val ACTION_REFRESH = "com.example.dancijiyi.widget.REFRESH"
    }
}
