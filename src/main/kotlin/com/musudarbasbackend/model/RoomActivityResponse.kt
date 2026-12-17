package com.musudarbasbackend.model

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

sealed interface RoomActivityResponse {
    val id: UUID
    val kind: ActivityKind
    val username: String
    val createdAt: Instant
}

data class StockUpdateActivityResponse(
    override val id: UUID,
    override val username: String,
    override val createdAt: Instant,
    val productName: String,
    val from: Any,
    val to: Any,
    override val kind: ActivityKind = ActivityKind.STOCK_UPDATE,
) : RoomActivityResponse

data class PurchaseActivityResponse(
    override val id: UUID,
    override val username: String,
    override val createdAt: Instant,
    val description: String,
    val total: BigDecimal,
    val perPerson: BigDecimal,
    override val kind: ActivityKind = ActivityKind.PURCHASE,
) : RoomActivityResponse
