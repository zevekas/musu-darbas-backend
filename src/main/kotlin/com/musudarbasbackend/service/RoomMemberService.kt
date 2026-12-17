package com.musudarbasbackend.service

import com.musudarbasbackend.config.CurrentUser
import com.musudarbasbackend.exception.BadRequestException
import com.musudarbasbackend.model.RoomMemberBalanceResponse
import com.musudarbasbackend.model.RoomMemberResponse
import com.musudarbasbackend.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RoomMemberService(
    private val userRepository: UserRepository,
    private val currentUser: CurrentUser,
) {
    @Transactional(readOnly = true)
    fun getRoomMembers(): List<RoomMemberResponse> {
        val me = currentUser.user
        return findRoommates().map {
            RoomMemberResponse(
                userId = it.id!!,
                username = it.username!!,
                isCurrentUser = it.id == me.id,
            )
        }
    }

    @Transactional(readOnly = true)
    fun getRoomBalances(): List<RoomMemberBalanceResponse> {
        val me = currentUser.user
        return findRoommates().map {
            RoomMemberBalanceResponse(
                userId = it.id!!,
                username = it.username!!,
                isCurrentUser = it.id == me.id,
                balance = it.balance,
            )
        }
    }

    private fun findRoommates() =
        userRepository.findAllByRoomId(
            (
                currentUser.user.room
                    ?: throw BadRequestException("User has not joined a room yet")
            ).id!!,
        )
}
