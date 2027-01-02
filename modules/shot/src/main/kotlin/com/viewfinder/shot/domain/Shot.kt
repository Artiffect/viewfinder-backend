package com.viewfinder.shot.domain

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import jakarta.persistence.Embedded
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.EmbeddedColumnNaming
import java.time.Instant

@Entity
@Table(schema = "shot")
internal class Shot(
    val memberId: Long,
    val imageId: Long,
    beforeImageId: Long? = null,
    content: String? = null,
    isPublic: Boolean = false,
    situations: Set<Situation> = emptySet(),
    shooting: ShootingInfo? = null,
    location: Location? = null,
    unedited: Boolean = false,
    edit: EditInfo? = null,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set

    var beforeImageId: Long? = beforeImageId
        protected set
    var content: String? = content
        protected set
    var isPublic: Boolean = isPublic
        protected set

    @Enumerated(EnumType.STRING)
    var situations: Set<Situation> = situations
        protected set

    @Embedded
    var shooting: ShootingInfo? = shooting
        protected set

    @Embedded
    var location: Location? = location
        protected set
    var unedited: Boolean = unedited
        protected set

    @Embedded
    @EmbeddedColumnNaming("edit_%s")
    var edit: EditInfo? = edit
        protected set

    val createdAt: Instant = Instant.now()
    var updatedAt: Instant = createdAt
        protected set

    init {
        check()
    }

    // 올린 사진은 바꿀 수 없어서 imageId를 받지 않는다
    fun change(
        beforeImageId: Long?,
        content: String?,
        isPublic: Boolean,
        situations: Set<Situation>,
        shooting: ShootingInfo?,
        location: Location?,
        unedited: Boolean,
        edit: EditInfo?,
    ) {
        this.beforeImageId = beforeImageId
        this.content = content
        this.isPublic = isPublic
        this.situations = situations
        this.shooting = shooting
        this.location = location
        this.unedited = unedited
        this.edit = edit
        updatedAt = Instant.now()
        check()
    }

    private fun check() {
        checkText(content, 1000)
        shooting?.check()
        location?.check()
        edit?.check()
        if (unedited && edit != null) throw AppException(ErrorCode.SHOT_UNEDITED_WITH_EDIT)
    }
}
