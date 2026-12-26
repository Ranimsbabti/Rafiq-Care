package tn.rafiqcare.api.staff;

import org.junit.jupiter.api.Test;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.StaffKbDtos.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class StaffKbServiceTest {

    private final StaffKbRepository repo = mock(StaffKbRepository.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-24T10:00:00Z"), ZoneOffset.UTC);
    private final StaffKbService service = new StaffKbService(repo, clock);

    private final StaffUser content = new StaffUser("CT-01", "Content team");
    private final StaffUser reviewer = new StaffUser("CR-01", "Clinical reviewer");

    private static final KbDraftRequest REQ = new KbDraftRequest("Titre", "Nutrition", "Texte", "French",
            "Guideline", "ref", null, null);

    private static StaffKbView item(String id, String status, String version) {
        return new StaffKbView(id, "Titre", "Nutrition", "Texte", "French", "Guideline", "ref", null, null,
                version, status, null, null, null, null, true);
    }

    @Test
    void nextVersionBumpsTheMinorNumber() {
        assertEquals("v1.1", StaffKbService.nextVersion("v1.0"));
        assertEquals("v2.4", StaffKbService.nextVersion("v2.3"));
        assertEquals("v1.1", StaffKbService.nextVersion("n'importe quoi"));
    }

    @Test
    void contentTeamCreatesAV1DraftButReviewerCannotCreate() {
        when(repo.insertDraft(REQ, "v1.0")).thenReturn("KB-0100");
        when(repo.find("KB-0100")).thenReturn(Optional.of(item("KB-0100", "Draft", "v1.0")));
        assertEquals("Draft", service.create(content, REQ).status());
        assertEquals(403, assertThrows(ApiException.class, () -> service.create(reviewer, REQ)).status().value());
    }

    @Test
    void editingADraftUpdatesInPlace() {
        when(repo.find("KB-0100")).thenReturn(Optional.of(item("KB-0100", "Draft", "v1.0")));
        when(repo.updateDraft("KB-0100", REQ)).thenReturn(1);
        service.update(content, "KB-0100", REQ);
        verify(repo, never()).insertDraft(any(), any());
    }

    @Test
    void editingAnApprovedItemCreatesANewVersionAndKeepsTheOldOne() {
        when(repo.find("KB-0005")).thenReturn(Optional.of(item("KB-0005", "Clinically approved", "v1.0")));
        when(repo.insertDraft(REQ, "v1.1")).thenReturn("KB-0101");
        when(repo.find("KB-0101")).thenReturn(Optional.of(item("KB-0101", "Draft", "v1.1")));

        StaffKbView r = service.update(content, "KB-0005", REQ);

        assertEquals("KB-0101", r.contentId());
        verify(repo).markSuperseded("KB-0005", "KB-0101");
        verify(repo, never()).updateDraft(any(), any());
    }

    @Test
    void retiredItemCannotBeEdited() {
        when(repo.find("KB-0005")).thenReturn(Optional.of(item("KB-0005", "Retired", "v1.0")));
        assertEquals("RETIRED_ITEM", assertThrows(ApiException.class,
                () -> service.update(content, "KB-0005", REQ)).code());
    }

    @Test
    void approveRecordsReviewerDatesAndRetiresThePreviousVersion() {
        when(repo.find("KB-0101")).thenReturn(Optional.of(item("KB-0101", "Draft", "v1.1")));
        when(repo.approve(eq("KB-0101"), eq("CR-01"), any(), any())).thenReturn(1);

        service.approve(reviewer, "KB-0101", null);

        verify(repo).approve("KB-0101", "CR-01", LocalDate.of(2026, 12, 24), LocalDate.of(2027, 12, 24));
        verify(repo).retireSupersededBy("KB-0101");
    }

    @Test
    void approveRefusesPastExpiryNonDraftAndWrongRole() {
        when(repo.find("KB-0101")).thenReturn(Optional.of(item("KB-0101", "Draft", "v1.1")));
        assertEquals("INVALID_EXPIRY", assertThrows(ApiException.class, () -> service.approve(reviewer,
                "KB-0101", new ApproveRequest(LocalDate.of(2026, 12, 1)))).code());

        when(repo.find("KB-0102")).thenReturn(Optional.of(item("KB-0102", "Clinically approved", "v1.0")));
        assertEquals("INVALID_STATE", assertThrows(ApiException.class,
                () -> service.approve(reviewer, "KB-0102", null)).code());

        assertEquals(403, assertThrows(ApiException.class,
                () -> service.approve(content, "KB-0101", null)).status().value());
    }

    @Test
    void badIdIsNotFound() {
        assertEquals("KB_NOT_FOUND", assertThrows(ApiException.class,
                () -> service.get(reviewer, "xx")).code());
    }
}
