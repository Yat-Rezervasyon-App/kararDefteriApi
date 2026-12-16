
package com.tein.karardefteri.common.configuration;

import com.tein.karardefteri.common.dto.ApiError;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springdoc.core.customizers.OpenApiCustomizer;

import java.util.List;
import java.util.Map;

@Configuration
public class OpenApiConfig {

    private Parameter csrfHeader() {
        return new Parameter()
                .name("X-XSRF-TOKEN")
                .in("header")
                .required(true)
                .description("GET /api/auth/csrf üzerinden alınan CSRF token")
                .schema(new StringSchema());
    }


    @Bean
    public OpenApiCustomizer csrfHeaderCustomizer() {
        return openApi -> {
            if (openApi.getPaths() == null) {
                return;
            }

            // POST /api/users
            PathItem userPath = openApi.getPaths().get("/api/users");
            if (userPath != null && userPath.getPost() != null) {
                userPath.getPost().addParametersItem(csrfHeader());
            }

            // PATCH /api/users/{id}/active
            PathItem activeUserPath =
                    openApi.getPaths().get("/api/users/{id}/active");
            if (activeUserPath != null && activeUserPath.getPatch() != null) {
                activeUserPath.getPatch().addParametersItem(csrfHeader());
            }

            // POST /api/projects
            PathItem projectsPath = openApi.getPaths().get("/api/projects");
            if (projectsPath != null && projectsPath.getPost() != null) {
                projectsPath.getPost().addParametersItem(csrfHeader());
            }

            // PUT /api/projects/{id}
            PathItem projectPath = openApi.getPaths().get("/api/projects/{id}");
            if (projectPath != null && projectPath.getPut() != null) {
                projectPath.getPut().addParametersItem(csrfHeader());
            }

            // PATCH /api/projects/{id}/archive
            PathItem archivePath =
                    openApi.getPaths().get("/api/projects/{id}/archive");
            if (archivePath != null && archivePath.getPatch() != null) {
                archivePath.getPatch().addParametersItem(csrfHeader());
            }
        };
    }


    @Bean
    public OpenAPI kararDefteriOpenAPI() {

        return new OpenAPI()
                .info(new Info()
                        .title("KararDefteri API")
                        .version("1.0.0")
                        .description(
                                "KararDefteri kullanıcı, proje ve kimlik doğrulama API dokümantasyonu."
                        )
                )
                .components(new Components()
                        .addSchemas("ApiError",
                                new Schema<ApiError>()
                                        .type("object")
                                        .addProperty("code",
                                                new Schema<String>().type("string"))
                                        .addProperty("message",
                                                new Schema<String>().type("string"))
                                        .addProperty("fieldErrors",
                                                new Schema<Map>().type("object")
                                                        .additionalProperties(
                                                                new Schema<String>().type("string")
                                                        )
                                        )
                        )
                        .addSecuritySchemes("sessionCookie",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.COOKIE)
                                        .name("JSESSIONID")
                        )
                )
                .paths(new io.swagger.v3.oas.models.Paths()

                        // LOGIN
                        .addPathItem("/login", new PathItem()
                                .post(new Operation()
                                        .tags(List.of("Authentication"))
                                        .summary("Kullanıcı girişi")
                                        .description(
                                                "E-posta ve şifre ile oturum açar."
                                        )
                                        .addParametersItem(csrfHeader())
                                        .requestBody(new RequestBody()
                                                .required(true)
                                                .content(new Content()
                                                        .addMediaType(
                                                                "application/x-www-form-urlencoded",
                                                                new MediaType().schema(
                                                                        new ObjectSchema()
                                                                                .addProperty(
                                                                                        "email",
                                                                                        new StringSchema()
                                                                                )
                                                                                .addProperty(
                                                                                        "password",
                                                                                        new StringSchema()
                                                                                )
                                                                )
                                                        )
                                                )
                                        )
                                        .responses(new ApiResponses()
                                                .addApiResponse("200",
                                                        new ApiResponse()
                                                                .description("Giriş başarılı")
                                                )
                                                .addApiResponse("401",
                                                        new ApiResponse()
                                                                .description("E-posta veya şifre hatalı")
                                                )
                                                .addApiResponse("403",
                                                        new ApiResponse()
                                                                .description("CSRF token geçersiz veya eksik")
                                                )
                                        )
                                )
                        )

                        // LOGOUT
                        .addPathItem("/logout", new PathItem()
                                .post(new Operation()
                                        .tags(List.of("Authentication"))
                                        .summary("Oturumu kapat")
                                        .description(
                                                "Mevcut oturumu kapatır. CSRF token gerektirir."
                                        )
                                        .addParametersItem(csrfHeader())
                                        .responses(new ApiResponses()
                                                .addApiResponse("200",
                                                        new ApiResponse()
                                                                .description("Çıkış başarılı")
                                                )
                                                .addApiResponse("403",
                                                        new ApiResponse()
                                                                .description("CSRF token geçersiz veya eksik")
                                                )
                                        )
                                )
                        )
                );
    }
}
