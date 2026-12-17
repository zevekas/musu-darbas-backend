package com.musudarbasbackend.repository

import com.musudarbasbackend.entity.RoomActivity
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface RoomActivityRepository : JpaRepository<RoomActivity, UUID> {
    fun findByRoomIdOrderByCreatedAtDesc(
        roomId: UUID,
        pageable: Pageable,
    ): List<RoomActivity>
}
