package com.viewfinder.member.app

import com.viewfinder.member.domain.Role
import com.viewfinder.member.outbound.MemberRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
internal class GetMyInfoUseCase(
    private val members: MemberRepository,
) {
    operator fun invoke(memberId: Long): MyInfo {
        val member = members.findByIdOrNull(memberId) ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED)
        return MyInfo(memberId, member.nickname, member.role)
    }
}

internal data class MyInfo(
    val id: Long,
    val nickname: String?,
    val role: Role,
)
