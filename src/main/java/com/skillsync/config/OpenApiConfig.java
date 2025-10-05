package com.skillsync.config;

import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.OpenAPI;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI skillSyncOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("SkillSync API")
                        .version("1.0.0")
                        .description("REST API for SkillSync — progress, activities and users.")
                        .contact(new Contact().name("SkillSync Team").email("devteam@example.com"))
                );
    }
}
