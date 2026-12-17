
package com.hoakhanh.rental.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("role");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter jwtConverter =
                new JwtAuthenticationConverter();

        jwtConverter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )
                .authorizeHttpRequests(auth -> auth
                        // Trang loi cua Spring phai mo cong khai,
                        // neu khong loi 400/409 se bi che thanh 401.
                        .requestMatchers("/error").permitAll()

                        // React app served by Spring Boot on cloud.
                        // Only page routes and static assets are public;
                        // API rules below still protect the data.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/",
                                "/index.html",
                                "/assets/**",
                                "/favicon.svg",
                                "/brand-icon.png",
                                "/brand-logo.png",
                                "/hero.jpg",
                                "/auth.jpg",
                                "/icons.svg",
                                "/inter.woff",
                                "/lora.woff",
                                "/rooms/*",
                                "/admin",
                                "/admin/**",
                                "/landlord",
                                "/landlord/**",
                                "/statistics",
                                "/favorites",
                                "/contact-requests",
                                "/notifications",
                                "/billing",
                                "/reservations",
                                "/rental-operations",
                                "/messages",
                                "/reviews",
                                "/operating-expenses",
                                "/login",
                                "/register",
                                "/profile"
                        ).permitAll()


                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/landlord/rooms/*/photos/*/file"
                        ).authenticated()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/landlord/rooms/*/photos"
                        ).authenticated()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/landlord/rooms/*/photos"
                        ).authenticated()

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/v1/landlord/rooms/*/photos/*"
                        ).authenticated()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/rooms/*/photos",
                                "/api/v1/rooms/*/amenities",
                                "/api/v1/rooms/*/reviews",
                                "/api/v1/rooms/*/estimate",
                                "/api/v1/amenities",
                                "/uploads/rooms/**"
                        ).permitAll()

                        .requestMatchers(
                                "/api/v1/admin/**"
                        ).authenticated()
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/landlord/rooms/*/status"
                        ).authenticated()

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/v1/landlord/rooms/*"
                        ).authenticated()
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/v1/landlord/rooms/*"
                        ).authenticated()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/hello",
                                "/api/v1/rooms",
                                "/api/v1/rooms/*"
                        ).permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/landlord/rooms"
                        ).authenticated()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/login"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/auth/me"
                        ).authenticated()

                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtConverter
                                )
                        )
                )
                .build();
    }
}
