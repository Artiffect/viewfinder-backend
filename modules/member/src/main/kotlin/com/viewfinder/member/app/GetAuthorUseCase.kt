package com.viewfinder.member.app

import com.viewfinder.member.api.Author
import com.viewfinder.member.outbound.MemberRepository
import org.springframework.stereotype.Service

@Service
internal class GetAuthorUseCase(
    private val members: MemberRepository,
) {
    operator fun invoke(memberId: Long): Author = Author(memberId, members.findById(memberId).orElseThrow().nickname)
}
