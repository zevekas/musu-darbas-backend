package com.musudarbasbackend.service

import com.musudarbasbackend.config.CurrentUser
import com.musudarbasbackend.entity.Product
import com.musudarbasbackend.entity.RoomProduct
import com.musudarbasbackend.exception.BadRequestException
import com.musudarbasbackend.exception.NotFoundException
import com.musudarbasbackend.model.AddProductToRoomRequest
import com.musudarbasbackend.model.CreateProductRequest
import com.musudarbasbackend.model.ProductStatus
import com.musudarbasbackend.model.ProductType
import com.musudarbasbackend.model.UpdateRoomProductRequest
import com.musudarbasbackend.repository.ProductRepository
import com.musudarbasbackend.repository.RoomProductRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.util.UUID

@Service
class ProductService(
    private val productRepository: ProductRepository,
    private val roomProductRepository: RoomProductRepository,
    private val currentUser: CurrentUser,
) {
    @Transactional
    fun createProduct(request: CreateProductRequest) {
        val name = request.name.trim()
        if (name.isEmpty()) throw BadRequestException("Product name must not be blank")

        val product =
            productRepository.save(
                Product(name = name, type = request.type, imageUrl = request.imageUrl),
            )

        if (request.addToRoom) {
            val room =
                currentUser.user.room
                    ?: throw BadRequestException("User has not joined a room yet")

            val price =
                request.price
                    ?: throw BadRequestException("Price is required when adding to room")
            if (price < BigDecimal.ZERO) throw BadRequestException("Price must not be negative")

            var status: ProductStatus? = null
            var amount: Int? = null

            when (request.type) {
                ProductType.QUANTITY -> {
                    val requestedAmount =
                        request.amount
                            ?: throw BadRequestException("Amount is required for QUANTITY products")
                    if (requestedAmount < 0) throw BadRequestException("Amount must not be negative")
                    amount = requestedAmount
                }
                ProductType.STATUS -> {
                    status = request.status
                        ?: throw BadRequestException("Status is required for STATUS products")
                }
            }

            roomProductRepository.save(
                RoomProduct(
                    product = product,
                    room = room,
                    status = status,
                    amount = amount,
                    price = price,
                ),
            )
        }
    }

    @Transactional
    fun addProductToRoom(request: AddProductToRoomRequest) {
        val room =
            currentUser.user.room
                ?: throw BadRequestException("User has not joined a room yet")
        val template =
            productRepository.findByIdOrNull(request.templateId)
                ?: throw NotFoundException("Template ${request.templateId} not found")

        roomProductRepository.save(
            RoomProduct(
                product = template,
                room = room,
                status = request.status,
                amount = request.amount,
                price = request.price,
            ),
        )
    }

    @Transactional
    fun updateRoomProduct(
        roomProductId: UUID,
        request: UpdateRoomProductRequest,
    ) {
        val roomProduct =
            roomProductRepository.findByIdOrNull(roomProductId)
                ?: throw NotFoundException("Room product $roomProductId not found")

        if (roomProduct.room.id != currentUser.user.room?.id) {
            throw NotFoundException("Room product $roomProductId not found")
        }
        if (request.amount != null) {
            if (roomProduct.product.type != ProductType.QUANTITY) {
                throw BadRequestException("Amount can only be updated for QUANTITY products")
            }
            if (request.amount < 0) throw BadRequestException("Amount must not be negative")
            roomProduct.amount = request.amount
        }
        if (request.status != null) {
            if (roomProduct.product.type != ProductType.STATUS) {
                throw BadRequestException("Status can only be updated for STATUS products")
            }
            roomProduct.status = request.status
        }

        roomProductRepository.save(roomProduct)
    }
}
