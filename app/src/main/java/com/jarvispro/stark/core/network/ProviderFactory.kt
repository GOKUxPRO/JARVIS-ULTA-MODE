package com.jarvispro.stark.core.network

import com.jarvispro.stark.core.domain.AiProvider
import com.jarvispro.stark.core.domain.ProviderAccount
import com.jarvispro.stark.core.domain.ProviderType
import okhttp3.OkHttpClient

/** Builds the adapter for an account. Every account uses its own saved base URL. */
class ProviderFactory(
    private val client: OkHttpClient = defaultProviderClient(),
) {
    fun create(account: ProviderAccount): AiProvider = when (account.type) {
        ProviderType.GROQ -> GroqProvider(baseUrl = account.baseUrl, client = client)
        else -> OpenAiCompatibleProvider(
            id = account.type.name.lowercase(),
            displayName = account.type.displayName,
            baseUrl = account.baseUrl,
            client = client,
        )
    }
}
