package com.viewfinder.member.app

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
internal class MemberFacade(
    private val getMyInfo: GetMyInfoUseCase,
) {
    @Transactional(readOnly = true)
    fun me(memberId: Long): MyInfo = getMyInfo(memberId)
}
