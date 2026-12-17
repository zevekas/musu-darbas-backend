package com.musudarbasbackend.model

import com.musudarbasbackend.entity.Product
import java.math.BigDecimal
import java.util.UUID

data class ProductResponse(
    val id: UUID,
    val name: String,
    val type: ProductType,
)

fun Product.toProductResponse() = ProductResponse(id = id!!, name = name, type = type)

data class CreateCatalogProductRequest(
    val name: String,
    val type: ProductType,
    val amount: Int? = null,
    val status: ProductStatus? = null,
    val imageUrl: String? = null,
    val price: BigDecimal? = null,
)
