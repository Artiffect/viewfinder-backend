package com.viewfinder.member.domain

import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.UuidGenerator
import java.util.UUID

@Entity
@Table(schema = "member")
internal class Member(
    var nickname: String?, // 가입하고 프로필을 정하기 전에는 없다
    @Enumerated(EnumType.STRING)
    val role: Role = Role.USER,
) {
    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    var id: UUID? = null
        protected set
}

internal enum class Role { USER, ADMIN }
