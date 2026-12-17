package com.musudarbasbackend.controller

import com.musudarbasbackend.model.CreateCatalogProductRequest
import com.musudarbasbackend.model.ProductResponse
import com.musudarbasbackend.service.ProductCatalogService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/app/products")
class ProductCatalogController(
    private val service: ProductCatalogService,
) {
    @GetMapping
    fun getProducts(): List<ProductResponse> = service.getProducts()

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createProduct(
        @RequestBody request: CreateCatalogProductRequest,
    ): ProductResponse = service.createProduct(request)
}
