package tn.rafiqcare.api.survey;

import org.junit.jupiter.api.Test;
import tn.rafiqcare.api.consent.ConsentService;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.survey.SurveyDtos.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SurveyServiceTest {

    private final SurveyRepository repo = mock(SurveyRepository.class);
    private final ConsentService consents = mock(ConsentService.class);
    private final SurveyService service = new SurveyService(repo, consents);
    private final UUID pid = UUID.randomUUID();

    @Test
    void surveyIsUnavailableWithoutTheSurveyConsent() {
        when(consents.hasActive(pid, "Survey")).thenReturn(false);
        SurveyInfo info = service.info(pid);
        assertFalse(info.available());
        assertFalse(info.alreadyAnswered());
        verify(repo, never()).exists(any(), any());
    }

    @Test
    void infoShowsAlreadyAnswered() {
        when(consents.hasActive(pid, "Survey")).thenReturn(true);
        when(repo.exists(pid, "W1")).thenReturn(true);
        SurveyInfo info = service.info(pid);
        assertTrue(info.available());
        assertTrue(info.alreadyAnswered());
        assertEquals(7, info.unmetNeedOptions().size());
    }

    @Test
    void answeringRequiresTheConsentOnTheServerSide() {
        doThrow(new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "CONSENT_REQUIRED", "x"))
                .when(consents).requireActive(pid, "Survey");
        ApiException e = assertThrows(ApiException.class,
                () -> service.submit(pid, new SurveyRequest(List.of(), List.of(), 4, null)));
        assertEquals("CONSENT_REQUIRED", e.code());
        verify(repo, never()).insert(any(), any(), any(), anyInt(), any(), any(), any());
    }

    @Test
    void onlyOneAnswerPerWave() {
        when(repo.exists(pid, "W1")).thenReturn(true);
        ApiException e = assertThrows(ApiException.class,
                () -> service.submit(pid, new SurveyRequest(List.of(), List.of(), 4, null)));
        assertEquals("ALREADY_ANSWERED", e.code());
    }

    @Test
    void submitStoresDistinctChoicesAndTheActiveConsentId() {
        UUID id = UUID.randomUUID();
        when(repo.exists(pid, "W1")).thenReturn(false);
        when(repo.latestSurveyConsentId(pid)).thenReturn("CS-00042");
        when(repo.insert(eq(pid), eq("CS-00042"), eq("W1"), eq(5), eq("Merci"), any(), any())).thenReturn(id);
        when(repo.findByUser(pid)).thenReturn(List.of(new SurveyView(id, "W1", LocalDate.of(2026, 12, 24),
                List.of("Emotional", "Legal"), List.of("Family"), 5, "Merci")));

        SurveyView v = service.submit(pid, new SurveyRequest(List.of("Emotional", "Legal", "Emotional"),
                List.of("Family"), 5, "  Merci  "));

        assertEquals(id, v.responseId());
        verify(repo).insert(pid, "CS-00042", "W1", 5, "Merci", List.of("Emotional", "Legal"), List.of("Family"));
    }
}
