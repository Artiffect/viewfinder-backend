package com.viewfinder.shot.outbound

import com.viewfinder.shot.domain.Shot
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import java.time.Instant

internal interface ShotRepository : JpaRepository<Shot, Long> {
    fun countByMemberIdAndCreatedAtGreaterThanEqual(
        memberId: Long,
        from: Instant,
    ): Long

    fun findByIdAndMemberId(
        id: Long,
        memberId: Long,
    ): Shot?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findWithLockByIdAndMemberId(
        id: Long,
        memberId: Long,
    ): Shot?
}
