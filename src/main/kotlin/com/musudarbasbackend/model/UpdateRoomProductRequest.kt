package com.musudarbasbackend.model

data class UpdateRoomProductRequest(
    val amount: Int? = null,
    val status: ProductStatus? = null,
)
