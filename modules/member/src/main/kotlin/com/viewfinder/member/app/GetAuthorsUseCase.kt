package com.viewfinder.member.app

import com.viewfinder.member.api.Author
import com.viewfinder.member.outbound.MemberRepository
import org.springframework.stereotype.Service

@Service
internal class GetAuthorsUseCase(
    private val members: MemberRepository,
) {
    operator fun invoke(memberIds: Set<Long>): Map<Long, Author> =
        members.findAllById(memberIds).associate { it.id!! to Author(it.id!!, it.nickname) }
}
