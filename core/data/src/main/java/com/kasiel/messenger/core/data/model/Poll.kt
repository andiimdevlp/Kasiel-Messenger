package com.kasiel.messenger.core.data.model

data class PollOption(
    val id: String,
    val text: String,
    val votes: Int,
)

data class Poll(
    val question: String,
    val options: List<PollOption>,
) {
    val totalVotes: Int get() = options.sumOf { it.votes }
}
