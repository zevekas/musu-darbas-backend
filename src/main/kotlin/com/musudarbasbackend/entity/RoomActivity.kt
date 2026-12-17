package com.musudarbasbackend.entity

import com.musudarbasbackend.model.ActivityKind
import com.musudarbasbackend.model.ProductStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "room_activity")
class RoomActivity(
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    val room: Room,
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    val kind: ActivityKind,
    val productName: String? = null,
    val fromAmount: Int? = null,
    val toAmount: Int? = null,
    @Enumerated(EnumType.STRING)
    val fromStatus: ProductStatus? = null,
    @Enumerated(EnumType.STRING)
    val toStatus: ProductStatus? = null,
    val description: String? = null,
    val total: BigDecimal? = null,
    val perPerson: BigDecimal? = null,
    @Column(nullable = false)
    val createdAt: Instant = Instant.now(),
) {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null
}
