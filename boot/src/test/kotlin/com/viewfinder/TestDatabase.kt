package com.viewfinder

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.testcontainers.postgresql.PostgreSQLContainer

@TestConfiguration
class TestDatabase {
    @Bean
    @ServiceConnection
    fun postgres() = PostgreSQLContainer("postgres:18")
}
