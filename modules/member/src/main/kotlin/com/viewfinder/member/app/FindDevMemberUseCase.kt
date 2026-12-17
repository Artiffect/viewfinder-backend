package com.viewfinder.member.app

import com.viewfinder.member.domain.Member
import com.viewfinder.member.domain.Role
import com.viewfinder.member.outbound.MemberRepository
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty
import org.springframework.stereotype.Service

@Service
@ConditionalOnBooleanProperty("viewfinder.dev")
internal class FindDevMemberUseCase(
    private val members: MemberRepository,
) {
    // shortcut: 닉네임으로 찾는다. 닉네임을 바꿀 수 있게 되면(프로필 이슈) 다른 방법으로 바꾼다
    operator fun invoke(account: DevAccount): Long {
        val member =
            account.nickname?.let { members.findFirstByNicknameOrderById(it) }
                ?: members.save(Member(account.nickname, account.role))
        return member.id!!
    }
}

internal enum class DevAccount(
    val nickname: String?,
    val role: Role,
) {
    A("일반 A", Role.USER),
    B("일반 B", Role.USER),
    NEW(null, Role.USER),
    ADMIN("관리자", Role.ADMIN),
}
