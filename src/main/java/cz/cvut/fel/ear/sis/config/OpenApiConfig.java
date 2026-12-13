package cz.cvut.fel.ear.sis.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger UI is at /swagger-ui.html; its "Authorize" button takes the same login as the API. */
@Configuration
public class OpenApiConfig {

    private static final String BASIC_AUTH = "basicAuth";

    @Bean
    public OpenAPI sisOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("School Information System")
                        .version("0.1.0")
                        .description("""
                                Teachers create courses and allocate rooms; students enroll until the room is full.
                                Errors: 400 invalid input, 401 not logged in, 403 not allowed, 404 not found, \
                                409 rule or uniqueness violation."""))
                .components(new Components().addSecuritySchemes(BASIC_AUTH,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")))
                .addSecurityItem(new SecurityRequirement().addList(BASIC_AUTH));
    }
}
