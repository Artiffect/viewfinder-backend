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
        OpenApiCustomizer { api ->
            SecurityConfig.NO_TOKEN.forEach { api.paths[it]?.post?.security = emptyList() }
            api.paths["/api/shots"]?.get?.security = emptyList()
        }

    // 로그인하지 않아도 되지만, 로그인하면 내 기록인지 알려 준다
    @Bean
    fun optionalTokenApis(): OpenApiCustomizer =
        OpenApiCustomizer { api ->
            api.paths["/api/shots/{id}"]?.get?.security =
                listOf(SecurityRequirement(), SecurityRequirement().addList("accessToken"))
        }

    // springdoc은 비어 있을 수 있는 enum의 허용값에 null을 넣지 않는다
    @Bean
    fun nullableEnums(): OpenApiCustomizer =
        OpenApiCustomizer { api ->
            api.components.schemas.values
                .flatMap { it.properties.orEmpty().values }
                .filter { "null" in it.types.orEmpty() && it.enum != null && null !in it.enum }
                .forEach { it.addEnumItemObject(null) }
        }
}
