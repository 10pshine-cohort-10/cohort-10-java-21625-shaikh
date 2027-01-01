package com.tenpearls.contactmanagement.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Decides who may call what. Register, login and the health check are public;
 * every other URL needs a valid JWT. Security errors are handed to our
 * GlobalExceptionHandler so they come back in the same JSON shape as every other error.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /** Sent with a 401 when the request had no token at all. */
    private static final String BEARER_CHALLENGE = "Bearer";

    /** Sent with a 401 when a token was sent but refused. Deliberately generic: no reason is given. */
    private static final String BEARER_INVALID_TOKEN_CHALLENGE = "Bearer error=\"invalid_token\"";

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver) throws Exception {

        // A 401 carries the standard "WWW-Authenticate" header (RFC 6750), and then the
        // @RestControllerAdvice writes the JSON body.
        AuthenticationEntryPoint entryPoint = (request, response, ex) -> {
            String challenge = (ex instanceof OAuth2AuthenticationException)
                    ? BEARER_INVALID_TOKEN_CHALLENGE
                    : BEARER_CHALLENGE;
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, challenge);
            exceptionResolver.resolveException(request, response, null, ex);
        };
        AccessDeniedHandler accessDeniedHandler =
                (request, response, ex) -> exceptionResolver.resolveException(request, response, null, ex);

        // CSRF protection is switched off on purpose. A CSRF attack only works when the browser
        // sends the login by itself (a cookie or a session). This API has neither: it is stateless
        // (no session), there is no cookie or form login, and the JWT is sent by our own code in
        // the Authorization header, which another website cannot make the browser add.
        http
                .csrf(AbstractHttpConfigurer::disable) // NOSONAR: stateless JWT in a header, see the comment above
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**", "/api/health").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(accessDeniedHandler));

        return http.build();
    }
}