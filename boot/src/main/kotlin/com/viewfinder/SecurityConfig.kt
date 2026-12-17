package com.viewfinder

import jakarta.servlet.DispatcherType
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.web.servlet.HandlerExceptionResolver

@Configuration
class SecurityConfig {
    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        @Qualifier("handlerExceptionResolver") errors: HandlerExceptionResolver,
    ): SecurityFilterChain =
        http
            .csrf { it.disable() } // 토큰을 쿠키가 아닌 헤더로 받아서 필요 없다
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests {
                // 막으면 400, 404 같은 오류가 모두 401로 바뀐다
                it.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                it.requestMatchers(HttpMethod.POST, "/api/dev/login", "/api/auth/refresh", "/api/auth/logout").permitAll()
                it.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                it.anyRequest().authenticated()
            }.oauth2ResourceServer {
                it.jwt { }
                // 여기서 막힌 요청도 ErrorHandler가 같은 모양으로 답하게 한다
                it.authenticationEntryPoint { request, response, e -> errors.resolveException(request, response, null, e) }
            }.build()
}
