package com.viewfinder.member.domain

import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(schema = "member")
internal class Member(
    var nickname: String?, // 가입하고 프로필을 정하기 전에는 없다
    @Enumerated(EnumType.STRING)
    val role: Role = Role.USER,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null
        protected set
}

internal enum class Role { USER, ADMIN }
