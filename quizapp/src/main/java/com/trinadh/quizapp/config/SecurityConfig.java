package com.trinadh.quizapp.config;

import com.trinadh.quizapp.dao.MembershipDao;
import com.trinadh.quizapp.dao.OrganizationDao;
import com.trinadh.quizapp.dao.UserDao;
import com.trinadh.quizapp.security.RateLimitFilter;
import com.trinadh.quizapp.security.JwtAuthFilter;
import com.trinadh.quizapp.security.JwtService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.Arrays;

@Configuration
@EnableMethodSecurity   // turns on @PreAuthorize in the controllers
public class SecurityConfig {

    // Allowed frontend origins (comma separated), configured in application.properties
    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    @Value("${app.rate-limit.register-per-hour:10}")
    private int registerPerHour;

    @Value("${app.rate-limit.login-per-5-minutes:30}")
    private int loginPerFiveMinutes;

    // Password encryption using BCrypt
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // CORS Configuration
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        // Allow React frontend
        configuration.setAllowedOrigins(
                Arrays.stream(allowedOrigins.split(","))
                        .map(String::trim)
                        .filter(origin -> !origin.isEmpty())
                        .toList()
        );

        // Allow HTTP methods
        configuration.setAllowedMethods(
                Arrays.asList("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );

        // Allow request headers
        configuration.setAllowedHeaders(
                Arrays.asList("*")
        );

        // Credentials (cookies) are not required, the JWT is sent in the Authorization header
        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    // Spring Security Configuration
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtService jwtService,
            UserDao userDao,
            MembershipDao membershipDao,
            OrganizationDao organizationDao) throws Exception {

        http
                .cors(cors ->
                        cors.configurationSource(corsConfigurationSource())
                )
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, e) -> {
                            Object reason = request.getAttribute(JwtAuthFilter.ERROR_ATTRIBUTE);
                            String code = reason == null ? "UNAUTHENTICATED" : reason.toString();
                            String message;
                            switch (code) {
                                case "TOKEN_EXPIRED":
                                    message = "Your session has expired. Please log in again.";
                                    break;
                                case "TOKEN_INVALID":
                                    message = "Your login token is not valid. Please log in again.";
                                    break;
                                case "ACCOUNT_DISABLED":
                                    message = "Your account or organization is no longer active.";
                                    break;
                                default:
                                    message = "Please log in to continue";
                            }
                            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, message, code);
                        })
                        .accessDeniedHandler((request, response, e) ->
                                writeError(response, HttpServletResponse.SC_FORBIDDEN,
                                        "You do not have permission to do this", "FORBIDDEN"))
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Public: login, token refresh/logout and organization registration
                        .requestMatchers("/Auth/login", "/Auth/refresh", "/Auth/logout",
                                "/Auth/register-organization", "/Auth/register-teacher", "/Auth/register-student",
                                "/Auth/register-tutor", "/error").permitAll()
                        // Coarse role rules. Fine-grained rules are @PreAuthorize annotations on the controllers.
                        .requestMatchers("/SuperAdmin/**").hasRole("SUPER_ADMIN")
                        .requestMatchers("/Admin/**").hasAnyRole("ADMIN", "TUTOR")
                        // Everything else needs a valid login token
                        .anyRequest().authenticated()
                )
                .addFilterBefore(
                        new RateLimitFilter(registerPerHour, loginPerFiveMinutes),
                        UsernamePasswordAuthenticationFilter.class
                )
                .addFilterBefore(
                        new JwtAuthFilter(jwtService, userDao, membershipDao, organizationDao),
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    private void writeError(HttpServletResponse response, int status, String message, String code) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"message\":\"" + message + "\",\"code\":\"" + code + "\"}");
    }
}
