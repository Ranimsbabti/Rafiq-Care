package tn.rafiqcare.api.health;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import tn.rafiqcare.api.TestProps;
import tn.rafiqcare.api.consent.ConsentService;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.health.HealthDtos.*;
import tn.rafiqcare.api.kb.KbRepository;
import tn.rafiqcare.api.user.UserProfile;
import tn.rafiqcare.api.user.UserRepository;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Règle centrale : pas d'accès aux données de santé sans consentement santé "Given". */
class HealthServiceTest {

    private final HealthRepository repo = mock(HealthRepository.class);
    private final ConsentService consents = mock(ConsentService.class);
    private final KbRepository kb = mock(KbRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final UUID pid = UUID.randomUUID();
    private HealthService service;

    @BeforeEach
    void setUp() {
        service = new HealthService(repo, consents, kb, users, TestProps.props());
    }

    private static int thisYear() {
        return LocalDate.now(ZoneOffset.UTC).getYear();
    }

    private static HealthProfileRequest profile(Integer year, String band, Boolean fertility, List<String> treatments) {
        return new HealthProfileRequest("Breast", "Treatment", band, year, "Public hospital", fertility, treatments);
    }

    // ---------------------------------------------------------- consentement

    @Test
    void everyOperationIsRefusedWithoutHealthConsentAndNothingIsRead() {
        doThrow(new ApiException(HttpStatus.FORBIDDEN, "CONSENT_REQUIRED", "refusé"))
                .when(consents).requireActive(pid, ConsentService.HEALTH_DATA);

        for (Runnable call : List.<Runnable>of(
                () -> service.getProfile(pid),
                () -> service.saveProfile(pid, profile(2024, null, true, List.of("Surgery"))),
                () -> service.addCheckin(pid, new CheckinRequest(LocalDate.now(ZoneOffset.UTC), List.of("Pain"))),
                () -> service.listCheckins(pid),
                () -> service.fertilityContent(pid))) {
            ApiException e = assertThrows(ApiException.class, call::run);
            assertEquals(HttpStatus.FORBIDDEN, e.status());
            assertEquals("CONSENT_REQUIRED", e.code());
        }
        verifyNoInteractions(repo, kb, users);
    }

    // ---------------------------------------------------------- parcours

    @Test
    void diagnosisYearInTheFutureIsRefused() {
        ApiException e = assertThrows(ApiException.class,
                () -> service.saveProfile(pid, profile(thisYear() + 1, null, null, List.of())));
        assertEquals("INVALID_DIAGNOSIS_YEAR", e.code());
        verify(repo, never()).upsertProfile(any(), any());
    }

    @Test
    void bandIsDerivedFromTheYear() {
        assertEquals("<1 yr", HealthService.bandFor(0));
        assertEquals("1-2 yrs", HealthService.bandFor(1));
        assertEquals("1-2 yrs", HealthService.bandFor(2));
        assertEquals("3-5 yrs", HealthService.bandFor(3));
        assertEquals("3-5 yrs", HealthService.bandFor(5));
        assertEquals(">5 yrs", HealthService.bandFor(6));
    }

    @Test
    void yearOverridesAnInconsistentBandSentByTheClient() {
        when(repo.findProfile(pid)).thenReturn(Optional.of(
                new HealthProfileResponse("Breast", "Treatment", "<1 yr", thisYear(), "Public hospital", null, List.of(), null)));

        service.saveProfile(pid, profile(thisYear() - 10, "<1 yr", null, List.of()));

        ArgumentCaptor<HealthRepository.ProfileRow> row = ArgumentCaptor.forClass(HealthRepository.ProfileRow.class);
        verify(repo).upsertProfile(eq(pid), row.capture());
        assertEquals(">5 yrs", row.getValue().diagnosisPeriodBand());
        assertEquals("v1.0", row.getValue().consentVersion());
    }

    @Test
    void preferNotToSayCannotBeMixedWithOtherTreatments() {
        ApiException e = assertThrows(ApiException.class, () ->
                service.saveProfile(pid, profile(null, null, null, List.of("Prefer not to say", "Surgery"))));
        assertEquals("INVALID_TREATMENTS", e.code());
        verify(repo, never()).upsertProfile(any(), any());
    }

    @Test
    void duplicateTreatmentsAreStoredOnce() {
        when(repo.findProfile(pid)).thenReturn(Optional.of(
                new HealthProfileResponse(null, null, null, null, null, null, List.of(), null)));

        service.saveProfile(pid, profile(null, null, null, List.of("Surgery", "Surgery", "Chemotherapy")));

        verify(repo).replaceTreatments(pid, List.of("Surgery", "Chemotherapy"));
    }

    @Test
    void missingProfileGivesNotFound() {
        when(repo.findProfile(pid)).thenReturn(Optional.empty());
        ApiException e = assertThrows(ApiException.class, () -> service.getProfile(pid));
        assertEquals(HttpStatus.NOT_FOUND, e.status());
    }

    // ---------------------------------------------------------- bilans

    @Test
    void checkinInTheFutureIsRefused() {
        LocalDate tomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1);
        ApiException e = assertThrows(ApiException.class,
                () -> service.addCheckin(pid, new CheckinRequest(tomorrow, List.of("Pain"))));
        assertEquals("INVALID_CHECKIN_DATE", e.code());
        verify(repo, never()).insertCheckin(any(), any());
    }

