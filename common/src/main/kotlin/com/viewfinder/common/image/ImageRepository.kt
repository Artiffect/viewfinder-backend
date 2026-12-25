package com.viewfinder.common.image

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import java.time.Instant

internal interface ImageRepository : JpaRepository<Image, Long> {
    fun countByMemberIdAndCreatedAtGreaterThanEqual(
        memberId: Long,
        from: Instant,
    ): Long

    @Query("select i.id from Image i where i.createdAt < :time and (i.usedAt is null or i.deletedAt is not null)")
    fun findUnusedIds(time: Instant): List<Long>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findWithLockById(id: Long): Image?

    @Query("select coalesce(sum(i.sizeBytes), 0) from Image i")
    fun totalSize(): Long
}
