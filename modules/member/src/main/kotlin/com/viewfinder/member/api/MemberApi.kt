package com.viewfinder.member.api

/** 다른 모듈이 회원 정보를 물어볼 때 부른다 */
interface MemberApi {
    fun author(memberId: Long): Author
}

class Author(
    val id: Long,
    val nickname: String?,
)
