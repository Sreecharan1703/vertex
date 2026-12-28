package com.vertex.vertex.configs;

import com.vertex.vertex.service.CustomOidcUserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CustomOidcUserService customOidcUserService;

    public SecurityConfig(CustomOidcUserService customOidcUserService) {
        this.customOidcUserService = customOidcUserService;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // 1) Public pages & static assets (no login required)
                        .requestMatchers(
                                "/",
                                "/index.html",
                                "/login",
                                "/access-denied",
                                "/error",
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/api/public/**"
                        ).permitAll()

                        // Optional: routes only your whitelisted admin emails can hit
                        .requestMatchers("/admin/**", "/api/admin/**").hasRole("ADMIN")

                        // Everything else (e.g., /api/deploy/**, dashboard) requires login
                        .anyRequest().authenticated()
                )
                .oauth2Login(oauth2 -> oauth2
                        .userInfoEndpoint(userInfo -> userInfo
                                .oidcUserService(customOidcUserService)
                        )
                        .defaultSuccessUrl("/dashboard.html", true)
                        // Where to send the user if their email is rejected
                        .failureUrl("/login?error=unauthorized_email")
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                )
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/api/**", "/logout")
                );

        return http.build();
    }
}
