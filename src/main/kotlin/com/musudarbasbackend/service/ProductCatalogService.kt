package com.musudarbasbackend.service

import com.musudarbasbackend.config.CurrentUser
import com.musudarbasbackend.entity.Product
import com.musudarbasbackend.entity.RoomProduct
import com.musudarbasbackend.exception.BadRequestException
import com.musudarbasbackend.model.CreateCatalogProductRequest
import com.musudarbasbackend.model.ProductResponse
import com.musudarbasbackend.model.ProductStatus
import com.musudarbasbackend.model.ProductType
import com.musudarbasbackend.model.toProductResponse
import com.musudarbasbackend.repository.ProductRepository
import com.musudarbasbackend.repository.RoomProductRepository
import com.musudarbasbackend.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode

@Service
class ProductCatalogService(
    private val productRepository: ProductRepository,
    private val roomProductRepository: RoomProductRepository,
    private val userRepository: UserRepository,
    private val purchaseService: PurchaseService,
    private val currentUser: CurrentUser,
) {
    @Transactional(readOnly = true)
    fun getProducts(): List<ProductResponse> {
        val room =
            currentUser.user.room
                ?: throw BadRequestException("User has not joined a room yet")

        return roomProductRepository
            .findAllByRoomId(room.id!!)
            .map { it.product }
            .distinctBy { it.id }
            .sortedBy { it.name.lowercase() }
            .map { it.toProductResponse() }
    }

    @Transactional
    fun createProduct(request: CreateCatalogProductRequest): ProductResponse {
        val room =
            currentUser.user.room
                ?: throw BadRequestException("User has not joined a room yet")

        val name = request.name.trim()
        if (name.isEmpty()) throw BadRequestException("Product name must not be blank")
        if (name.length > 255) throw BadRequestException("Product name is too long")

        val imageUrl = request.imageUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (imageUrl != null && imageUrl.length > 500) {
            throw BadRequestException("Image URL is too long")
        }

        val price = request.price?.setScale(2, RoundingMode.HALF_UP)
        if (price != null && price < BigDecimal.ZERO) throw BadRequestException("Price must not be negative")

        val amount: Int?
        val status =
            when (request.type) {
                ProductType.QUANTITY -> {
                    amount = request.amount ?: 0
                    if (amount < 0) throw BadRequestException("Amount must not be negative")
                    null
                }

                ProductType.STATUS -> {
                    amount = null
                    request.status ?: ProductStatus.EMPTY
                }
            }

        val product =
            productRepository.save(Product(name = name, type = request.type, imageUrl = imageUrl))

        roomProductRepository.save(
            RoomProduct(
                product = product,
                room = room,
                status = status,
                amount = amount,
                price = price ?: BigDecimal.ZERO,
            ),
        )

        if (price != null && price > BigDecimal.ZERO) {
            purchaseService.savePurchase(
                room = room,
                payer = currentUser.user,
                roommates = userRepository.findAllByRoomId(room.id!!),
                purchaseDate = purchaseService.today(),
                note = null,
                lines = listOf(PurchaseLine(product = product, quantity = amount?.takeIf { it > 0 }, lineTotal = price)),
                description = name,
            )
        }

        return product.toProductResponse()
    }
}
