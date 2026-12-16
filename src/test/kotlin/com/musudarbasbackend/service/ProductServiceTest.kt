package com.musudarbasbackend.service

import com.musudarbasbackend.config.CurrentUser
import com.musudarbasbackend.entity.Product
import com.musudarbasbackend.entity.Room
import com.musudarbasbackend.entity.RoomProduct
import com.musudarbasbackend.entity.User
import com.musudarbasbackend.exception.BadRequestException
import com.musudarbasbackend.exception.NotFoundException
import com.musudarbasbackend.model.AddProductToRoomRequest
import com.musudarbasbackend.model.CreateProductRequest
import com.musudarbasbackend.model.ProductStatus
import com.musudarbasbackend.model.ProductType
import com.musudarbasbackend.model.UpdateRoomProductRequest
import com.musudarbasbackend.repository.ProductRepository
import com.musudarbasbackend.repository.RoomProductRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.data.repository.findByIdOrNull
import java.math.BigDecimal
import java.util.UUID

class ProductServiceTest {
    private val productRepository = mockk<ProductRepository>()
    private val roomProductRepository = mockk<RoomProductRepository>()
    private val currentUser = mockk<CurrentUser>()
    private val service = ProductService(productRepository, roomProductRepository, currentUser)

    private val room = mockk<Room>()
    private val savedProduct = slot<Product>()
    private val savedRoomProduct = slot<RoomProduct>()

    private fun userWithRoom(room: Room?) = User("clerk_1", email = "a@mail.com", balance = BigDecimal.ZERO, room = room)

    private fun roomProductIn(
        inRoom: Room,
        amount: Int? = null,
        status: ProductStatus? = null,
        type: ProductType = ProductType.QUANTITY,
    ): RoomProduct =
        RoomProduct(
            id = UUID.randomUUID(),
            product = Product(name = "Eggs", type = type),
            room = inRoom,
            amount = amount,
            status = status,
            price = BigDecimal("2.50"),
        )

    @BeforeEach
    fun setUp() {
        every { productRepository.save(capture(savedProduct)) } answers { savedProduct.captured }
        every { roomProductRepository.save(capture(savedRoomProduct)) } answers { savedRoomProduct.captured }
    }

