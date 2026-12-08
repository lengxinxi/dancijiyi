# 单词记忆（Android 课程项目）

一个基于 Kotlin + Jetpack Compose 的单词记忆 App，包含一个**主 App**和一个**桌面小组件伴生模块**。两个模块都是独立 APK，可独立安装、独立演示；小组件通过 ContentProvider 跨应用读取主 App 的学习数据。

## 模块结构

| 模块 | applicationId | 说明 |
| --- | --- | --- |
| `:app` | `com.example.dancijiyi` | 主 App：词库、卡片学习、三档判分、统计、联网查词 |
| `:widget` | `com.example.dancijiyi.widget` | 桌面小组件伴生模块：读取主 App 数据并展示，可一键跳转主 App |

### 跨应用数据流

```
主 App (StatsProvider, authority=com.example.dancijiyi.stats)
   ├─ content://.../today  → 今日已学 / 每日目标 / 已掌握 / 总词数
   └─ content://.../next   → 一个待学单词（单词 / 音标 / 释义）
                 ↓ ContentResolver 查询（跨进程）
桌面小组件 (WordWidgetProvider)
   ├─ 今日进度条 + 每日一词
   ├─ 点击"开始学习" → 跳转主 App
   └─ 点击其他区域 → 即时刷新；系统每 30 分钟自动刷新
```

主 App 未安装时，小组件显示「未安装主应用」提示，不会崩溃——因此伴生模块可**独立安装演示**。

## 主要功能

- **内置词库**：首次启动导入 280 个 CET/高考高频词（音标 / 释义 / 例句 / 例句翻译）
- **卡片学习**：Y 轴翻面动画，看词 → 翻面看释义 → 三档判分
- **记忆盒算法**：认识升级 / 模糊不变 / 不认识回退，满级自动标记掌握
- **学习统计**：今日学习词数、判分次数、正确率、最近 7 天自绘柱状图
- **每日目标**：可设置 5~200 的目标，列表页与桌面小组件同步显示进度
- **联网查词**：Free Dictionary API 查词 + 真人发音（TTS）
- **桌面小组件**：跨应用读取主 App 数据，独立可运行演示

## 编译与运行

环境：Android Studio / Gradle 9.6 + AGP 9 + JDK 25（本机用 Android Studio 自带 JBR 25）。

```bash
# 编译两个模块
./gradlew :app:assembleDebug :widget:assembleDebug

# 输出
app/build/outputs/apk/debug/app-debug.apk
widget/build/outputs/apk/debug/app-debug.apk
```

## 演示步骤

1. 只安装 `widget` APK → 桌面长按添加「单词记忆 · 今日进度」小组件 → 显示「未安装主应用」（证明伴生模块独立可演示）。
2. 再安装 `app` APK → 打开主 App 学习几个单词。
3. 回到桌面，点击小组件任意区域刷新 → 今日进度、每日一词实时更新。
4. 点击小组件「开始学习」按钮 → 跳转到主 App。

## 技术要点

- Room + KSP 持久化，Repository + ViewModel + Compose 的 MVVM 分层
- ContentProvider + `android:exported="true"` 实现跨应用只读数据共享
- Android 11+ 包可见性 `<queries>` 声明，保证小组件能找到并启动主 App
- RemoteViews 实现小组件 UI，PendingIntent 处理点击（旗帜 `FLAG_IMMUTABLE`）
- 纯 Compose 自绘柱状图，无第三方图表库
