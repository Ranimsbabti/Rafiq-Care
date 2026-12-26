package tn.rafiqcare.api.staff;

import org.junit.jupiter.api.Test;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.organisation.OrganisationRepository;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.SafetyDtos.*;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SafetyServiceTest {

    private final SafetyRepository repo = mock(SafetyRepository.class);
    private final StaffRepository staff = mock(StaffRepository.class);
    private final OrganisationRepository orgs = mock(OrganisationRepository.class);
    private final AccessLogService accessLog = mock(AccessLogService.class);
    private final SafetyService service = new SafetyService(repo, staff, orgs, accessLog);

    private final UUID id = UUID.randomUUID();
    private final StaffUser sr1 = new StaffUser("SR-01", "Safety reviewer");
    private final StaffUser admin = new StaffUser("AD-01", "Admin");

    private void event(String status, String reviewer, String action) {
        when(repo.find(id)).thenReturn(Optional.of(new SafetyEventView(id.toString(), null, reviewer, null,
                "Distress keyword", "High", action, status, null, null, null, null)));
    }

    @Test
    void onlySafetyReviewersAndAdminSeeTheQueue() {
        assertDoesNotThrow(() -> service.queue(sr1, null));
        assertDoesNotThrow(() -> service.queue(admin, "Open"));
        assertEquals(403, assertThrows(ApiException.class,
                () -> service.queue(new StaffUser("CT-01", "Content team"), null)).status().value());
        assertEquals("INVALID_STATUS", assertThrows(ApiException.class, () -> service.queue(sr1, "Foo")).code());
    }

    @Test
    void reviewerAssignsHimselfAndEventMovesToInProgress() {
        event("Open", null, null);
        when(staff.activeRole("SR-01")).thenReturn(Optional.of("Safety reviewer"));
        when(repo.assign(id, "SR-01")).thenReturn(1);
        service.assign(sr1, id.toString(), null);
        verify(repo).assign(id, "SR-01");
    }

    @Test
    void reviewerCannotAssignToSomeoneElseButAdminCan() {
        event("Open", null, null);
        when(staff.activeRole("SR-02")).thenReturn(Optional.of("Safety reviewer"));
        when(repo.assign(id, "SR-02")).thenReturn(1);
        assertEquals(403, assertThrows(ApiException.class,
                () -> service.assign(sr1, id.toString(), new AssignRequest("SR-02"))).status().value());
        service.assign(admin, id.toString(), new AssignRequest("SR-02"));
        verify(repo).assign(id, "SR-02");
        assertEquals("REVIEWER_REQUIRED", assertThrows(ApiException.class,
                () -> service.assign(admin, id.toString(), null)).code());
    }

    @Test
    void assignTargetMustBeAnActiveSafetyReviewer() {
        event("Open", null, null);
        when(staff.activeRole("CT-01")).thenReturn(Optional.of("Content team"));
        assertEquals("INVALID_REVIEWER", assertThrows(ApiException.class,
                () -> service.assign(admin, id.toString(), new AssignRequest("CT-01"))).code());
    }

    @Test
    void cannotChangeStatusBeforeAssignmentOrOnSomeoneElsesEvent() {
        event("Open", null, null);
        UpdateStatusRequest r = new UpdateStatusRequest("Resolved", "Referral", null, null);
        assertEquals("ASSIGN_FIRST", assertThrows(ApiException.class,
                () -> service.updateStatus(sr1, id.toString(), r)).code());
        event("In progress", "SR-02", null);
        assertEquals("NOT_ASSIGNED", assertThrows(ApiException.class,
                () -> service.updateStatus(sr1, id.toString(), r)).code());
    }

    @Test
    void validTransitionsOnly() {
        event("In progress", "SR-01", null);
        // pas de saut direct vers Closed
        assertEquals("INVALID_TRANSITION", assertThrows(ApiException.class, () -> service.updateStatus(sr1,
                id.toString(), new UpdateStatusRequest("Closed", "Referral", null, null))).code());
        // résoudre exige une action
        assertEquals("ACTION_REQUIRED", assertThrows(ApiException.class, () -> service.updateStatus(sr1,
                id.toString(), new UpdateStatusRequest("Resolved", null, null, null))).code());
        // résoudre avec une action passe
        service.updateStatus(sr1, id.toString(), new UpdateStatusRequest("Resolved", "Referral", null, null));
        verify(repo).updateStatus(id, "Resolved", "Referral", null, null);
        // un événement clos ne bouge plus
        event("Closed", "SR-01", "Referral");
        assertEquals("INVALID_TRANSITION", assertThrows(ApiException.class, () -> service.updateStatus(sr1,
                id.toString(), new UpdateStatusRequest("Resolved", "Referral", null, null))).code());
    }

    @Test
    void unknownOrgIsRefused() {
        event("In progress", "SR-01", null);
        when(orgs.findById("ORG-999")).thenReturn(Optional.empty());
        assertEquals("INVALID_ORG", assertThrows(ApiException.class, () -> service.updateStatus(sr1,
                id.toString(), new UpdateStatusRequest("Resolved", "Referral", "ORG-999", null))).code());
    }

    @Test
    void everyReadAndEditIsWrittenToTheAccessLog() {
        event("In progress", "SR-01", null);
        service.get(sr1, id.toString());
        verify(accessLog).record(sr1, "safety_events", id.toString(), "Read", "Safety follow-up");
        service.updateStatus(sr1, id.toString(), new UpdateStatusRequest("Resolved", "Referral", null, null));
        verify(accessLog).record(sr1, "safety_events", id.toString(), "Edit", "Safety follow-up");
        service.queue(sr1, "Open");
        verify(accessLog).record(sr1, "safety_events", "list Open", "Read", "Safety follow-up");
    }

    @Test
    void garbageIdIsNotFound() {
        assertEquals("EVENT_NOT_FOUND", assertThrows(ApiException.class,
                () -> service.get(sr1, "pas-un-uuid")).code());
    }
}
