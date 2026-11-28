package com.jarvispro.stark.core.network

import okhttp3.OkHttpClient

/** Groq is an OpenAI-compatible provider with Groq's base URL as the default. */
class GroqProvider(
    baseUrl: String = GROQ_BASE_URL,
    client: OkHttpClient = defaultProviderClient(),
) : OpenAiCompatibleProvider(
    id = "groq",
    displayName = "Groq",
    baseUrl = baseUrl,
    client = client,
)
