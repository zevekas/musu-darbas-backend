package com.musudarbasbackend.controller

import com.musudarbasbackend.model.AddProductToRoomRequest
import com.musudarbasbackend.model.CreateProductRequest
import com.musudarbasbackend.model.UpdateRoomProductRequest
import com.musudarbasbackend.service.ProductService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/app/product")
class ProductController(
    private val service: ProductService,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createProduct(
        @RequestBody request: CreateProductRequest,
    ) {
        service.createProduct(request)
    }

    @PostMapping("/add-to-room")
    @ResponseStatus(HttpStatus.CREATED)
    fun addProductToRoom(
        @RequestBody request: AddProductToRoomRequest,
    ) {
        service.addProductToRoom(request)
    }

    @PatchMapping("/room/{roomProductId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun updateRoomProduct(
        @PathVariable roomProductId: UUID,
        @RequestBody request: UpdateRoomProductRequest,
    ) {
        service.updateRoomProduct(roomProductId, request)
    }
}
