package com.viewfinder

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.modulith.core.ApplicationModules

class ModuleBoundaryTest {
    private val modules = ApplicationModules.of(ViewfinderApplication::class.java)

    @Test
    fun `모듈은 다른 모듈의 api만 쓴다`() {
        assertThat(
            modules.map { it.identifier.toString() },
        ).containsExactlyInAnyOrder("common", "member", "shot", "community", "notification")
        modules.verify()
    }
}
