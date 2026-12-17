package com.musudarbasbackend.model

import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

data class PurchaseItemRequest(
    val productId: UUID,
    val quantity: Int? = null,
    val lineTotal: BigDecimal,
)

data class CreatePurchaseRequest(
    val paidByUserId: UUID,
    val purchaseDate: LocalDate,
    val note: String? = null,
    val items: List<PurchaseItemRequest>,
)

data class CreatePurchaseResponse(
    val id: UUID,
    val total: BigDecimal,
)

data class RoomExpensesResponse(
    val month: Int,
    val total: BigDecimal,
    val memberCount: Int,
    val perPerson: BigDecimal,
)
