package com.musudarbasbackend.model

data class UpdateRoomAmountRequest(
    val amount: Int,
    val reason: String? = null,
)
