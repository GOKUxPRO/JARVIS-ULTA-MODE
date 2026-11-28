package com.jarvispro.stark.core.domain

enum class ProviderType(
    val displayName: String,
    val description: String,
    val defaultBaseUrl: String,
) {
    GROQ(
        displayName = "Groq",
        description = "Fast hosted open-source models",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
    ),
    GEMINI(
        displayName = "Google Gemini",
        description = "Google's multimodal models",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
    ),
    OPENAI(
        displayName = "OpenAI",
        description = "GPT and reasoning models",
        defaultBaseUrl = "https://api.openai.com/v1",
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        description = "One key for many hosted models",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
    ),
    DEEPSEEK(
        displayName = "DeepSeek",
        description = "Cost-efficient reasoning and chat models",
        defaultBaseUrl = "https://api.deepseek.com",
    ),
    CUSTOM(
        displayName = "Custom API",
        description = "Any OpenAI-compatible endpoint",
        defaultBaseUrl = "",
    ),
}

/**
 * A configured provider account. It holds no secret: the API key is stored
 * encrypted in SecureKeyStore under a slot derived from [id].
 */
data class ProviderAccount(
    val id: String,
    val type: ProviderType,
    val name: String,
    val baseUrl: String,
    val modelId: String,
)

enum class ModelRole {
    PRIMARY,
    BACKUP,
}
