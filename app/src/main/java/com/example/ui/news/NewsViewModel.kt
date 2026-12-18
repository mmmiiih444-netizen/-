package com.example.ui.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.remote.FootballRepository
import com.example.domain.NewsArticleItem
import com.example.domain.NewsCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface NewsContentState {
    data object Loading : NewsContentState
    data class Success(
        val articles: List<NewsArticleItem>,
        val transferCount: Int
    ) : NewsContentState
    data class Error(val message: String) : NewsContentState
}

data class NewsUiState(
    val selectedCategory: NewsCategory = NewsCategory.ALL,
    val isRefreshing: Boolean = false,
    val contentState: NewsContentState = NewsContentState.Loading
)

class NewsViewModel(
    private val footballRepository: FootballRepository
) : ViewModel() {

    private val selectedCategory = MutableStateFlow(NewsCategory.ALL)
    private val allArticles = MutableStateFlow<List<NewsArticleItem>>(emptyList())
    private val isLoading = MutableStateFlow(true)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<NewsUiState> = combine(
        selectedCategory,
        allArticles,
        isLoading,
        errorMessage
    ) { category, articles, loading, error ->
        val content = when {
            loading && articles.isEmpty() -> NewsContentState.Loading
            error != null && articles.isEmpty() -> NewsContentState.Error(error)
            else -> {
                val filtered = when (category) {
                    NewsCategory.ALL -> articles
                    NewsCategory.TRANSFERS -> articles.filter { it.isTransferNews }
                    NewsCategory.LEAGUES -> articles.filter { !it.isTransferNews }
                }
                NewsContentState.Success(
                    articles = filtered,
                    transferCount = articles.count { it.isTransferNews }
                )
            }
        }
        NewsUiState(
            selectedCategory = category,
            isRefreshing = loading && articles.isNotEmpty(),
            contentState = content
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = NewsUiState()
    )

    init {
        loadNews()
    }

    fun selectCategory(category: NewsCategory) {
        selectedCategory.value = category
    }

    fun refresh() {
        loadNews()
    }

    private fun loadNews() {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            footballRepository.fetchNewsAndTransfers().fold(
                onSuccess = { list ->
                    allArticles.value = list
                    isLoading.value = false
                },
                onFailure = { throwable ->
                    isLoading.value = false
                    errorMessage.value = throwable.message ?: "تعذر تحميل الأخبار، تحقق من الاتصال بالإنترنت."
                }
            )
        }
    }

    class Factory(
        private val footballRepository: FootballRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NewsViewModel(footballRepository) as T
        }
    }
}
