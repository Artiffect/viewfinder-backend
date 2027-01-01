package com.viewfinder.shot.outbound

import com.viewfinder.shot.domain.Shot
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import java.time.Instant

internal interface ShotRepository : JpaRepository<Shot, Long> {
    // 저장이 끝날 때까지 같은 회원의 다음 저장을 기다리게 한다
    @Query("select 1 from pg_advisory_xact_lock(:memberId)", nativeQuery = true)
    fun lockSaving(memberId: Long): Int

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
