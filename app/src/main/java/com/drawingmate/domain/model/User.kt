package com.drawingmate.domain.model

data class User(
    val uid: String = "",
    val displayName: String? = null,
    val coupleId: String? = null,
    val inviteCode: String? = null,
    val fcmToken: String? = null,
    val isAnonymous: Boolean = true
)

data class Couple(
    val id: String = "",
    val user1Id: String = "",
    val user2Id: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastPingSentBy: String? = null,
    val lastPingType: String? = null, // e.g. "💖", "🥺", "😡", "📞"
    val lastPingTime: Long? = null
)
