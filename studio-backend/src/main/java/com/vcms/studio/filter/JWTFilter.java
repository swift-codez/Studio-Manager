package com.vcms.studio.filter;

import com.vcms.studio.security.CustomUserDetailsService;
import com.vcms.studio.security.JWTService;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class JWTFilter extends OncePerRequestFilter {

    private final JWTService                jwtService;
    private final CustomUserDetailsService  userDetailsService;

    public JWTFilter(JWTService jwtService,
                     CustomUserDetailsService userDetailsService) {
        this.jwtService        = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token  = authHeader.substring(7);
        String role   = null;
        String actorId = null;

        try {
            role    = jwtService.extractRole(token);
            actorId = jwtService.extractActorId(token);
        } catch (ExpiredJwtException e) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Token expired");
            return;
        } catch (Exception e) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid token");
            return;
        }

        if (actorId != null && SecurityContextHolder.getContext().getAuthentication() == null) {

            UserDetails userDetails;

            try {
                if ("PHOTOGRAPHER".equals(role)) {
                    userDetails = userDetailsService.loadPhotographerById(UUID.fromString(actorId));
                } else if ("GUEST".equals(role)) {
                    userDetails = userDetailsService.loadGuestById(UUID.fromString(actorId));
                } else {
                    // Unknown role (e.g. signup token accidentally used on a protected endpoint)
                    sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Invalid token role");
                    return;
                }
            } catch (Exception e) {
                sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Actor not found");
                return;
            }

            if (!jwtService.isTokenExpired(token)) {
                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(
                                userDetails, null, userDetails.getAuthorities());
                authToken.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }

        filterChain.doFilter(request, response);
    }

    private void sendError(HttpServletResponse response, int status, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\": \"" + message + "\"}");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Always skip CORS preflights
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;

        String path = request.getServletPath();
        return path.startsWith("/api/auth/")
                || path.startsWith("/api/public")
                || path.startsWith("/public")
                || path.startsWith("/api/drive/connect")
                || path.startsWith("/api/drive/status")
                || path.startsWith("/api/drive/callback");
    }
}
