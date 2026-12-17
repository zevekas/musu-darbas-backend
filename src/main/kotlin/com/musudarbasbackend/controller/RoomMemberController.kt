package com.musudarbasbackend.controller

import com.musudarbasbackend.model.RoomMemberBalanceResponse
import com.musudarbasbackend.model.RoomMemberResponse
import com.musudarbasbackend.service.RoomMemberService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/app/room")
class RoomMemberController(
    private val service: RoomMemberService,
) {
    @GetMapping("/members")
    fun getRoomMembers(): List<RoomMemberResponse> = service.getRoomMembers()

    @GetMapping("/balances")
    fun getRoomBalances(): List<RoomMemberBalanceResponse> = service.getRoomBalances()
}
