package com.musudarbasbackend.service

import com.musudarbasbackend.config.CurrentUser
import com.musudarbasbackend.entity.Product
import com.musudarbasbackend.entity.Purchase
import com.musudarbasbackend.entity.PurchaseItem
import com.musudarbasbackend.entity.Room
import com.musudarbasbackend.entity.User
import com.musudarbasbackend.exception.BadRequestException
import com.musudarbasbackend.exception.NotFoundException
import com.musudarbasbackend.model.CreatePurchaseRequest
import com.musudarbasbackend.model.CreatePurchaseResponse
import com.musudarbasbackend.model.ProductStatus
import com.musudarbasbackend.model.ProductType
import com.musudarbasbackend.model.RoomExpensesResponse
import com.musudarbasbackend.repository.PurchaseRepository
import com.musudarbasbackend.repository.RoomProductRepository
import com.musudarbasbackend.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId

private val EXPENSES_ZONE: ZoneId = ZoneId.of("Europe/Vilnius")

data class PurchaseLine(
    val product: Product,
    val quantity: Int?,
    val lineTotal: BigDecimal,
)

@Service
class PurchaseService(
    private val purchaseRepository: PurchaseRepository,
    private val roomProductRepository: RoomProductRepository,
    private val userRepository: UserRepository,
    private val roomActivityService: RoomActivityService,
    private val currentUser: CurrentUser,
) {
    @Transactional
    fun createPurchase(request: CreatePurchaseRequest): CreatePurchaseResponse {
        val room =
            currentUser.user.room
                ?: throw BadRequestException("User has not joined a room yet")
        val roomId = room.id!!

        if (request.items.isEmpty()) throw BadRequestException("Purchase must contain at least one item")
        if (request.items.any { it.lineTotal < BigDecimal.ZERO }) {
            throw BadRequestException("Line total must not be negative")
        }
        val lineTotals = request.items.map { it.lineTotal.setScale(2, RoundingMode.HALF_UP) }
        val total = lineTotals.fold(BigDecimal.ZERO) { acc, v -> acc + v }
        if (total <= BigDecimal.ZERO) throw BadRequestException("Purchase total must be greater than zero")

        val roommates = userRepository.findAllByRoomId(roomId)
        val payer =
            roommates.firstOrNull { it.id == request.paidByUserId }
                ?: throw BadRequestException("Payer is not a member of your room")

        val roomProducts = roomProductRepository.findAllByRoomId(roomId)
        val touched = mutableListOf<com.musudarbasbackend.entity.RoomProduct>()
        val productNames = mutableListOf<String>()

        for (item in request.items) {
            val roomProduct =
                roomProducts.firstOrNull { it.product.id == item.productId }
                    ?: throw NotFoundException("Product ${item.productId} is not in your room")

            when (roomProduct.product.type) {
                ProductType.QUANTITY -> {
                    val quantity =
                        item.quantity
                            ?: throw BadRequestException("Quantity is required for QUANTITY products")
                    if (quantity <= 0) throw BadRequestException("Quantity must be greater than zero")

                    val previous = roomProduct.amount ?: 0
                    val updated = previous.toLong() + quantity
                    if (updated > Int.MAX_VALUE) throw BadRequestException("Resulting amount is too large")

                    roomProduct.amount = updated.toInt()
                    roomActivityService.recordAmountChange(roomProduct, previous, updated.toInt())
                }

                ProductType.STATUS -> {
                    val previous = roomProduct.status
                    roomProduct.status = ProductStatus.FULL
                    roomActivityService.recordStatusChange(roomProduct, previous, ProductStatus.FULL)
                }
            }
            touched.add(roomProduct)
            productNames.add(roomProduct.product.name)
        }
        roomProductRepository.saveAll(touched)

        val note =
            request.note
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.take(500)
        val lines =
            request.items.mapIndexed { index, item ->
                PurchaseLine(
                    product = roomProducts.first { it.product.id == item.productId }.product,
                    quantity = item.quantity,
                    lineTotal = lineTotals[index],
                )
            }
        val description = (note ?: productNames.distinct().joinToString(", ")).take(255)
        val saved =
            savePurchase(
                room = room,
                payer = payer,
                roommates = roommates,
                purchaseDate = request.purchaseDate,
                note = note,
                lines = lines,
                description = description,
            )

        return CreatePurchaseResponse(id = saved.id!!, total = saved.total)
    }

    @Transactional
    fun savePurchase(
        room: Room,
        payer: User,
        roommates: List<User>,
        purchaseDate: LocalDate,
        note: String?,
        lines: List<PurchaseLine>,
        description: String,
    ): Purchase {
        val total = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.lineTotal }
        val purchase =
            Purchase(
                room = room,
                paidBy = payer,
                purchaseDate = purchaseDate,
                note = note,
                total = total,
            )
        lines.forEach { line ->
            purchase.items.add(
                PurchaseItem(
                    purchase = purchase,
                    product = line.product,
                    quantity = line.quantity,
                    lineTotal = line.lineTotal,
                ),
            )
        }
        val saved = purchaseRepository.save(purchase)

        splitAmongRoommates(total, payer, roommates)
        roomActivityService.recordPurchase(room, description, total)
        return saved
    }

    fun today(): LocalDate = LocalDate.now(EXPENSES_ZONE)

    @Transactional(readOnly = true)
    fun getCurrentMonthExpenses(): RoomExpensesResponse {
        val room =
            currentUser.user.room
                ?: throw BadRequestException("User has not joined a room yet")
        val roomId = room.id!!

        val today = today()
        val start = today.withDayOfMonth(1)
        val end = start.plusMonths(1)

        val total = purchaseRepository.sumTotalInRange(roomId, start, end) ?: BigDecimal.ZERO
        val memberCount = userRepository.findAllByRoomId(roomId).size
        val perPerson =
            if (memberCount == 0) {
                BigDecimal.ZERO
            } else {
                total.divide(BigDecimal(memberCount), 2, RoundingMode.HALF_UP)
            }

        return RoomExpensesResponse(
            month = today.monthValue,
            total = total,
            memberCount = memberCount,
            perPerson = perPerson,
        )
    }

    // Same math as ProductService.splitPrice, but with an explicit payer.
    private fun splitAmongRoommates(
        total: BigDecimal,
        payer: User,
        roommates: List<User>,
    ) {
        if (roommates.size < 2) return

        val share = total.divide(BigDecimal(roommates.size), 2, RoundingMode.HALF_UP)

        for (user in roommates) {
            if (user.id == payer.id) {
                user.balance = user.balance + share * BigDecimal(roommates.size - 1)
            } else {
                user.balance = user.balance - share
            }
        }
        userRepository.saveAll(roommates)
    }
}
