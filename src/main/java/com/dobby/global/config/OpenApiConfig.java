package com.dobby.global.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI 오른쪽 위 [Authorize] 버튼에 Access Token 을 넣으면
 * 이후 모든 API 호출에 Authorization: Bearer 헤더가 붙는다.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Dobby API", description = "청년 1인 가구와 집주인을 위한 임대차 관리 플랫폼", version = "v1"),
        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
