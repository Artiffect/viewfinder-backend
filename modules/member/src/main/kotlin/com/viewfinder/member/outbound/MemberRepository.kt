package com.viewfinder.member.outbound

import com.viewfinder.member.domain.Member
import org.springframework.data.jpa.repository.JpaRepository

internal interface MemberRepository : JpaRepository<Member, Long> {
    fun findFirstByNicknameOrderById(nickname: String): Member?
}
