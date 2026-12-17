package com.viewfinder

import jakarta.servlet.DispatcherType
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain

@Configuration
class SecurityConfig {
    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain =
        http
            .csrf { it.disable() } // 토큰을 쿠키가 아닌 헤더로 받아서 필요 없다
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                // 막으면 400, 404 같은 오류가 모두 401로 바뀐다
                it.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                it.requestMatchers(HttpMethod.POST, "/api/dev/login", "/api/auth/refresh", "/api/auth/logout").permitAll()
                it.anyRequest().authenticated()
            }.oauth2ResourceServer { it.jwt { } }
            .build()
}
