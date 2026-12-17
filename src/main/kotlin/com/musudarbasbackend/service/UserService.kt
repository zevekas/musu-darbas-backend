package com.musudarbasbackend.service

import com.musudarbasbackend.config.CurrentUser
import com.musudarbasbackend.entity.User
import com.musudarbasbackend.exception.BadRequestException
import com.musudarbasbackend.model.AddBalanceRequest
import com.musudarbasbackend.model.BalanceResponse
import com.musudarbasbackend.model.UserDataRequest
import com.musudarbasbackend.model.UserResponse
import com.musudarbasbackend.repository.DormRepository
import com.musudarbasbackend.repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

@Service
class UserService(
    private val userRepository: UserRepository,
    private val currentUser: CurrentUser,
    private val dormRepository: DormRepository,
    private val roomService: RoomService,
) {
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun createUser(
        clerkId: String,
        email: String,
    ): User = userRepository.save(User(clerkId, email = email, balance = BigDecimal(0.0)))

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun updateEmail(
        user: User,
        newEmail: String,
    ): User {
        user.email = newEmail
        return userRepository.save(user)
    }

    fun getUserData(): UserResponse {
        val user = currentUser.user

        return UserResponse(
            username = user.username,
            dorm = user.room?.dorm?.address,
            room = user.room?.roomNumber,
        )
    }

    @Transactional
    fun saveUserData(request: UserDataRequest) {
        val user = currentUser.user
        val oldRoomId = user.room?.id

        val roomNumber = request.room.replace(" ", "").lowercase()
        val room = roomService.findOrCreateRoom(request.dorm, roomNumber)

        user.username = request.username
        user.room = room
        userRepository.saveAndFlush(user)

        if (oldRoomId != null && oldRoomId != room.id) {
            roomService.deleteRoomIfEmpty(oldRoomId)
        }
    }

    fun getBalance(): BalanceResponse = BalanceResponse(balance = currentUser.user.balance)

    @Transactional
    fun addBalance(request: AddBalanceRequest): BalanceResponse {
        if (request.amount <= BigDecimal.ZERO) {
            throw BadRequestException("Amount must be greater than zero")
        }

        val user = currentUser.user
        user.balance = user.balance + request.amount
        userRepository.save(user)

        return BalanceResponse(balance = user.balance)
    }
}
