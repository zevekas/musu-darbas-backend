package com.musudarbasbackend.controller

import com.musudarbasbackend.model.CreatePurchaseRequest
import com.musudarbasbackend.model.CreatePurchaseResponse
import com.musudarbasbackend.model.RoomExpensesResponse
import com.musudarbasbackend.service.PurchaseService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/app")
class PurchaseController(
    private val service: PurchaseService,
) {
    @PostMapping("/purchases")
    @ResponseStatus(HttpStatus.CREATED)
    fun createPurchase(
        @RequestBody request: CreatePurchaseRequest,
    ): CreatePurchaseResponse = service.createPurchase(request)

    @GetMapping("/room/expenses/current-month")
    fun getCurrentMonthExpenses(): RoomExpensesResponse = service.getCurrentMonthExpenses()
}
