package com.shelfsense.config;

import com.shelfsense.repository.UserRepository;
import com.shelfsense.service.AuditService;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, AuditService audit, UserRepository users)
            throws Exception {
        String[] managers = {"OWNER", "MANAGER"};
        String[] stock = {"OWNER", "MANAGER", "INVENTORY_STAFF"};
        String[] till = {"OWNER", "MANAGER", "CASHIER"};
        var webDenied = new AccessDeniedHandlerImpl();
        webDenied.setErrorPage("/access-denied");
        var webLogin = new LoginUrlAuthenticationEntryPoint("/login");
        http.authorizeHttpRequests(
                        auth ->
                                auth.dispatcherTypeMatchers(
                                                DispatcherType.ERROR, DispatcherType.FORWARD)
                                        .permitAll()
                                        .requestMatchers(
                                                "/login",
                                                "/register",
                                                "/css/**",
                                                "/js/**",
                                                "/icons.svg",
                                                "/error",
                                                "/access-denied",
                                                "/actuator/health")
                                        .permitAll()
                                        .requestMatchers("/actuator/**")
                                        .denyAll()
                                        .requestMatchers(
                                                "/settings/**",
                                                "/audit/**",
                                                "/swagger-ui.html",
                                                "/swagger-ui/**",
                                                "/v3/api-docs/**")
                                        .hasRole("OWNER")
                                        .requestMatchers(
                                                "/reports/**",
                                                "/suppliers/**",
                                                "/purchases/**",
                                                "/restocking/**",
                                                "/api/v1/charts")
                                        .hasAnyRole(managers)
                                        .requestMatchers(
                                                "/pos",
                                                "/sales/**",
                                                "/api/v1/checkout",
                                                "/api/v1/preview")
                                        .hasAnyRole(till)
                                        .requestMatchers(
                                                HttpMethod.GET,
                                                "/products",
                                                "/products/{id:[0-9]+}")
                                        .hasAnyRole(stock)
                                        .requestMatchers("/products/**", "/categories/**")
                                        .hasAnyRole(managers)
                                        .requestMatchers("/inventory/**", "/expiry/**")
                                        .hasAnyRole(stock)
                                        .requestMatchers(
                                                "/",
                                                "/api/v1/barcode",
                                                "/api/v1/availability",
                                                "/api/v1/csrf")
                                        .authenticated()
                                        .anyRequest()
                                        .denyAll())
                .formLogin(
                        login ->
                                login.loginPage("/login")
                                        .successHandler(
                                                (req, res, auth) -> {
                                                    audit.log(
                                                            auth.getName(),
                                                            "LOGIN",
                                                            "User",
                                                            null,
                                                            "Signed in");
                                                    res.sendRedirect("/");
                                                })
                                        .permitAll())
                .logout(
                        logout ->
                                logout.logoutSuccessUrl("/login?logout")
                                        .deleteCookies("JSESSIONID"))
                .exceptionHandling(
                        ex ->
                                ex.authenticationEntryPoint(
                                                (req, res, error) -> {
                                                    if (req.getRequestURI().startsWith("/api/"))
                                                        apiError(res, 401, "Sign in to continue.");
                                                    else webLogin.commence(req, res, error);
                                                })
                                        .accessDeniedHandler(
                                                (req, res, error) -> {
                                                    if (req.getRequestURI().startsWith("/api/"))
                                                        apiError(
                                                                res,
                                                                403,
                                                                "Check your access and CSRF"
                                                                    + " token.");
                                                    else webDenied.handle(req, res, error);
                                                }));

        // Revoke access on the next request when an owner disables or reassigns an account.
        http.addFilterBefore(
                new OncePerRequestFilter() {
                    @Override
                    protected void doFilterInternal(
                            HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                            throws ServletException, IOException {
                        var auth = SecurityContextHolder.getContext().getAuthentication();
                        if (auth != null
                                && !(auth instanceof AnonymousAuthenticationToken)
                                && !req.getRequestURI().matches("/(css|js)/.*|/icons.svg")) {
                            var account = users.findByEmail(auth.getName());
                            if (account.isEmpty()
                                    || !account.get().active
                                    || auth.getAuthorities().stream()
                                            .noneMatch(
                                                    a ->
                                                            a.getAuthority()
                                                                    .equals(
                                                                            "ROLE_"
                                                                                    + account.get()
                                                                                            .role))) {
                                SecurityContextHolder.clearContext();
                                if (req.getSession(false) != null)
                                    req.getSession(false).invalidate();
                                res.sendRedirect("/login");
                                return;
                            }
                        }
                        chain.doFilter(req, res);
                    }
                },
                AuthorizationFilter.class);
        return http.build();
    }

    private static void apiError(HttpServletResponse response, int status, String detail)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.getWriter().write("{\"status\":" + status + ",\"detail\":\"" + detail + "\"}");
    }
}
