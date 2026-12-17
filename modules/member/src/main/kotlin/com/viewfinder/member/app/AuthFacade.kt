package com.viewfinder.member.app

import org.springframework.stereotype.Service

@Service
internal class AuthFacade(
    private val refreshTokens: RefreshUseCase,
    private val endLogin: LogoutUseCase,
) {
    fun refresh(refreshToken: String): Tokens = refreshTokens(refreshToken)

    fun logout(refreshToken: String) = endLogin(refreshToken)
}
