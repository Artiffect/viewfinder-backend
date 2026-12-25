package com.viewfinder.shot.outbound

import com.viewfinder.shot.domain.Shot
import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant

internal interface ShotRepository : JpaRepository<Shot, Long> {
    fun countByMemberIdAndCreatedAtGreaterThanEqual(
        memberId: Long,
        from: Instant,
    ): Long
}
