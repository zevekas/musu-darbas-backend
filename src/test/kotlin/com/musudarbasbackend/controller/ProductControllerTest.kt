package com.musudarbasbackend.controller

import com.musudarbasbackend.exception.BadRequestException
import com.musudarbasbackend.exception.NotFoundException
import com.musudarbasbackend.model.CreateProductRequest
import com.musudarbasbackend.model.ProductType
import com.musudarbasbackend.model.UpdateRoomProductRequest
import com.musudarbasbackend.service.ProductService
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import java.math.BigDecimal
import java.util.UUID

@WebMvcTest(ProductController::class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ProductControllerTest.MockConfig::class)
class ProductControllerTest {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var service: ProductService

    @BeforeEach
    fun resetMocks() {
        clearMocks(service)
    }

    @Test
    fun `creates product and returns 201`() {
        val request =
            CreateProductRequest(
                name = "Kiausiniai",
                type = ProductType.QUANTITY,
                amount = 10,
                price = BigDecimal("2.5"),
                addToRoom = true,
            )
        every { service.createProduct(request) } just runs

        mockMvc
            .post("/api/app/product") {
                contentType = MediaType.APPLICATION_JSON
                content =
                    """
                    {
                        "name": "Kiausiniai",
                        "type": "QUANTITY",
                        "amount": 10,
                        "price": 2.5,
                        "addToRoom": true
                    }
                    """.trimIndent()
            }.andExpect { status { isCreated() } }

        verify(exactly = 1) { service.createProduct(request) }
    }

    @Test
    fun `returns 400 when service rejects the product`() {
        every { service.createProduct(any()) } throws BadRequestException("Product name must not be blank")

        mockMvc
            .post("/api/app/product") {
                contentType = MediaType.APPLICATION_JSON
                content =
                    """
                    {
                        "name": "   ",
                        "type": "QUANTITY"
                    }
                    """.trimIndent()
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.detail") { value("Product name must not be blank") }
            }
    }

    @Test
    fun `returns 400 when required fields are missing`() {
        mockMvc
            .post("/api/app/product") {
                contentType = MediaType.APPLICATION_JSON
                content = """{ "type": "QUANTITY" }"""
            }.andExpect { status { isBadRequest() } }

        verify(exactly = 0) { service.createProduct(any()) }
    }

    @Test
    fun `updates room product and returns 204`() {
        val id = UUID.randomUUID()
        every { service.updateRoomProduct(id, UpdateRoomProductRequest(amount = 2)) } just runs

        mockMvc
            .patch("/api/app/product/room/$id") {
                contentType = MediaType.APPLICATION_JSON
                content = """{ "amount": 2 }"""
            }.andExpect { status { isNoContent() } }

        verify(exactly = 1) { service.updateRoomProduct(id, UpdateRoomProductRequest(amount = 2)) }
    }

    @Test
    fun `returns 404 when room product is not found`() {
        every { service.updateRoomProduct(any(), any()) } throws NotFoundException("Room product not found")

        mockMvc
            .patch("/api/app/product/room/${UUID.randomUUID()}") {
                contentType = MediaType.APPLICATION_JSON
                content = """{ "amount": 2 }"""
            }.andExpect { status { isNotFound() } }
    }

    @TestConfiguration
    class MockConfig {
        @Bean
        fun productService(): ProductService = mockk()
    }
}