    @Test
    fun `createProduct saves trimmed product and does not add it to room when addToRoom is false`() {
        val request =
            CreateProductRequest(
                name = "  Kiausiniai  ",
                type = ProductType.QUANTITY,
                imageUrl = "/images/a.jpg",
                addToRoom = false,
            )

        service.createProduct(request)

        assertEquals("Kiausiniai", savedProduct.captured.name)
        assertEquals(ProductType.QUANTITY, savedProduct.captured.type)
        assertEquals("/images/a.jpg", savedProduct.captured.imageUrl)
        verify(exactly = 1) { productRepository.save(any()) }
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `createProduct adds QUANTITY product to room with amount and price`() {
        every { currentUser.user } returns userWithRoom(room)
        val request =
            CreateProductRequest(
                name = "Kiausiniai",
                type = ProductType.QUANTITY,
                amount = 10,
                price = BigDecimal("2.50"),
                addToRoom = true,
            )

        service.createProduct(request)

        assertSame(savedProduct.captured, savedRoomProduct.captured.product)
        assertSame(room, savedRoomProduct.captured.room)
        assertEquals(10, savedRoomProduct.captured.amount)
        assertNull(savedRoomProduct.captured.status)
        assertEquals(BigDecimal("2.50"), savedRoomProduct.captured.price)
    }

    @Test
    fun `createProduct adds STATUS product to room with status and no amount`() {
        every { currentUser.user } returns userWithRoom(room)
        val request =
            CreateProductRequest(
                name = "Indu ploviklis",
                type = ProductType.STATUS,
                status = ProductStatus.FULL,
                price = BigDecimal("3.00"),
                addToRoom = true,
            )

        service.createProduct(request)

        assertEquals(ProductStatus.FULL, savedRoomProduct.captured.status)
        assertNull(savedRoomProduct.captured.amount)
    }

    @Test
    fun `createProduct throws BadRequestException when name is blank`() {
        val request = CreateProductRequest(name = "   ", type = ProductType.QUANTITY)

        val ex = assertThrows<BadRequestException> { service.createProduct(request) }

        assertEquals("Product name must not be blank", ex.message)
        verify(exactly = 0) { productRepository.save(any()) }
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `createProduct throws BadRequestException when user has no room`() {
        every { currentUser.user } returns userWithRoom(null)
        val request =
            CreateProductRequest(
                name = "Kiausiniai",
                type = ProductType.QUANTITY,
                amount = 10,
                price = BigDecimal("2.50"),
                addToRoom = true,
            )

        val ex = assertThrows<BadRequestException> { service.createProduct(request) }

        assertEquals("User has not joined a room yet", ex.message)
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `createProduct throws BadRequestException when price is missing`() {
        every { currentUser.user } returns userWithRoom(room)
        val request =
            CreateProductRequest(
                name = "Kiausiniai",
                type = ProductType.QUANTITY,
                amount = 10,
                addToRoom = true,
            )

        val ex = assertThrows<BadRequestException> { service.createProduct(request) }

        assertEquals("Price is required when adding to room", ex.message)
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `createProduct throws BadRequestException when price is negative`() {
        every { currentUser.user } returns userWithRoom(room)
        val request =
            CreateProductRequest(
                name = "Kiausiniai",
                type = ProductType.QUANTITY,
                amount = 10,
                price = BigDecimal("-1"),
                addToRoom = true,
            )

        val ex = assertThrows<BadRequestException> { service.createProduct(request) }

        assertEquals("Price must not be negative", ex.message)
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `createProduct throws BadRequestException when QUANTITY product has no amount`() {
        every { currentUser.user } returns userWithRoom(room)
        val request =
            CreateProductRequest(
                name = "Kiausiniai",
                type = ProductType.QUANTITY,
                price = BigDecimal("2.50"),
                addToRoom = true,
            )

        val ex = assertThrows<BadRequestException> { service.createProduct(request) }

        assertEquals("Amount is required for QUANTITY products", ex.message)
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `createProduct throws BadRequestException when amount is negative`() {
        every { currentUser.user } returns userWithRoom(room)
        val request =
            CreateProductRequest(
                name = "Kiausiniai",
                type = ProductType.QUANTITY,
                amount = -1,
                price = BigDecimal("2.50"),
                addToRoom = true,
            )

        val ex = assertThrows<BadRequestException> { service.createProduct(request) }

        assertEquals("Amount must not be negative", ex.message)
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `createProduct throws BadRequestException when STATUS product has no status`() {
        every { currentUser.user } returns userWithRoom(room)
        val request =
            CreateProductRequest(
                name = "Indu ploviklis",
                type = ProductType.STATUS,
                price = BigDecimal("3.00"),
                addToRoom = true,
            )

        val ex = assertThrows<BadRequestException> { service.createProduct(request) }

        assertEquals("Status is required for STATUS products", ex.message)
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `addProductToRoom adds the template to the user's room with amount and price`() {
        val templateId = UUID.randomUUID()
        val template = Product(id = templateId, name = "Soap", type = ProductType.QUANTITY)
        every { currentUser.user } returns userWithRoom(room)
        every { productRepository.findByIdOrNull(templateId) } returns template

        service.addProductToRoom(
            AddProductToRoomRequest(templateId = templateId, price = BigDecimal("2.50"), amount = 4),
        )

        assertSame(template, savedRoomProduct.captured.product)
        assertSame(room, savedRoomProduct.captured.room)
        assertEquals(4, savedRoomProduct.captured.amount)
        assertNull(savedRoomProduct.captured.status)
        assertEquals(BigDecimal("2.50"), savedRoomProduct.captured.price)
    }

    @Test
    fun `addProductToRoom throws BadRequestException when user has no room`() {
        every { currentUser.user } returns userWithRoom(null)

        assertThrows<BadRequestException> {
            service.addProductToRoom(AddProductToRoomRequest(UUID.randomUUID(), BigDecimal.ONE))
        }
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `addProductToRoom throws NotFoundException when template does not exist`() {
        val templateId = UUID.randomUUID()
        every { currentUser.user } returns userWithRoom(room)
        every { productRepository.findByIdOrNull(templateId) } returns null

        assertThrows<NotFoundException> {
            service.addProductToRoom(AddProductToRoomRequest(templateId, BigDecimal.ONE))
        }
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `updateRoomProduct changes the amount of a product in the user's room`() {
        val roomProduct = roomProductIn(room, amount = 3)
        every { room.id } returns UUID.randomUUID()
        every { currentUser.user } returns userWithRoom(room)
        every { roomProductRepository.findByIdOrNull(roomProduct.id!!) } returns roomProduct

        service.updateRoomProduct(roomProduct.id!!, UpdateRoomProductRequest(amount = 2))

        assertEquals(2, savedRoomProduct.captured.amount)
    }

    @Test
    fun `updateRoomProduct changes the status of a product in the user's room`() {
        val roomProduct = roomProductIn(room, status = ProductStatus.FULL, type = ProductType.STATUS)
        every { room.id } returns UUID.randomUUID()
        every { currentUser.user } returns userWithRoom(room)
        every { roomProductRepository.findByIdOrNull(roomProduct.id!!) } returns roomProduct

        service.updateRoomProduct(roomProduct.id!!, UpdateRoomProductRequest(status = ProductStatus.HALF))

        assertEquals(ProductStatus.HALF, savedRoomProduct.captured.status)
    }

    @Test
    fun `updateRoomProduct throws NotFoundException when room product does not exist`() {
        val roomProductId = UUID.randomUUID()
        every { roomProductRepository.findByIdOrNull(roomProductId) } returns null

        assertThrows<NotFoundException> {
            service.updateRoomProduct(roomProductId, UpdateRoomProductRequest(amount = 2))
        }
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `updateRoomProduct throws NotFoundException when product belongs to another room`() {
        val otherRoom = mockk<Room>()
        val roomProduct = roomProductIn(otherRoom, amount = 3)
        every { room.id } returns UUID.randomUUID()
        every { otherRoom.id } returns UUID.randomUUID()
        every { currentUser.user } returns userWithRoom(room)
        every { roomProductRepository.findByIdOrNull(roomProduct.id!!) } returns roomProduct

        assertThrows<NotFoundException> {
            service.updateRoomProduct(roomProduct.id!!, UpdateRoomProductRequest(amount = 2))
        }
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `updateRoomProduct throws BadRequestException when amount is negative`() {
        val roomProduct = roomProductIn(room, amount = 3)
        every { room.id } returns UUID.randomUUID()
        every { currentUser.user } returns userWithRoom(room)
        every { roomProductRepository.findByIdOrNull(roomProduct.id!!) } returns roomProduct

        assertThrows<BadRequestException> {
            service.updateRoomProduct(roomProduct.id!!, UpdateRoomProductRequest(amount = -1))
        }
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `updateRoomProduct throws BadRequestException when amount is sent for a STATUS product`() {
        val roomProduct = roomProductIn(room, status = ProductStatus.FULL, type = ProductType.STATUS)
        every { room.id } returns UUID.randomUUID()
        every { currentUser.user } returns userWithRoom(room)
        every { roomProductRepository.findByIdOrNull(roomProduct.id!!) } returns roomProduct

        assertThrows<BadRequestException> {
            service.updateRoomProduct(roomProduct.id!!, UpdateRoomProductRequest(amount = 2))
        }
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }

    @Test
    fun `updateRoomProduct throws BadRequestException when status is sent for a QUANTITY product`() {
        val roomProduct = roomProductIn(room, amount = 3)
        every { room.id } returns UUID.randomUUID()
        every { currentUser.user } returns userWithRoom(room)
        every { roomProductRepository.findByIdOrNull(roomProduct.id!!) } returns roomProduct

        assertThrows<BadRequestException> {
            service.updateRoomProduct(roomProduct.id!!, UpdateRoomProductRequest(status = ProductStatus.HALF))
        }
        verify(exactly = 0) { roomProductRepository.save(any()) }
    }
}
