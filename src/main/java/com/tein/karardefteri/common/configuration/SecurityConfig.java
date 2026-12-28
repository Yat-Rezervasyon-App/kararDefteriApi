package com.tein.karardefteri.common.configuration;

import com.tein.karardefteri.user.repository.UserRepository;
import com.tein.karardefteri.user.service.CustomUserDetailsService;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.DisabledException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.List;

@Configuration
public class SecurityConfig {

    @Value("${app.cors.allowed-origin:}")
    private String allowedOrigin;

    @Bean
    public DaoAuthenticationProvider authenticationProvider(
            CustomUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {
        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        if (allowedOrigin != null && !allowedOrigin.isBlank()) {
            configuration.setAllowedOrigins(List.of(allowedOrigin));
        }
        configuration.setAllowedMethods(
                List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            DaoAuthenticationProvider authenticationProvider,
            UserRepository userRepository
    ) throws Exception {

        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .authenticationProvider(authenticationProvider)
                .addFilterBefore(
                        new ActiveUserSessionFilter(userRepository),
                        UsernamePasswordAuthenticationFilter.class
                )
                .csrf(csrf -> csrf
                        .csrfTokenRepository(
                                CookieCsrfTokenRepository.withHttpOnlyFalse()
                        )
                )
                .authorizeHttpRequests(auth -> auth

                        // Swagger erişim izinleri
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**"
                        ).permitAll()

                        .requestMatchers("/api/auth/csrf").permitAll()
                        .requestMatchers("/login", "/logout").permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/users")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.PATCH, "/api/users/*/active")
                        .hasRole("ADMIN")

                        .requestMatchers("/api/users/me").authenticated()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll()
                )
                .formLogin(form -> form
                        .usernameParameter("email")
                        .successHandler((request, response, authentication) -> {
                            String email = authentication.getName();
                            userRepository.findByEmail(email).ifPresent(user -> {
                                var session = request.getSession(true);
                                session.setAttribute("userId", user.getId());
                                if (user.getRole() != null) {
                                    session.setAttribute("role", user.getRole().name());
                                }
                            });

                            writeJson(
                                    response,
                                    HttpServletResponse.SC_OK,
                                    "{\"message\":\"Giriş başarılı\"}"
                            );
                        })
                        .failureHandler((request, response, exception) -> {
                            if (exception instanceof DisabledException) {
                                writeJson(
                                        response,
                                        HttpServletResponse.SC_UNAUTHORIZED,
                                        """
                                        {
                                            "code": "ACCOUNT_DEACTIVATED",
                                            "message": "Hesabınız pasifleştirildi. Lütfen tekrar giriş yapın.",
                                            "fieldErrors": {}
                                        }
                                        """
                                );
                            } else {
                                writeJson(
                                        response,
                                        HttpServletResponse.SC_UNAUTHORIZED,
                                        """
                                        {
                                            "code": "INVALID_CREDENTIALS",
                                            "message": "E-posta veya şifre hatalı",
                                            "fieldErrors": {}
                                        }
                                        """
                                );
                            }
                        })
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessHandler((request, response, authentication) ->
                                writeJson(
                                        response,
                                        HttpServletResponse.SC_OK,
                                        "{\"message\":\"Çıkış başarılı\"}"
                                )
                        )
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) ->
                                writeJson(
                                        response,
                                        HttpServletResponse.SC_UNAUTHORIZED,
                                        "{\"error\":\"Giriş yapmanız gerekiyor\"}"
                                )
                        )
                        .accessDeniedHandler((request, response, exception) ->
                                writeJson(
                                        response,
                                        HttpServletResponse.SC_FORBIDDEN,
                                        "{\"error\":\"Bu işlem için yetkiniz yok\"}"
                                )
                        )
                );

        return http.build();
    }

    private void writeJson(
            HttpServletResponse response,
            int status,
            String json
    ) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(json);
    }
}