package com.viewfinder.common.image

import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(schema = "common")
internal class Image(
    val memberId: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    val fileName: String = UUID.randomUUID().toString()
    val createdAt: Instant = Instant.now()
    var usedAt: Instant? = null // 기록에 쓰이기 전에는 없다
        protected set

    val zoomFile get() = "$fileName/zoom.jpg"
    val viewFile get() = "$fileName/view.jpg"
    val thumbnailFile get() = "$fileName/thumbnail.jpg"
    val files get() = listOf(zoomFile, viewFile, thumbnailFile)
}
