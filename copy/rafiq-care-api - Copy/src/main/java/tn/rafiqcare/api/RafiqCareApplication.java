package tn.rafiqcare.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

// UserDetailsServiceAutoConfiguration exclu : nous n'utilisons pas les comptes
// "utilisateur/mot de passe" par défaut de Spring, l'authentification se fait par JWT.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class RafiqCareApplication {
    public static void main(String[] args) {
        SpringApplication.run(RafiqCareApplication.class, args);
    }
}
