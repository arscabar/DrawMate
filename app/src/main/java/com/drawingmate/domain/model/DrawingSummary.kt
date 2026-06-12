package com.drawingmate.domain.model

data class DrawingSummary(
    val date: String,
    val hasMyMission: Boolean,
    val hasPartnerMission: Boolean,
    val quizCount: Int
)
