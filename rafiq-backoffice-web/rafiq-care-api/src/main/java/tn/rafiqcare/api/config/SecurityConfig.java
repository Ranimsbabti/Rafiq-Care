package tn.rafiqcare.api.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tn.rafiqcare.api.security.JwtAuthFilter;
import tn.rafiqcare.api.security.JwtService;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService) throws Exception {
        http
            // API sans cookies ni session : le jeton JWT est envoyé à chaque requête,
            // donc pas de CSRF à gérer.
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                // Pages du back-office (HTML/CSS/JS) : aucune donnée dedans, tout passe par /api/staff/**.
                .requestMatchers("/admin", "/admin/**").permitAll()
                .requestMatchers("/api/auth/**", "/api/staff/auth/**").permitAll()   // inscription et connexions
                .requestMatchers("/api/staff/**").hasRole("STAFF")   // back-office : jeton du personnel
                .anyRequest().hasRole("USER"))                       // app mobile : jeton d'utilisatrice
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            // Le filtre est créé ici (et non déclaré @Component) pour ne pas être enregistré deux fois.
            .addFilterBefore(new JwtAuthFilter(jwtService), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
