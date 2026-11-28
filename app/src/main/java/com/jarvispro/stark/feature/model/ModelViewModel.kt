package com.jarvispro.stark.feature.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jarvispro.stark.core.data.ProviderAccountRepository
import com.jarvispro.stark.core.domain.ModelRole
import com.jarvispro.stark.core.domain.ProviderAccount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AccountRow(
    val account: ProviderAccount,
    val hasKey: Boolean,
    val isPrimary: Boolean,
    val isBackup: Boolean,
)

data class ModelUiState(val rows: List<AccountRow> = emptyList())

class ModelViewModel(
    private val accounts: ProviderAccountRepository,
) : ViewModel() {

    private val keyPresence = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    val state: StateFlow<ModelUiState> = combine(accounts.accounts, accounts.routing, keyPresence) { list, routing, keys ->
        ModelUiState(
            rows = list.map { account ->
                AccountRow(
                    account = account,
                    hasKey = keys[account.id] == true,
                    isPrimary = routing.primaryId == account.id,
                    isBackup = routing.backupId == account.id,
                )
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ModelUiState())

    init {
        refreshKeyPresence()
    }

    /** Reads only whether a key exists, never the key itself. */
    fun refreshKeyPresence() {
        viewModelScope.launch {
            keyPresence.value = accounts.accounts.value.associate { it.id to accounts.hasKey(it.id) }
        }
    }

    fun setPrimary(accountId: String) = accounts.setRole(ModelRole.PRIMARY, accountId)

    fun setBackup(accountId: String) = accounts.setRole(ModelRole.BACKUP, accountId)

    fun delete(accountId: String) {
        viewModelScope.launch {
            accounts.delete(accountId)
            refreshKeyPresence()
        }
    }
}
