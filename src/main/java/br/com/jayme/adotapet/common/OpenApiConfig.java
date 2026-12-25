package br.com.jayme.adotapet.common;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Adota Pet API")
                        .description("API de adoção de pets. As listagens devolvem no máximo 50 itens por página.")
                        .version("v1"))
                .components(new Components()
                        .schemas(ModelConverters.getInstance(true).readAll(ErrorResponse.class)));
    }

    @Bean
    public OperationCustomizer errorResponsesCustomizer() {
        return (operation, handlerMethod) -> {
            ApiResponses responses = operation.getResponses();

            responses.computeIfAbsent("400",
                    code -> new ApiResponse().description("Requisição inválida."));

            if (hasPathParameter(operation)) {
                responses.computeIfAbsent("404",
                        code -> new ApiResponse().description("Recurso não encontrado."));
            }

            responses.forEach((code, response) -> {
                if (code.startsWith("4")) {
                    response.content(errorContent());
                }
            });

            return operation;
        };
    }

    private static boolean hasPathParameter(Operation operation) {
        return operation.getParameters() != null
                && operation.getParameters().stream()
                .anyMatch(parameter -> "path".equals(parameter.getIn()));
    }

    private static Content errorContent() {
        return new Content().addMediaType(
                "application/problem+json",
                new MediaType().schema(new Schema<>().$ref("#/components/schemas/ErrorResponse")));
    }

    public record ErrorResponse(
            String title,
            Integer status,
            String detail,
            List<GlobalExceptionHandler.InvalidField> errors
    ) {
    }

}
