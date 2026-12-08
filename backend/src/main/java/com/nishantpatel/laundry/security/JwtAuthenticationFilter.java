package com.nishantpatel.laundry.security;

import com.nishantpatel.laundry.repo.UserAccountRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserAccountRepository users;

    public JwtAuthenticationFilter(JwtService jwtService, UserAccountRepository users) {
        this.jwtService = jwtService;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String authorizationHeader = request.getHeader("Authorization");
        boolean hasBearerToken = authorizationHeader != null
                && authorizationHeader.startsWith(BEARER_PREFIX);
        boolean isUnauthenticated =
                SecurityContextHolder.getContext().getAuthentication() == null;

        if (hasBearerToken && isUnauthenticated) {
            authenticate(authorizationHeader.substring(BEARER_PREFIX.length()));
        }

        chain.doFilter(request, response);
    }

    private void authenticate(String token) {
        try {
            String email = jwtService.subject(token);
            users.findByEmailIgnoreCase(email)
                    .filter(user -> user.isActive())
                    .ifPresent(user -> {
                        var authentication = new UsernamePasswordAuthenticationToken(
                                user.getEmail(),
                                null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())));
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    });
        } catch (RuntimeException ignored) {
            // Invalid or expired tokens are left unauthenticated.
        }
    }
}
