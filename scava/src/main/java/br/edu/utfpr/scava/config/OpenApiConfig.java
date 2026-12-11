package br.edu.utfpr.scava.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI scavaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("SCAV API")
                        .description("API do Sistema de Controle de Acesso Veicular por Leitura Automática de Placas (SCAV).")
                        .version("1.0.0"));
    }
}
