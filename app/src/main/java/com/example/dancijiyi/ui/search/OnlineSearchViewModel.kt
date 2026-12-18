package com.example.dancijiyi.ui.search

import android.app.Application
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.dancijiyi.data.OnlineDictionary
import com.example.dancijiyi.data.OnlineWord
import com.example.dancijiyi.data.WordEntity
import com.example.dancijiyi.data.WordNotFoundException
import com.example.dancijiyi.data.WordRepository
import kotlinx.coroutines.launch

data class SearchSuggestion(
    val word: String,
    val meaning: String = ""
)

data class OnlineSearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val result: OnlineWord? = null,
    val error: String? = null,
    val suggestions: List<SearchSuggestion> = emptyList(),
    /** 是否正在播放发音 */
    val playing: Boolean = false
)

class OnlineSearchViewModel(application: Application) : AndroidViewModel(application) {

    var state by mutableStateOf(OnlineSearchUiState())
        private set

    private var player: MediaPlayer? = null
    private val repository = WordRepository.get(application)
    private var localWords: List<WordEntity> = emptyList()

    init {
        viewModelScope.launch {
            repository.seedIfNeeded()
            localWords = repository.allWords()
            if (state.query.isNotBlank()) {
                state = state.copy(suggestions = localSuggestions(state.query))
            }
        }
    }

    fun onQueryChange(value: String) {
        state = state.copy(
            query = value,
            error = null,
            result = null,
            suggestions = localSuggestions(value)
        )
    }

    /** 点击联想词后直接查询该候选词。 */
    fun onSuggestionClick(suggestion: SearchSuggestion) {
        state = state.copy(query = suggestion.word, suggestions = emptyList(), result = null, error = null)
        search(suggestion.word)
    }

    /** 联网查询；精确匹配失败时展示拼写联想候选。 */
    fun search() {
        search(state.query)
    }

    private fun search(input: String) {
        val word = input.trim()
        if (word.isBlank()) {
            state = state.copy(error = "请输入要查询的单词")
            return
        }
        stopAudio()
        viewModelScope.launch {
            state = state.copy(loading = true, error = null, result = null, suggestions = emptyList())
            try {
                val online = OnlineDictionary.lookup(word)
                val localMeaning = localWords.firstOrNull {
                    it.word.equals(word, ignoreCase = true)
                }?.meaning
                val withChinese = if (localMeaning.isNullOrBlank()) {
                    online
                } else {
                    online.copy(definitions = online.definitions.mapIndexed { index, def ->
                        if (index == 0 && def.chineseDefinition.isNullOrBlank()) {
                            def.copy(chineseDefinition = localMeaning)
                        } else def
                    })
                }
                state = state.copy(loading = false, result = withChinese)
            } catch (e: WordNotFoundException) {
                val remote = OnlineDictionary.suggest(word)
                val merged = (remote.map { SearchSuggestion(it) } + localSuggestions(word))
                    .distinctBy { it.word.lowercase() }
                    .take(8)
                state = state.copy(
                    loading = false,
                    suggestions = merged,
                    error = if (merged.isEmpty()) "查不到这个词，检查拼写试试" else "没有精确匹配，试试下面的联想词"
                )
            } catch (e: Exception) {
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "未知错误"
                state = state.copy(loading = false, error = "联网失败：$msg")
            }
        }
    }

    /** 内置词库联想：前缀 > 包含 > 编辑距离，优先展示短而接近的词。 */
    private fun localSuggestions(input: String): List<SearchSuggestion> {
        val query = input.trim().lowercase()
        if (query.length < 2) return emptyList()
        return localWords.asSequence()
            .map { word -> word to scoreWord(word.word, query) }
            .filter { it.second != Int.MAX_VALUE }
            .sortedWith(
                compareBy<Pair<WordEntity, Int>> { it.second }
                    .thenBy { it.first.word.length }
                    .thenBy { it.first.word.lowercase() }
            )
            .take(8)
            .map { (word, _) -> SearchSuggestion(word.word, word.meaning) }
            .toList()
    }

    private fun scoreWord(candidate: String, query: String): Int {
        val word = candidate.lowercase()
        return when {
            word == query -> 0
            word.startsWith(query) -> 1
            word.contains(query) -> 2
            query.length >= 3 && editDistance(word, query) <= 2 -> 3 + editDistance(word, query)
            else -> Int.MAX_VALUE
        }
    }

    private fun editDistance(a: String, b: String): Int {
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            for (j in prev.indices) prev[j] = curr[j]
        }
        return prev[b.length]
    }

    /** 播放在线发音（mp3 URL），播放结束/出错自动复位 */
    fun playAudio(url: String) {
        stopAudio()
        try {
            player = MediaPlayer().apply {
                setDataSource(url)
                setOnPreparedListener {
                    state = state.copy(playing = true)
                    it.start()
                }
                setOnCompletionListener {
                    state = state.copy(playing = false)
                    releasePlayer()
                }
                setOnErrorListener { mp, _, _ ->
                    state = state.copy(playing = false, error = "发音加载失败，请检查网络")
                    mp.release()
                    player = null
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            state = state.copy(playing = false, error = "无法播放发音")
        }
    }

    fun stopAudio() {
        state = state.copy(playing = false)
        releasePlayer()
    }

    private fun releasePlayer() {
        player?.release()
        player = null
    }

    override fun onCleared() {
        releasePlayer()
        super.onCleared()
    }
}
