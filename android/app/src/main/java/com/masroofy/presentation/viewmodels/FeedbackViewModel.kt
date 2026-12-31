package com.masroofy.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masroofy.data.remote.FeedbackRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class FeedbackViewModel @Inject constructor(
    private val feedbackRepository: FeedbackRepository,
) : ViewModel() {

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    val isSignedIn: Boolean
        get() = feedbackRepository.isSignedIn

    val currentUserEmail: String?
        get() = feedbackRepository.currentUserEmail

    fun remainingCooldownSeconds(): Int =
        feedbackRepository.remainingCooldownSeconds()

    fun submitFeedback(
        category: String,
        message: String,
        rating: Int,
        includeEmail: Boolean,
        onResult: (Result<Unit>) -> Unit,
    ) {
        if (_isSending.value) return
        _isSending.value = true
        viewModelScope.launch {
            val result = feedbackRepository.submitFeedback(
                category = category,
                message = message,
                rating = rating,
                includeEmail = includeEmail,
            )
            _isSending.value = false
            onResult(result)
        }
    }
}
