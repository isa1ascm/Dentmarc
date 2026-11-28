package com.example.Dentmarc.api;

import com.example.Dentmarc.models.enums.Rol;
import com.example.Dentmarc.models.Usuario;
import com.example.Dentmarc.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    public static final String JWT_ERROR_ATTRIBUTE = "dentmarc.jwt.error";

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UsuarioRepository usuarioRepository) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                Claims claims = jwtService.parseToken(authorization.substring(7));
                String email = claims.getSubject();
                Usuario usuario = email == null ? null : usuarioRepository.findByEmail(email).orElse(null);
                if (usuario == null || usuario.getRol() != Rol.USUARIO) {
                    throw new JwtException("Usuario no válido para este token");
                }
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(usuario.getEmail(), null,
                                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name()))));
            } catch (JwtException | IllegalArgumentException exception) {
                SecurityContextHolder.clearContext();
                request.setAttribute(JWT_ERROR_ATTRIBUTE, "El token JWT no es válido o ha expirado.");
            }
        }
        filterChain.doFilter(request, response);
    }
}