package com.viewfinder

import io.swagger.v3.oas.models.Components
import io.swagger.v3.oas.models.OpenAPI
import io.swagger.v3.oas.models.info.Info
import io.swagger.v3.oas.models.security.SecurityRequirement
import io.swagger.v3.oas.models.security.SecurityScheme
import io.swagger.v3.oas.models.servers.Server
import org.springdoc.core.customizers.OpenApiCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OpenApiConfig {
    @Bean
    fun openApi(): OpenAPI {
        val accessToken = SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
        return OpenAPI()
            .info(Info().title("ViewFinder API").version("v1"))
            .servers(listOf(Server().url("/")))
            .components(Components().addSecuritySchemes("accessToken", accessToken))
            .addSecurityItem(SecurityRequirement().addList("accessToken"))
    }

    @Bean
    fun noTokenApis(): OpenApiCustomizer =
        OpenApiCustomizer { api -> SecurityConfig.NO_TOKEN.forEach { api.paths[it]?.post?.security = emptyList() } }
}
