package com.musudarbasbackend.model

import com.musudarbasbackend.entity.RoomProduct
import java.time.Instant
import java.util.UUID

data class RoomProductResponse(
    val id: UUID,
    val productId: UUID,
    val name: String,
    val type: ProductType,
    val imageUrl: String?,
    val amount: Int?,
    val status: ProductStatus?,
    val updatedAt: Instant,
)

fun RoomProduct.toResponse() =
    RoomProductResponse(
        id = id!!,
        productId = product.id!!,
        name = product.name,
        type = product.type,
        imageUrl = product.imageUrl,
        amount = amount,
        status = status,
        updatedAt = updatedAt!!,
    )
