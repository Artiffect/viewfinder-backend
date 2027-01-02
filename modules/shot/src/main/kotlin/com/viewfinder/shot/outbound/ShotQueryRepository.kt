package com.viewfinder.shot.outbound

import com.querydsl.core.types.Projections
import com.querydsl.jpa.impl.JPAQueryFactory
import com.viewfinder.shot.domain.QShot.shot
import jakarta.persistence.EntityManager
import org.springframework.stereotype.Repository

@Repository
internal class ShotQueryRepository(
    em: EntityManager,
) {
    private val query = JPAQueryFactory(em)

    fun findMapShots(memberId: Long): List<MapShot> =
        query
            .select(
                Projections.constructor(
                    MapShot::class.java,
                    shot.id,
                    shot.location.latitude,
                    shot.location.longitude,
                    shot.isPublic,
                    shot.shooting.focalLength,
                    shot.shooting.focalLength35mm,
                    shot.shooting.aperture,
                    shot.shooting.situation,
                    shot.shooting.takenDate,
                    shot.shooting.camera,
                ),
            ).from(shot)
            .where(shot.memberId.eq(memberId), shot.location.latitude.isNotNull)
            .fetch()
}
