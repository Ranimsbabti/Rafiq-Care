package tn.rafiqcare.api.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.rafiqcare.api.TestProps;
import tn.rafiqcare.api.auth.AuthDtos.*;
import tn.rafiqcare.api.consent.ConsentRepository;
import tn.rafiqcare.api.crypto.CryptoService;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.security.JwtService;
import tn.rafiqcare.api.user.IdentityRepository;
import tn.rafiqcare.api.user.UserRepository;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Règles de M1 : majorité, consentement de service obligatoire, consentements séparés, pas de doublon. */
class AuthServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final IdentityRepository identities = mock(IdentityRepository.class);
    private final ConsentRepository consents = mock(ConsentRepository.class);
    private final CryptoService crypto = new CryptoService(TestProps.props());
    private final SmsCodeService sms = new SmsCodeService(TestProps.props());
    private final JwtService jwt = new JwtService(TestProps.props());
    private AuthService auth;

    @BeforeEach
    void setUp() {
        auth = new AuthService(users, identities, consents, crypto, sms, jwt, TestProps.props());
    }

    private RegisterRequest request(boolean adult, boolean service, Boolean health, Boolean survey) {
        return new RegisterRequest("22123456", adult, "40-49", "TN-11", "French", null,
                new RegisterRequest.Consents(service, health, survey));
    }

    @Test
    void underAgeIsBlockedAndNothingIsWritten() {
        ApiException e = assertThrows(ApiException.class, () -> auth.register(request(false, true, true, true)));
        assertEquals("AGE_NOT_CONFIRMED", e.code());
        verifyNoInteractions(users, identities, consents);
    }

    @Test
    void serviceConsentIsMandatory() {
        ApiException e = assertThrows(ApiException.class, () -> auth.register(request(true, false, true, true)));
        assertEquals("CONSENT_REQUIRED", e.code());
        verifyNoInteractions(users, identities, consents);
    }

    @Test
    void duplicatePhoneIsRefused() {
        when(identities.findUserPidByPhoneHash(anyString())).thenReturn(Optional.of(UUID.randomUUID()));
        ApiException e = assertThrows(ApiException.class, () -> auth.register(request(true, true, false, false)));
        assertEquals("PHONE_ALREADY_REGISTERED", e.code());
        verify(users, never()).insert(any(), any(), any());
    }

    @Test
    void onlyAcceptedPurposesAreRecorded() {
        UUID pid = UUID.randomUUID();
        when(identities.findUserPidByPhoneHash(anyString())).thenReturn(Optional.empty());
        when(users.insert(any(), any(), any())).thenReturn(pid);

        auth.register(request(true, true, false, true));   // service + enquête, PAS la santé

        verify(consents).insertGiven(pid, "Service use", "v1.0");
        verify(consents).insertGiven(pid, "Survey", "v1.0");
        verify(consents, never()).insertGiven(eq(pid), eq("Health data"), any());
    }

    @Test
    void phoneIsStoredEncryptedNeverInClear() {
        UUID pid = UUID.randomUUID();
        when(identities.findUserPidByPhoneHash(anyString())).thenReturn(Optional.empty());
        when(users.insert(any(), any(), any())).thenReturn(pid);

        auth.register(request(true, true, true, false));

        var enc = org.mockito.ArgumentCaptor.forClass(byte[].class);
        verify(identities).insert(eq(pid), enc.capture(), eq(crypto.phoneHash("+21622123456")), isNull());
        assertEquals("+21622123456", crypto.decrypt(enc.getValue()));
    }

    @Test
    void unknownPhoneGetsTheSameAnswerButNoCode() {
        when(identities.findUserPidByPhoneHash(anyString())).thenReturn(Optional.empty());
        CodeResponse r = auth.requestCode(new CodeRequest("22123456"));
        assertNull(r.devCode());
        assertNotNull(r.message());
    }

    @Test
    void loginWorksOnlyWithTheRightCode() {
        UUID pid = UUID.randomUUID();
        when(identities.findUserPidByPhoneHash(anyString())).thenReturn(Optional.of(pid));

        String code = auth.requestCode(new CodeRequest("22123456")).devCode();
        assertNotNull(code);

        String wrong = code.equals("000000") ? "111111" : "000000";
        assertThrows(ApiException.class, () -> auth.verifyCode(new VerifyRequest("22123456", wrong)));

        TokenResponse t = auth.verifyCode(new VerifyRequest("22123456", code));
        assertEquals(pid, jwt.verify(t.accessToken()).orElseThrow().userPid());

        // un code ne sert qu'une fois
        assertThrows(ApiException.class, () -> auth.verifyCode(new VerifyRequest("22123456", code)));
    }
}
