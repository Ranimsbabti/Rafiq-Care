package tn.rafiqcare.api.mydata;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.rafiqcare.api.TestProps;
import tn.rafiqcare.api.consent.ConsentRepository;
import tn.rafiqcare.api.consent.ConsentService;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.game.GameRepository;
import tn.rafiqcare.api.health.HealthService;
import tn.rafiqcare.api.mydata.MyDataDtos.ExportResponse;
import tn.rafiqcare.api.survey.SurveyRepository;
import tn.rafiqcare.api.user.UserProfile;
import tn.rafiqcare.api.user.UserRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MyDataServiceTest {

    private final ConsentRepository consentRepo = mock(ConsentRepository.class);
    private final ConsentService consents = mock(ConsentService.class);
    private final UserRepository users = mock(UserRepository.class);
    private final HealthService health = mock(HealthService.class);
    private final DataRequestRepository requests = mock(DataRequestRepository.class);
    private final GameRepository games = mock(GameRepository.class);
    private final SurveyRepository surveys = mock(SurveyRepository.class);
    private final UUID pid = UUID.randomUUID();
    private MyDataService service;

    @BeforeEach
    void setUp() {
        service = new MyDataService(consentRepo, consents, users, health, requests, games, surveys, TestProps.props());
    }

    // ------------------------------------------------------------ consentements

    @Test
    void healthConsentCanBeGrantedLaterWithTheCurrentTextVersion() {
        when(consents.hasActive(pid, "Health data")).thenReturn(false);
        service.grant(pid, "Health data");
        verify(consentRepo).insertGiven(pid, "Health data", "v1.0");
    }

    @Test
    void grantingAnAlreadyActiveConsentDoesNotDuplicateIt() {
        when(consents.hasActive(pid, "Survey")).thenReturn(true);
        service.grant(pid, "Survey");
        verify(consentRepo, never()).insertGiven(any(), any(), any());
    }

    @Test
    void onlyOptionalPurposesCanBeGranted() {
        for (String bad : new String[]{"Service use", "Recording", "x", null}) {
            ApiException e = assertThrows(ApiException.class, () -> service.grant(pid, bad));
            assertEquals("INVALID_PURPOSE", e.code());
        }
        verifyNoInteractions(consentRepo);
    }

    @Test
    void withdrawingHealthConsentKeepsTheProofAndReturnsTheList() {
        when(consentRepo.withdrawActive(pid, "Health data")).thenReturn(1);
        when(consentRepo.findByUser(pid)).thenReturn(List.of());
        assertNotNull(service.withdraw(pid, "Health data"));
        verify(consentRepo).withdrawActive(pid, "Health data");
    }

    @Test
    void withdrawingAnInactiveConsentIsAConflict() {
        when(consentRepo.withdrawActive(pid, "Survey")).thenReturn(0);
        ApiException e = assertThrows(ApiException.class, () -> service.withdraw(pid, "Survey"));
        assertEquals("CONSENT_NOT_ACTIVE", e.code());
    }

    @Test
    void serviceConsentCannotBeWithdrawnAlone() {
        ApiException e = assertThrows(ApiException.class, () -> service.withdraw(pid, "Service use"));
        assertEquals("USE_DELETION_REQUEST", e.code());
        verifyNoInteractions(consentRepo);
    }

    // ------------------------------------------------------------ suppression

    @Test
    void anOpenDeletionRequestIsReusedInsteadOfDuplicated() {
        DataRequestView open = new DataRequestView("REQ-011", "Deletion request",
                LocalDate.of(2026, 12, 20), null, null, "Open");
        when(requests.findOpenDeletion(pid)).thenReturn(Optional.of(open));
        assertSame(open, service.requestDeletion(pid));
        verify(requests, never()).insertDeletion(any());
    }

    @Test
    void aNewDeletionRequestIsRecordedWhenNoneIsOpen() {
        DataRequestView created = new DataRequestView("REQ-012", "Deletion request",
                LocalDate.of(2026, 12, 22), null, null, "Open");
        when(requests.findOpenDeletion(pid)).thenReturn(Optional.empty());
        when(requests.insertDeletion(pid)).thenReturn(created);
        assertSame(created, service.requestDeletion(pid));
    }

    // ------------------------------------------------------------ export

    @Test
    void exportOmitsHealthDataWithoutHealthConsent() {
        when(users.findProfile(pid)).thenReturn(Optional.of(
                new UserProfile(pid, "40-49", "TN-11", "French", LocalDate.of(2026, 3, 1), null)));
        when(consentRepo.findByUser(pid)).thenReturn(List.of());
        when(requests.findByUser(pid)).thenReturn(List.of());
        when(health.exportForUser(pid)).thenReturn(null);

        ExportResponse export = service.export(pid);

        assertNull(export.health());
        assertEquals(pid, export.profile().userPid());
        assertNotNull(export.exportedAt());
    }

    @Test
    void exportOfAMissingAccountIsNotFound() {
        when(users.findProfile(pid)).thenReturn(Optional.empty());
        ApiException e = assertThrows(ApiException.class, () -> service.export(pid));
        assertEquals("USER_NOT_FOUND", e.code());
    }
}
