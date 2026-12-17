package com.musudarbasbackend.service

import com.musudarbasbackend.config.CurrentUser
import com.musudarbasbackend.entity.Room
import com.musudarbasbackend.entity.RoomActivity
import com.musudarbasbackend.entity.RoomProduct
import com.musudarbasbackend.exception.BadRequestException
import com.musudarbasbackend.model.ActivityKind
import com.musudarbasbackend.model.ProductStatus
import com.musudarbasbackend.model.PurchaseActivityResponse
import com.musudarbasbackend.model.RoomActivityResponse
import com.musudarbasbackend.model.StockUpdateActivityResponse
import com.musudarbasbackend.repository.RoomActivityRepository
import com.musudarbasbackend.repository.UserRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode

private const val MAX_LIMIT = 100

@Service
class RoomActivityService(
    private val activityRepository: RoomActivityRepository,
    private val userRepository: UserRepository,
    private val currentUser: CurrentUser,
) {
    @Transactional(readOnly = true)
    fun getActivity(limit: Int?): List<RoomActivityResponse> {
        val room =
            currentUser.user.room
                ?: throw BadRequestException("User has not joined a room yet")
        val size = (limit ?: MAX_LIMIT).coerceIn(1, MAX_LIMIT)

        return activityRepository
            .findByRoomIdOrderByCreatedAtDesc(room.id!!, PageRequest.of(0, size))
            .map { it.toResponse() }
    }

    fun recordAmountChange(
        roomProduct: RoomProduct,
        from: Int?,
        to: Int,
    ) {
        val previous = from ?: 0
        if (previous == to) return
        activityRepository.save(
            RoomActivity(
                room = roomProduct.room,
                user = currentUser.user,
                kind = ActivityKind.STOCK_UPDATE,
                productName = roomProduct.product.name,
                fromAmount = previous,
                toAmount = to,
            ),
        )
    }

    fun recordStatusChange(
        roomProduct: RoomProduct,
        from: ProductStatus?,
        to: ProductStatus,
    ) {
        if (from == null || from == to) return
        activityRepository.save(
            RoomActivity(
                room = roomProduct.room,
                user = currentUser.user,
                kind = ActivityKind.STOCK_UPDATE,
                productName = roomProduct.product.name,
                fromStatus = from,
                toStatus = to,
            ),
        )
    }

    fun recordPurchase(
        room: Room,
        description: String,
        total: BigDecimal,
    ) {
        val members = userRepository.findAllByRoomId(room.id!!).size.coerceAtLeast(1)
        activityRepository.save(
            RoomActivity(
                room = room,
                user = currentUser.user,
                kind = ActivityKind.PURCHASE,
                description = description,
                total = total,
                perPerson = total.divide(BigDecimal(members), 2, RoundingMode.HALF_UP),
            ),
        )
    }

    private fun RoomActivity.toResponse(): RoomActivityResponse =
        when (kind) {
            ActivityKind.STOCK_UPDATE -> {
                StockUpdateActivityResponse(
                    id = id!!,
                    username = user.username!!,
                    createdAt = createdAt,
                    productName = productName ?: "",
                    from = (fromAmount ?: fromStatus)!!,
                    to = (toAmount ?: toStatus)!!,
                )
            }

            ActivityKind.PURCHASE -> {
                PurchaseActivityResponse(
                    id = id!!,
                    username = user.username!!,
                    createdAt = createdAt,
                    description = description ?: "",
                    total = total ?: BigDecimal.ZERO,
                    perPerson = perPerson ?: BigDecimal.ZERO,
                )
            }
        }
}
