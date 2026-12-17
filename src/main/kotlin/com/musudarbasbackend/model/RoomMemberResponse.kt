package com.musudarbasbackend.model

import java.math.BigDecimal
import java.util.UUID

data class RoomMemberResponse(
    val userId: UUID,
    val username: String,
    val isCurrentUser: Boolean,
)

data class RoomMemberBalanceResponse(
    val userId: UUID,
    val username: String,
    val isCurrentUser: Boolean,
    val balance: BigDecimal,
)
