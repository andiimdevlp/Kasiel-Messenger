package com.kasiel.messenger.core.data

import com.kasiel.messenger.core.data.auth.OtpChallenge
import com.kasiel.messenger.core.data.model.User
import com.kasiel.messenger.core.network.dto.OtpChallengeDto
import com.kasiel.messenger.core.network.dto.UserDto

internal fun UserDto.toDomain(): User = User(
    id = id,
    name = name,
    phone = phone,
    bio = bio,
    colorHex = color,
    online = online,
)

internal fun OtpChallengeDto.toDomain(): OtpChallenge = OtpChallenge(
    challengeId = challengeId,
    expiresAt = expiresAt,
    debugCode = debugCode,
)
