package com.lab.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.OrRequestMatcher;

/** Shared file: change only through a PR approved by the team (review). */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // known simplification, see docs/CONTEXT.md
                .authorizeHttpRequests(a -> a
                        // the URL was already checked; this lets the server render the JSP or error page behind it
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers("/api/auth/login", "/api/auth/register").permitAll()
                        .requestMatchers("/login", "/register", "/resources", "/resources/**", "/css/**", "/js/**").permitAll()
                        .requestMatchers("/api/admin/**", "/admin/**").hasRole("SYSTEM_ADMIN")
                        .requestMatchers("/api/lab/**", "/lab/**").hasAnyRole("LAB_ADMIN", "SYSTEM_ADMIN")
                        .anyRequest().authenticated())
                .formLogin(f -> f
                        .loginProcessingUrl("/api/auth/login")
                        .usernameParameter("email")
                        .successHandler((req, res, auth) -> res.setStatus(HttpStatus.OK.value()))
                        .failureHandler((req, res, ex) -> res.setStatus(HttpStatus.UNAUTHORIZED.value())))
                .logout(l -> l
                        .logoutRequestMatcher(new OrRequestMatcher(
                                request -> "POST".equals(request.getMethod())
                                        && request.getRequestURI().equals(request.getContextPath() + "/logout"),
                                request -> "POST".equals(request.getMethod())
                                        && request.getRequestURI().equals(request.getContextPath() + "/api/auth/logout")))
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((req, res, auth) -> {
                            if (req.getRequestURI().equals(req.getContextPath() + "/logout")) {
                                res.sendRedirect("/login");
                            } else {
                                res.setStatus(HttpStatus.OK.value());
                            }
                        }))
                .exceptionHandling(e -> e.authenticationEntryPoint((request, response, ex) -> {
                    if (request.getRequestURI().startsWith("/api/")) {
                        response.setStatus(HttpStatus.UNAUTHORIZED.value()); // 401
                    } else {
                        response.sendRedirect("/login"); // pages send logged-out users to the login page
                    }
                }));
        return http.build();
    }
}
