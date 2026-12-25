package com.viewfinder.common.image

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.Instant

internal interface ImageRepository : JpaRepository<Image, Long> {
    fun countByMemberIdAndCreatedAtGreaterThanEqual(
        memberId: Long,
        from: Instant,
    ): Long

    fun findByUsedAtIsNullAndCreatedAtBefore(time: Instant): List<Image>

    @Query("select coalesce(sum(i.sizeBytes), 0) from Image i")
    fun totalSize(): Long
}
