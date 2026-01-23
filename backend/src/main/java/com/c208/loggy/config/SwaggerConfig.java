package com.c208.loggy.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info= @Info(title="Loggy API 명세서",description = "Loggy 서비스의 API명세서입니다.",version="v1"))
public class SwaggerConfig {


}
