package com.playqwink.free.feature.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.playqwink.free.data.model.AppConfigState
import com.playqwink.free.data.model.QuizCategory
import com.playqwink.free.data.model.QuizQuestion
import com.playqwink.free.data.repository.QuizRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class QuizViewModel @Inject constructor(
    private val quizRepo: QuizRepository
) : ViewModel() {

    val categories: StateFlow<List<QuizCategory>> = quizRepo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val claimedIds: StateFlow<Set<String>> = quizRepo.observeClaimedQuestions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    private val _burstTrigger = kotlinx.coroutines.flow.MutableStateFlow(0)
    val burstTrigger: StateFlow<Int> = _burstTrigger

    fun observeQuestions(categoryId: String): Flow<List<QuizQuestion>> =
        quizRepo.observeQuestions(categoryId)

    fun claimReward(questionId: String, category: QuizCategory, config: AppConfigState) {
        viewModelScope.launch {
            val coins = if (category.coinsPerRightAnswer > 0L) category.coinsPerRightAnswer else config.economics.quizCoinsPerRightAnswer
            quizRepo.claimQuestionReward(questionId, coins, category.name)
                .onSuccess {
                    _burstTrigger.value += 1
                    _events.emit("+$coins coins credited!")
                }
                .onFailure {
                    _events.emit(it.message ?: "Claim failed")
                }
        }
    }
}
