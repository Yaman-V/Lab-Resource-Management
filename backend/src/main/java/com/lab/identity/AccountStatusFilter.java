package com.lab.identity;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.common.GlobalExceptionHandler.ApiError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * A session keeps the account as it was at login. This ends the session as soon as the account
 * is blocked, deleted or given another role, instead of when the session times out.
 * Runs right after Spring Security's filters (see AccountStatusFilterConfig), so the logged-in user is known.
 */
class AccountStatusFilter extends OncePerRequestFilter {
    private final UserRepository users;
    private final ObjectMapper objectMapper;

    AccountStatusFilter(UserRepository users, ObjectMapper objectMapper) {
        this.users = users;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken
                || matchesStoredAccount(authentication)) {
            chain.doFilter(request, response);
            return;
        }
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        if (!request.getRequestURI().startsWith("/api/")) {
            response.sendRedirect("/login");
            return;
        }
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new ApiError("SESSION_ENDED",
                "Your account was blocked, deleted or changed. Please log in again", List.of()));
    }

    private boolean matchesStoredAccount(Authentication authentication) {
        return users.findByEmail(authentication.getName())
                .filter(user -> !user.isDeleted() && user.getStatus() == UserStatus.ACTIVE)
                .filter(user -> authentication.getAuthorities()
                        .contains(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())))
                .isPresent();
    }
}
