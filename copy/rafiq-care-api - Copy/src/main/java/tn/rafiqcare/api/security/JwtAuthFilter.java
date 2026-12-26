package tn.rafiqcare.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Lit l'en-tête "Authorization: Bearer <jeton>". Si le jeton est valide, l'identité est placée
 * dans le contexte de sécurité ; sinon la requête continue sans identité et sera refusée (401)
 * si elle vise une route protégée.
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    private static void setAuth(Object principal, String authority) {
        var auth = new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(authority)));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            var user = jwtService.verify(token);
            if (user.isPresent()) {
                setAuth(user.get(), "ROLE_" + user.get().role());
            } else {
                // Jeton du personnel : autorité ROLE_STAFF (routes /api/staff/** seulement).
                jwtService.verifyStaff(token).ifPresent(staff -> setAuth(staff, "ROLE_STAFF"));
            }
        }
        chain.doFilter(request, response);
    }
}
