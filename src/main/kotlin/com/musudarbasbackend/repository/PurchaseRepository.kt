package com.musudarbasbackend.repository

import com.musudarbasbackend.entity.Purchase
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

interface PurchaseRepository : JpaRepository<Purchase, UUID> {
    @Query(
        """
        select sum(p.total) from Purchase p
        where p.room.id = :roomId
          and p.purchaseDate >= :from
          and p.purchaseDate < :to
        """,
    )
    fun sumTotalInRange(
        @Param("roomId") roomId: UUID,
        @Param("from") from: LocalDate,
        @Param("to") to: LocalDate,
    ): BigDecimal?
}
