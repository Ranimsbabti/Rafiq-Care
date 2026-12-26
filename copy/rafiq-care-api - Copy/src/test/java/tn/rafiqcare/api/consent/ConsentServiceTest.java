package tn.rafiqcare.api.consent;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tn.rafiqcare.api.error.ApiException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Règle du projet : pas d'accès aux données de santé sans consentement santé "Given". */
class ConsentServiceTest {

    private final ConsentRepository repo = mock(ConsentRepository.class);
    private final ConsentService service = new ConsentService(repo);
    private final UUID pid = UUID.randomUUID();

    @Test
    void accessIsRefusedWithoutHealthConsent() {
        when(repo.hasActive(pid, ConsentService.HEALTH_DATA)).thenReturn(false);
        ApiException e = assertThrows(ApiException.class,
                () -> service.requireActive(pid, ConsentService.HEALTH_DATA));
        assertEquals(HttpStatus.FORBIDDEN, e.status());
        assertEquals("CONSENT_REQUIRED", e.code());
    }

    @Test
    void accessIsAllowedWithActiveHealthConsent() {
        when(repo.hasActive(pid, ConsentService.HEALTH_DATA)).thenReturn(true);
        assertDoesNotThrow(() -> service.requireActive(pid, ConsentService.HEALTH_DATA));
    }
}
