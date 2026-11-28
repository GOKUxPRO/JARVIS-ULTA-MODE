package com.jarvispro.stark.feature.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jarvispro.stark.core.data.ProviderAccountRepository
import com.jarvispro.stark.core.domain.AiException
import com.jarvispro.stark.core.domain.AiFailure
import com.jarvispro.stark.core.domain.ChatMessage
import com.jarvispro.stark.core.domain.ChatRequest
import com.jarvispro.stark.core.domain.ChatRole
import com.jarvispro.stark.core.domain.ProviderAccount
import com.jarvispro.stark.core.domain.isRecoverable
import com.jarvispro.stark.core.network.ProviderFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatBubble(
    val id: Long,
    val role: ChatRole,
    val text: String,
    val repliedBy: String? = null,
    val errorText: String? = null,
)

data class ChatUiState(
    val messages: List<ChatBubble> = emptyList(),
    val input: String = "",
    val sending: Boolean = false,
    val canRetry: Boolean = false,
)

private data class Candidate(
    val account: ProviderAccount,
    val apiKey: String,
    val isBackup: Boolean,
)

class ChatViewModel(
    private val accounts: ProviderAccountRepository,
    private val providers: ProviderFactory,
) : ViewModel() {

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    private var nextId = 0L
    private var job: Job? = null
    private var lastPrompt: String? = null

    fun onInputChanged(value: String) {
        _state.update { it.copy(input = value) }
    }

    fun send() {
        val prompt = _state.value.input.trim()
        if (prompt.isEmpty() || _state.value.sending) return
        _state.update { it.copy(input = "") }
        startReply(prompt, appendUser = true)
    }

    fun retry() {
        val prompt = lastPrompt ?: return
        if (_state.value.sending) return
        _state.update { s -> s.copy(messages = s.messages.dropLastWhile { it.errorText != null }) }
        startReply(prompt, appendUser = false)
    }

    fun stop() {
        job?.cancel()
    }

    private fun startReply(prompt: String, appendUser: Boolean) {
        lastPrompt = prompt
        val displayed = _state.value.messages
        val userId = nextId++
        val assistantId = nextId++
        val updated = if (appendUser) displayed + ChatBubble(userId, ChatRole.USER, prompt) else displayed

        _state.update {
            it.copy(
                messages = updated + ChatBubble(assistantId, ChatRole.ASSISTANT, ""),
                sending = true,
                canRetry = false,
            )
        }

        val transcript = listOf(ChatMessage(ChatRole.SYSTEM, SYSTEM_PROMPT)) +
            updated
                .filter { it.errorText == null && it.text.isNotBlank() }
                .takeLast(MAX_HISTORY)
                .map { ChatMessage(it.role, it.text) }

        job = viewModelScope.launch {
            try {
                val candidates = resolveCandidates()
                if (candidates.isEmpty()) {
                    showError(assistantId, AiFailure.NoUsableModel.userMessage)
                    return@launch
                }

                var lastFailure: AiException? = null
                for (candidate in candidates) {
                    var produced = false
                    try {
                        providers.create(candidate.account)
                            .stream(candidate.apiKey, ChatRequest(candidate.account.modelId, transcript))
                            .collect { delta ->
                                produced = true
                                appendText(assistantId, delta)
                            }
                        val label = if (candidate.isBackup) "${candidate.account.name} (backup)" else candidate.account.name
                        markReplied(assistantId, label)
                        return@launch
                    } catch (e: AiException) {
                        lastFailure = e
                        // Never switch providers after partial output, and never for key or request errors.
                        if (produced || !e.failure.isRecoverable()) break
                    }
                }
                showError(assistantId, lastFailure?.failure?.userMessage ?: AiFailure.BadResponse.userMessage)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Any unexpected error becomes a visible message instead of crashing the app.
                showError(assistantId, "Unexpected error. Try again.")
            } finally {
                _state.update { it.copy(sending = false) }
            }
        }
    }

    /** Primary first, then backup. Accounts without a model ID or saved key are skipped. */
    private suspend fun resolveCandidates(): List<Candidate> {
        val routing = accounts.routing.value
        val ids = listOfNotNull(routing.primaryId, routing.backupId).distinct()
        return ids.mapNotNull { id ->
            val account = accounts.accounts.value.firstOrNull { it.id == id } ?: return@mapNotNull null
            if (account.modelId.isBlank()) return@mapNotNull null
            val key = accounts.readKey(id) ?: return@mapNotNull null
            Candidate(account = account, apiKey = key, isBackup = id == routing.backupId && id != routing.primaryId)
        }
    }

    private fun appendText(id: Long, delta: String) {
        _state.update { s ->
            s.copy(messages = s.messages.map { if (it.id == id) it.copy(text = it.text + delta) else it })
        }
    }

    private fun markReplied(id: Long, label: String) {
        _state.update { s ->
            s.copy(messages = s.messages.map { if (it.id == id) it.copy(repliedBy = label) else it })
        }
    }

    private fun showError(id: Long, message: String) {
        _state.update { s ->
            s.copy(
                messages = s.messages.map { if (it.id == id) it.copy(errorText = message) else it },
                canRetry = true,
            )
        }
    }

    private companion object {
        const val MAX_HISTORY = 20
        const val SYSTEM_PROMPT =
            "You are J.A.R.V.I.S., a calm, intelligent and concise personal assistant. " +
                "Reply in the language the user writes in."
    }
}
