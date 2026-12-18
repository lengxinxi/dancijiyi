package com.example.dancijiyi.widget

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

/** 小组件应用的独立入口：说明、打开主 App、刷新桌面小组件。 */
class WidgetMainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_widget_main)

        findViewById<Button>(R.id.btn_launch_main).setOnClickListener {
            val intent = packageManager.getLaunchIntentForPackage(WordWidgetProvider.MAIN_APP_PACKAGE)
            if (intent == null) {
                Toast.makeText(this, R.string.no_main_app, Toast.LENGTH_SHORT).show()
            } else {
                startActivity(intent)
            }
        }

        findViewById<Button>(R.id.btn_refresh).setOnClickListener {
            sendBroadcast(Intent(this, WordWidgetProvider::class.java).apply {
                action = WordWidgetProvider.ACTION_REFRESH
            })
            Toast.makeText(this, R.string.refreshed, Toast.LENGTH_SHORT).show()
        }

        val mainInstalled = packageManager.getLaunchIntentForPackage(
            WordWidgetProvider.MAIN_APP_PACKAGE
        ) != null
        findViewById<TextView>(R.id.tv_status).setText(
            if (mainInstalled) R.string.main_app_connected else R.string.no_main_app
        )
    }
}
