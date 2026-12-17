package com.viewfinder

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer

@Testcontainers
@SpringBootTest(properties = ["viewfinder.dev=true"])
class DatabaseTest {
    @Test
    fun `Flyway로 만든 테이블이 엔티티와 맞는다`() {
        // 다르면 ddl-auto: validate 때문에 서버가 켜지지 않는다
    }

    companion object {
        @Container
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:18")
    }
}