    @Test
    void checkinIsSavedWithDeduplicatedSideEffects() {
        UUID checkinId = UUID.randomUUID();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        when(repo.insertCheckin(pid, today)).thenReturn(checkinId);

        CheckinResponse r = service.addCheckin(pid, new CheckinRequest(today, List.of("Pain", "Fatigue", "Pain")));

        verify(repo).insertSideEffects(checkinId, List.of("Pain", "Fatigue"));
        assertEquals(List.of("Pain", "Fatigue"), r.sideEffects());
        assertEquals(checkinId, r.checkinId());
    }

    @Test
    void checkinWithoutSideEffectsIsAllowed() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        when(repo.insertCheckin(pid, today)).thenReturn(UUID.randomUUID());
        CheckinResponse r = service.addCheckin(pid, new CheckinRequest(today, null));
        assertTrue(r.sideEffects().isEmpty());
    }

    // ---------------------------------------------------------- fertilité

    @Test
    void noFertilityContentWhenNotRequested() {
        when(repo.findProfile(pid)).thenReturn(Optional.of(
                new HealthProfileResponse(null, null, null, null, null, false, List.of(), null)));
        FertilityResponse r = service.fertilityContent(pid);
        assertFalse(r.interested());
        assertTrue(r.items().isEmpty());
        verifyNoInteractions(kb);
    }

    @Test
    void fertilityContentUsesPreferredLanguageThenFallbacks() {
        when(repo.findProfile(pid)).thenReturn(Optional.of(
                new HealthProfileResponse(null, null, null, null, null, true, List.of(), null)));
        when(users.findProfile(pid)).thenReturn(Optional.of(
                new UserProfile(pid, "40-49", "TN-11", "Darija", LocalDate.of(2026, 3, 1), null)));
        when(kb.findPublic(any(), any())).thenReturn(List.of());

        FertilityResponse r = service.fertilityContent(pid);

        assertTrue(r.interested());
        verify(kb).findPublic("Fertilité", List.of("Darija", "MSA", "French"));
    }

    @Test
    void languageFallbackOrder() {
        assertEquals(List.of("Darija", "MSA", "French"), HealthService.languagesFor("Darija"));
        assertEquals(List.of("MSA", "French"), HealthService.languagesFor("MSA"));
        assertEquals(List.of("French"), HealthService.languagesFor("French"));
        assertEquals(List.of("French"), HealthService.languagesFor("Mixed"));
    }
}
