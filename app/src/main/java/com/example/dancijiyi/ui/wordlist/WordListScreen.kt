package com.example.dancijiyi.ui.wordlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dancijiyi.data.WordEntity
import com.example.dancijiyi.ui.theme.DancijiyiTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordListScreen(
    state: WordListUiState,
    onKeywordChange: (String) -> Unit,
    onFilterChange: (WordListFilter) -> Unit,
    onStartStudy: () -> Unit,
    onReviewLearned: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSearch: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("单词记忆", fontWeight = FontWeight.SemiBold)
                },
                actions = {
                    TextButton(onClick = onOpenSearch) { Text("查词") }
                    TextButton(onClick = onOpenStats) { Text("统计") }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = "共 ${state.allWords.size} 词 · 已学 ${state.learnedCount} · 待复习 ${state.reviewingCount} · 已掌握 ${state.masteredCount}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            // 今日学习进度（自选加分项）：已学(去重) / 每日目标
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { state.todayProgress },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (state.goalReached) {
                        "今日 ${state.todayLearned}/${state.dailyGoal} 已达标"
                    } else {
                        "今日 ${state.todayLearned}/${state.dailyGoal}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 10.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = state.filter == WordListFilter.ALL,
                    onClick = { onFilterChange(WordListFilter.ALL) },
                    label = { Text("全部") }
                )
                FilterChip(
                    selected = state.filter == WordListFilter.LEARNED,
                    onClick = { onFilterChange(WordListFilter.LEARNED) },
                    label = { Text("已学 ${state.learnedCount}") }
                )
                FilterChip(
                    selected = state.filter == WordListFilter.REVIEW,
                    onClick = { onFilterChange(WordListFilter.REVIEW) },
                    label = { Text("待复习 ${state.reviewingCount}") }
                )
                FilterChip(
                    selected = state.filter == WordListFilter.MASTERED,
                    onClick = { onFilterChange(WordListFilter.MASTERED) },
                    label = { Text("已掌握 ${state.masteredCount}") }
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onStartStudy,
                    enabled = state.learnedCount < state.allWords.size,
                    modifier = Modifier.weight(1f)
                ) { Text("学习新词") }
                Button(
                    onClick = onReviewLearned,
                    enabled = state.learnedCount > 0,
                    modifier = Modifier.weight(1f)
                ) { Text("复习已学 ${state.learnedCount}") }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.keyword,
                onValueChange = onKeywordChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("搜索单词或释义") }
            )
            Spacer(Modifier.height(12.dp))

            when {
                state.loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { Text("词库载入中…") }

                state.visibleWords.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        when (state.filter) {
                            WordListFilter.LEARNED -> "还没有学过的单词"
                            WordListFilter.REVIEW -> "暂无待复习单词"
                            WordListFilter.MASTERED -> "还没有已掌握的单词"
                            WordListFilter.ALL -> "没有匹配的单词"
                        }
                    )
                }

                else -> LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.visibleWords, key = { it.id }) { word ->
                        WordRow(word)
                    }
                }
            }
        }
    }
}

@Composable
private fun WordRow(word: WordEntity) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = word.word,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (word.phonetic.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = word.phonetic,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = word.meaning,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (word.lastStudyAt > 0 || word.mastered) {
                Box(
                    modifier = Modifier
                        .background(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (word.mastered) "已掌握" else "已学 · Lv.${word.box}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WordListPreview() {
    DancijiyiTheme {
        WordListScreen(
            state = WordListUiState(
                loading = false,
                allWords = listOf(
                    WordEntity(
                        id = 1,
                        word = "abandon",
                        phonetic = "/əˈbændən/",
                        meaning = "v. 放弃；抛弃",
                        example = "He abandoned his plan.",
                        exampleTrans = "他放弃了计划。"
                    )
                ),
                masteredCount = 0,
                reviewingCount = 0
            ),
            onKeywordChange = {},
            onFilterChange = {},
            onStartStudy = {},
            onReviewLearned = {},
            onOpenStats = {},
            onOpenSearch = {}
        )
    }
}
