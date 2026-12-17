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
import com.musudarbasbackend.model.RoomProductResponse
import com.musudarbasbackend.model.UpdateRoomAmountRequest
import com.musudarbasbackend.model.UpdateRoomProductRequest
import com.musudarbasbackend.model.UpdateRoomStatusRequest
import com.musudarbasbackend.model.toResponse
import com.musudarbasbackend.repository.ProductRepository
import com.musudarbasbackend.repository.RoomProductRepository
import com.musudarbasbackend.repository.UserRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

@Service
class ProductService(
    private val productRepository: ProductRepository,
    private val roomProductRepository: RoomProductRepository,
    private val currentUser: CurrentUser,
    private val userRepository: UserRepository,
    private val roomActivityService: RoomActivityService,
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

            splitPrice(price, room.id!!)
            roomActivityService.recordPurchase(room, product.name, price)
        }
    }

    private fun splitPrice(
        price: BigDecimal,
        roomId: UUID,
    ) {
        val buyer = currentUser.user
        val roommates = userRepository.findAllByRoomId(roomId)
        if (roommates.size < 2) return

        val share = price.divide(BigDecimal(roommates.size), 2, RoundingMode.HALF_UP)

        for (user in roommates) {
            if (user.id == buyer.id) {
                user.balance = user.balance + share * BigDecimal(roommates.size - 1)
            } else {
                user.balance = user.balance - share
            }
        }

        userRepository.saveAll(roommates)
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

        splitPrice(request.price, room.id!!)
        roomActivityService.recordPurchase(room, template.name, request.price)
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

            val previous = roomProduct.amount
            roomProduct.amount = request.amount
            roomActivityService.recordAmountChange(roomProduct, previous, request.amount)
        }
        if (request.status != null) {
            if (roomProduct.product.type != ProductType.STATUS) {
                throw BadRequestException("Status can only be updated for STATUS products")
            }

            val previous = roomProduct.status
            roomProduct.status = request.status
            roomActivityService.recordStatusChange(roomProduct, previous, request.status)
        }

        roomProductRepository.save(roomProduct)
    }

    @Transactional(readOnly = true)
    fun getRoomProducts(): List<RoomProductResponse> {
        val room =
            currentUser.user.room
                ?: throw BadRequestException("User has not joined a room yet")

        return roomProductRepository.findAllByRoomId(room.id!!).map { it.toResponse() }
    }

    @Transactional
    fun updateRoomAmount(
        roomProductId: UUID,
        request: UpdateRoomAmountRequest,
    ): RoomProductResponse {
        val roomProduct = findOwnedRoomProduct(roomProductId)

        if (roomProduct.product.type != ProductType.QUANTITY) {
            throw BadRequestException("Amount can only be updated for QUANTITY products")
        }
        if (request.amount < 0) throw BadRequestException("Amount must not be negative")

        val previous = roomProduct.amount
        roomProduct.amount = request.amount
        roomActivityService.recordAmountChange(roomProduct, previous, request.amount)
        return roomProductRepository.saveAndFlush(roomProduct).toResponse()
    }

    @Transactional
    fun updateRoomStatus(
        roomProductId: UUID,
        request: UpdateRoomStatusRequest,
    ): RoomProductResponse {
        val roomProduct = findOwnedRoomProduct(roomProductId)

        if (roomProduct.product.type != ProductType.STATUS) {
            throw BadRequestException("Status can only be updated for STATUS products")
        }

        val previous = roomProduct.status
        roomProduct.status = request.status
        roomActivityService.recordStatusChange(roomProduct, previous, request.status)
        return roomProductRepository.saveAndFlush(roomProduct).toResponse()
    }

    private fun findOwnedRoomProduct(roomProductId: UUID): RoomProduct {
        val roomProduct =
            roomProductRepository.findByIdOrNull(roomProductId)
                ?: throw NotFoundException("Room product $roomProductId not found")

        if (roomProduct.room.id != currentUser.user.room?.id) {
            throw NotFoundException("Room product $roomProductId not found")
        }
        return roomProduct
    }
}
