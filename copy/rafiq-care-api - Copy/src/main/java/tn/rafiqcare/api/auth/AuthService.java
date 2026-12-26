package tn.rafiqcare.api.auth;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.rafiqcare.api.auth.AuthDtos.*;
import tn.rafiqcare.api.config.AppProperties;
import tn.rafiqcare.api.consent.ConsentRepository;
import tn.rafiqcare.api.consent.ConsentService;
import tn.rafiqcare.api.crypto.CryptoService;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.security.JwtService;
import tn.rafiqcare.api.user.IdentityRepository;
import tn.rafiqcare.api.user.PhoneNumbers;
import tn.rafiqcare.api.user.UserRepository;

import java.util.UUID;

/** Module M1:inscription (âge+consentements+pseudonyme) et connexion par code sms simule*/
@Service
public class AuthService {

    private static final String GENERIC_CODE_MESSAGE =
            "Si ce numéro correspond à un compte, un code vient d'être envoyé.";

    private final UserRepository users;
    private final IdentityRepository identities;
    private final ConsentRepository consents;
    private final CryptoService crypto;
    private final SmsCodeService sms;
    private final JwtService jwt;
    private final AppProperties props;

    public AuthService(UserRepository users, IdentityRepository identities, ConsentRepository consents,
                       CryptoService crypto, SmsCodeService sms, JwtService jwt, AppProperties props) {
        this.users = users;
        this.identities = identities;
        this.consents = consents;
        this.crypto = crypto;
        this.sms = sms;
        this.jwt = jwt;
        this.props = props;
    }

    /**
     * Tout ou rien : @Transactional annule la création du profil si l'enregistrement de
     * l'identité ou d'un consentement échoue (jamais de compte à moitié créé).
     */
    @Transactional
    public RegisterResponse register(RegisterRequest r) {
        if (!Boolean.TRUE.equals(r.ageConfirmed18Plus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "AGE_NOT_CONFIRMED",
                    "Ce service est réservé aux personnes de 18 ans et plus. "
                            + "Rapprochez-vous de votre équipe soignante pour être orientée.");
        }
        if (!Boolean.TRUE.equals(r.consents().serviceUse())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CONSENT_REQUIRED",
                    "Le consentement « utilisation du service » est obligatoire pour créer un compte.");
        }

        String phone = PhoneNumbers.normalize(r.phone());
        String phoneHash = crypto.phoneHash(phone);
        if (identities.findUserPidByPhoneHash(phoneHash).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "PHONE_ALREADY_REGISTERED",
                    "Un compte existe déjà avec ce numéro.");
        }

        // 1) profil pseudonyme (le user_pid est généré par la base)
        UUID userPid = users.insert(r.ageBand(), r.governorate(), r.preferredLanguage());

        // 2) identité : téléphone et nom chiffrés, dans la seule table autorisée
        byte[] nameEnc = (r.displayName() == null || r.displayName().isBlank())
                ? null : crypto.encrypt(r.displayName().trim());
        identities.insert(userPid, crypto.encrypt(phone), phoneHash, nameEnc);

        // 3) un enregistrement par finalité acceptée, avec la version du texte
        String version = props.consent().currentVersion();
        consents.insertGiven(userPid, ConsentService.SERVICE_USE, version);
        if (Boolean.TRUE.equals(r.consents().healthData())) {
            consents.insertGiven(userPid, ConsentService.HEALTH_DATA, version);
        }
        if (Boolean.TRUE.equals(r.consents().survey())) {
            consents.insertGiven(userPid, ConsentService.SURVEY, version);
        }
        return new RegisterResponse("Compte créé. Connectez-vous avec le code reçu par SMS.");
    }

    /** Même réponse que le compte existe ou non : on ne révèle pas quels numéros sont inscrits. */
    public CodeResponse requestCode(CodeRequest r) {
        String phoneHash = crypto.phoneHash(PhoneNumbers.normalize(r.phone()));
        String devCode = null;
        if (identities.findUserPidByPhoneHash(phoneHash).isPresent()) {
            String code = sms.issue(phoneHash);
            if (props.sms().exposeCode()) {
                devCode = code;
            }
        }
        return new CodeResponse(GENERIC_CODE_MESSAGE, devCode);
    }

    public TokenResponse verifyCode(VerifyRequest r) {
        String phoneHash = crypto.phoneHash(PhoneNumbers.normalize(r.phone()));
        UUID userPid = identities.findUserPidByPhoneHash(phoneHash).orElse(null);
        if (userPid == null || !sms.verify(phoneHash, r.code())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CODE", "Code invalide ou expiré.");
        }
        users.touchLastActive(userPid);
        return new TokenResponse(jwt.issue(userPid, "USER"), "Bearer", jwt.ttlSeconds());
    }
}
