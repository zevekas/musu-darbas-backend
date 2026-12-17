package com.musudarbasbackend.model

import java.math.BigDecimal
import java.util.UUID

data class AddProductToRoomRequest(
    val templateId: UUID,
    val price: BigDecimal,
    val amount: Int? = null,
    val status: ProductStatus? = null,
)
