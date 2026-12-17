package com.musudarbasbackend.model

data class UpdateRoomStatusRequest(
    val status: ProductStatus,
    val reason: String? = null,
)
