package com.drawingmate.data.model

import com.drawingmate.domain.model.User
import com.drawingmate.domain.model.Couple

data class UserDto(
    val uid: String = "",
    val displayName: String? = null,
    val coupleId: String? = null,
    val inviteCode: String? = null,
    val fcmToken: String? = null,
    val isAnonymous: Boolean = true
) {
    fun toDomain(): User = User(
        uid = uid,
        displayName = displayName,
        coupleId = coupleId,
        inviteCode = inviteCode,
        fcmToken = fcmToken,
        isAnonymous = isAnonymous
    )

    companion object {
        fun fromDomain(user: User): UserDto = UserDto(
            uid = user.uid,
            displayName = user.displayName,
            coupleId = user.coupleId,
            inviteCode = user.inviteCode,
            fcmToken = user.fcmToken,
            isAnonymous = user.isAnonymous
        )
    }
}

data class CoupleDto(
    val id: String = "",
    val user1Id: String = "",
    val user2Id: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastPingSentBy: String? = null,
    val lastPingType: String? = null,
    val lastPingTime: Long? = null
) {
    fun toDomain(): Couple = Couple(
        id = id,
        user1Id = user1Id,
        user2Id = user2Id,
        createdAt = createdAt,
        lastPingSentBy = lastPingSentBy,
        lastPingType = lastPingType,
        lastPingTime = lastPingTime
    )

    companion object {
        fun fromDomain(couple: Couple): CoupleDto = CoupleDto(
            id = couple.id,
            user1Id = couple.user1Id,
            user2Id = couple.user2Id,
            createdAt = couple.createdAt,
            lastPingSentBy = couple.lastPingSentBy,
            lastPingType = couple.lastPingType,
            lastPingTime = couple.lastPingTime
        )
    }
}
