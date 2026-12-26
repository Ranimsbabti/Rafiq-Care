package tn.rafiqcare.api.staff;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Le seed contient de FAUX hachés pour le personnel. Si app.staff.demo-password est défini (dans
 * application-local.yml, jamais dans Git), au démarrage les faux hachés sont remplacés par le bcrypt
 * de ce mot de passe : tous les comptes de démonstration partagent alors ce mot de passe.
 * Sans cette propriété, il ne se passe rien.
 */
@Component
public class DemoStaffPasswordInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoStaffPasswordInitializer.class);

    private final StaffRepository staff;
    private final String demoPassword;

    public DemoStaffPasswordInitializer(StaffRepository staff,
                                        @Value("${app.staff.demo-password:}") String demoPassword) {
        this.staff = staff;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (demoPassword == null || demoPassword.isBlank()) {
            return;
        }
        if (demoPassword.length() < 10) {
            throw new IllegalStateException("app.staff.demo-password : 10 caractères minimum");
        }
        int n = staff.replacePlaceholderHashes(new BCryptPasswordEncoder().encode(demoPassword));
        if (n > 0) {
            log.info("Mot de passe de démonstration appliqué à {} compte(s) du personnel", n);
        }
    }
}
