package com.musudarbasbackend.controller

import com.musudarbasbackend.model.RoomActivityResponse
import com.musudarbasbackend.service.RoomActivityService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/app/room/activity")
class RoomActivityController(
    private val service: RoomActivityService,
) {
    @GetMapping
    fun getActivity(
        @RequestParam(required = false) limit: Int?,
    ): List<RoomActivityResponse> = service.getActivity(limit)
}
