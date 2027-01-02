package com.viewfinder.member.api

/** 다른 모듈이 회원 정보를 물어볼 때 부른다 */
interface MemberApi {
    fun authors(memberIds: Set<Long>): Map<Long, Author>

    fun author(memberId: Long): Author = authors(setOf(memberId)).getValue(memberId)
}

class Author(
    val id: Long,
    val nickname: String?,
)
