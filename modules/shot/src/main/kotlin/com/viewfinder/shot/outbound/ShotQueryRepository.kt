package com.viewfinder.shot.outbound

import com.querydsl.core.types.Projections
import com.querydsl.core.types.dsl.Expressions
import com.querydsl.jpa.impl.JPAQueryFactory
import com.viewfinder.shot.domain.QShot.shot
import com.viewfinder.shot.domain.Shot
import com.viewfinder.shot.domain.Situation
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
                    shot.situations,
                    shot.shooting.takenDate,
                    shot.shooting.camera,
                ),
            ).from(shot)
            .where(shot.memberId.eq(memberId), shot.location.latitude.isNotNull)
            .fetch()

    // shortcut: 상황은 색인 없이 최신순으로 훑으며 고른다. 드문 상황이 느려지면 GIN 색인을 더한다
    fun findPublicShots(
        beforeId: Long?,
        situation: Situation?,
        limit: Long,
    ): List<Shot> =
        query
            .selectFrom(shot)
            .where(
                shot.isPublic,
                beforeId?.let(shot.id::lt),
                situation?.let { Expressions.booleanTemplate("array_includes({0}, {1})", shot.situations, setOf(it)) },
            ).orderBy(shot.id.desc())
            .limit(limit)
            .fetch()
}
