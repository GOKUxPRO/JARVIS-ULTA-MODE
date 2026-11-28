package com.jarvispro.stark.core.domain

/**
 * Assistant operating states.
 * In Milestone 1 only [STANDBY] is reachable. The other states are wired by later milestones
 * and must never be shown unless the underlying activity is actually happening.
 */
enum class AiState {
    STANDBY,
    LISTENING,
    THINKING,
    SPEAKING,
    ALERT,
}
