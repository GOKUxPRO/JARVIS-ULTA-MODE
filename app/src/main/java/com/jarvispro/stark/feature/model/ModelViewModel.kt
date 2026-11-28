package com.jarvispro.stark.feature.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jarvispro.stark.core.data.ProviderAccountRepository
import com.jarvispro.stark.core.data.RoutingState
import com.jarvispro.stark.core.domain.ModelRole
import com.jarvispro.stark.core.domain.ProviderAccount
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ModelUiState(
    val accounts: List<ProviderAccount> = emptyList(),
    val routing: RoutingState = RoutingState(),
)

class ModelViewModel(
    private val repository: ProviderAccountRepository,
) : ViewModel() {

    val uiState: StateFlow<ModelUiState> = combine(
        repository.accounts,
        repository.routing,
    ) { accounts, routing ->
        ModelUiState(accounts = accounts, routing = routing)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ModelUiState(),
    )

    fun setRole(role: ModelRole, accountId: String) {
        repository.setRole(role, accountId)
    }

    fun delete(accountId: String) {
        viewModelScope.launch { repository.delete(accountId) }
    }
}