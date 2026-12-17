package com.viewfinder.member.app

import com.viewfinder.common.AppException
import com.viewfinder.common.ErrorCode
import com.viewfinder.member.domain.Role
import com.viewfinder.member.outbound.MemberRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service

@Service
internal class GetMyInfoUseCase(
    private val members: MemberRepository,
) {
    operator fun invoke(memberId: Long): MyInfo {
        val member = members.findByIdOrNull(memberId) ?: throw AppException(ErrorCode.LOGIN_REQUIRED)
        return MyInfo(memberId, member.nickname, member.role)
    }
}

internal data class MyInfo(
    val id: Long,
    val nickname: String?,
    val role: Role,
)
