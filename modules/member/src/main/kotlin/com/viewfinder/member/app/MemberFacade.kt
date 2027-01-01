package com.viewfinder.member.app

import com.viewfinder.member.api.Author
import com.viewfinder.member.api.MemberApi
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
internal class MemberFacade(
    private val getMyInfo: GetMyInfoUseCase,
    private val getAuthor: GetAuthorUseCase,
) : MemberApi {
    @Transactional(readOnly = true)
    fun me(memberId: Long): MyInfo = getMyInfo(memberId)

    @Transactional(readOnly = true)
    override fun author(memberId: Long): Author = getAuthor(memberId)
}
