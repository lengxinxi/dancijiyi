package com.example.dancijiyi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dancijiyi.ui.search.OnlineSearchScreen
import com.example.dancijiyi.ui.search.OnlineSearchViewModel
import com.example.dancijiyi.ui.stats.StatsScreen
import com.example.dancijiyi.ui.stats.StatsViewModel
import com.example.dancijiyi.ui.study.StudyScreen
import com.example.dancijiyi.ui.study.StudyViewModel
import com.example.dancijiyi.ui.theme.DancijiyiTheme
import com.example.dancijiyi.ui.wordlist.WordListScreen
import com.example.dancijiyi.ui.wordlist.WordListViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DancijiyiTheme {
                AppRoot()
            }
        }
    }
}

private enum class Screen { List, Study, Stats, Search }

@Composable
private fun AppRoot() {
    var screen by rememberSaveable { mutableStateOf(Screen.List) }
    val listViewModel: WordListViewModel = viewModel()
    val studyViewModel: StudyViewModel = viewModel()
    val statsViewModel: StatsViewModel = viewModel()
    val searchViewModel: OnlineSearchViewModel = viewModel()

    when (screen) {
        Screen.List -> WordListScreen(
            state = listViewModel.state,
            onKeywordChange = listViewModel::onKeywordChange,
            onFilterChange = listViewModel::onFilterChange,
            onStartStudy = {
                studyViewModel.newSession()
                screen = Screen.Study
            },
            onReviewLearned = {
                studyViewModel.startReview()
                screen = Screen.Study
            },
            onOpenStats = {
                statsViewModel.load()
                screen = Screen.Stats
            },
            onOpenSearch = { screen = Screen.Search }
        )

        Screen.Search -> {
            BackHandler {
                searchViewModel.stopAudio()
                screen = Screen.List
            }
            OnlineSearchScreen(
                state = searchViewModel.state,
                onQueryChange = searchViewModel::onQueryChange,
                onSearch = searchViewModel::search,
                onSuggestionClick = searchViewModel::onSuggestionClick,
                onPlayAudio = searchViewModel::playAudio,
                onStopAudio = searchViewModel::stopAudio,
                onExit = {
                    searchViewModel.stopAudio()
                    screen = Screen.List
                }
            )
        }

        Screen.Stats -> {
            BackHandler { screen = Screen.List }
            StatsScreen(
                state = statsViewModel.state,
                onRefresh = statsViewModel::load,
                onGoalChange = statsViewModel::changeGoal,
                onExit = { screen = Screen.List }
            )
        }

        Screen.Study -> {
            BackHandler { screen = Screen.List }
            StudyScreen(
                state = studyViewModel.state,
                onFlip = studyViewModel::flip,
                onGrade = studyViewModel::grade,
                onPrevious = studyViewModel::previous,
                onRestart = studyViewModel::newSession,
                onExit = {
                    // 回到列表时刷新一次，保证掌握状态/计数是最新的
                    listViewModel.load()
                    screen = Screen.List
                }
            )
        }
    }
}
