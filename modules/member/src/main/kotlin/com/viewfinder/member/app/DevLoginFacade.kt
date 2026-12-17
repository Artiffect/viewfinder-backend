package com.viewfinder.member.app

import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@ConditionalOnBooleanProperty("viewfinder.dev")
internal class DevLoginFacade(
    private val findDevMember: FindDevMemberUseCase,
    private val accessTokens: AccessTokenSupport,
) {
    @Transactional
    fun login(account: DevAccount): String = accessTokens.issue(findDevMember(account))
}
