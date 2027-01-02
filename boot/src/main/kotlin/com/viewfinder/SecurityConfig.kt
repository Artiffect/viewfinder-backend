package com.viewfinder

import jakarta.servlet.DispatcherType
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver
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
                it.requestMatchers(HttpMethod.POST, *NO_TOKEN).permitAll()
                // 피드와 번호로 여는 상세만 연다. 피드는 공개 기록만 찾고, 비공개 기록은 ShotSupport가 막는다
                it.requestMatchers(HttpMethod.GET, "/api/shots", "/api/shots/{id:[0-9]+}").permitAll()
                it.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                it.anyRequest().authenticated()
            }.oauth2ResourceServer {
                it.jwt { }
                // 만료된 접근 토큰이 같이 와도 재발급과 로그아웃은 되어야 한다
                it.bearerTokenResolver { request -> if (request.requestURI in NO_TOKEN) null else bearerToken.resolve(request) }
                // 여기서 막힌 요청도 ErrorHandler가 같은 모양으로 답하게 한다
                it.authenticationEntryPoint { request, response, e -> errors.resolveException(request, response, null, e) }
            }.build()

    companion object {
        val NO_TOKEN = arrayOf("/api/dev/login", "/api/auth/refresh", "/api/auth/logout")
        private val bearerToken = DefaultBearerTokenResolver()
    }
}
