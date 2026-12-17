package com.musudarbasbackend.controller

import com.musudarbasbackend.model.RoomProductResponse
import com.musudarbasbackend.model.UpdateRoomAmountRequest
import com.musudarbasbackend.model.UpdateRoomStatusRequest
import com.musudarbasbackend.service.ProductService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/app/room/products")
class RoomProductController(
    private val service: ProductService,
) {
    @GetMapping
    fun getRoomProducts(): List<RoomProductResponse> = service.getRoomProducts()

    @PatchMapping("/{roomProductId}/amount")
    fun updateRoomAmount(
        @PathVariable roomProductId: UUID,
        @RequestBody request: UpdateRoomAmountRequest,
    ): RoomProductResponse = service.updateRoomAmount(roomProductId, request)

    @PatchMapping("/{roomProductId}/status")
    fun updateRoomStatus(
        @PathVariable roomProductId: UUID,
        @RequestBody request: UpdateRoomStatusRequest,
    ): RoomProductResponse = service.updateRoomStatus(roomProductId, request)
}
