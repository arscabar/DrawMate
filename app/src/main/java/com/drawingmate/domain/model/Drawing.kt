package com.drawingmate.domain.model

data class Drawing(
    val id: String = "",
    val userId: String = "",
    val coupleId: String = "",
    val missionDate: String = "", // Format: "yyyyMMdd"
    val isQuiz: Boolean = false,
    val prompt: String = "",
    val isGuessed: Boolean = false,
    val strokes: List<Stroke> = emptyList(),
    val failedGuesses: List<String> = emptyList(),
    val syncedUsers: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)
