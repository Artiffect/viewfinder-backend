package com.viewfinder.member.app

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

// 로그인할 때 처음 만들면, 동시에 온 요청이 같은 계정의 회원을 여러 명 만든다
@Component
@Profile("dev", "test")
internal class DevInitData(
    private val findDevMember: FindDevMemberUseCase,
) : ApplicationRunner {
    override fun run(args: ApplicationArguments) {
        listOf(DevAccount.A, DevAccount.B, DevAccount.ADMIN).forEach { findDevMember(it) }
    }
}
