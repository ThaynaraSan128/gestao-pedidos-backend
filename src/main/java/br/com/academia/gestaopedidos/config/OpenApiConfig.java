package br.com.academia.gestaopedidos.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI gestaoPedidosOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("API Gestão de Pedidos")
                .description("API REST para gestão de clientes, categorias, produtos e pedidos.")
                .version("1.0.0"));
    }
}
