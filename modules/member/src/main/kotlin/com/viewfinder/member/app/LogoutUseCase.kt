package com.viewfinder.member.app

import com.viewfinder.member.domain.RefreshToken
import com.viewfinder.member.outbound.LoginStore
import org.springframework.stereotype.Service

@Service
internal class LogoutUseCase(
    private val logins: LoginStore,
) {
    operator fun invoke(refreshToken: String) {
        RefreshToken.parse(refreshToken)?.let(logins::delete)
    }
}
