package tn.rafiqcare.api.staff;

import org.junit.jupiter.api.Test;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.StaffRequestDtos.CloseRequest;
import tn.rafiqcare.api.staff.StaffRequestDtos.DataRequestStaffView;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class StaffRequestServiceTest {

    private final StaffRequestRepository repo = mock(StaffRequestRepository.class);
    private final AccessLogService log = mock(AccessLogService.class);
    private final StaffRequestService service = new StaffRequestService(repo, log);

    private final StaffUser ds = new StaffUser("DS-01", "Data steward");
    private final StaffUser safety = new StaffUser("SR-01", "Safety reviewer");

    private void request(String type, String handledBy, LocalDate closed) {
        when(repo.find("REQ-001")).thenReturn(Optional.of(new DataRequestStaffView("REQ-001", type, null,
                handledBy, LocalDate.of(2026, 12, 1), closed, null, false, closed == null ? "Open" : "Closed", 3)));
    }

    @Test
    void onlyDataStewardsSeeRequests() {
        assertEquals(403, assertThrows(ApiException.class, () -> service.list(safety, null, null, null))
                .status().value());
        when(repo.list(null, null)).thenReturn(List.of());
        assertDoesNotThrow(() -> service.list(ds, null, null, null));
    }

    @Test
    void everyConsultationIsLoggedWithTheStatedPurpose() {
        request("Access request", null, null);
        service.get(ds, "REQ-001", "Audit");
        verify(log).record(ds, "data_requests", "REQ-001", "Read", "Audit");
        service.get(ds, "REQ-001", null);
        verify(log).record(ds, "data_requests", "REQ-001", "Read", "Support");
        assertEquals("INVALID_PURPOSE", assertThrows(ApiException.class,
                () -> service.get(ds, "REQ-001", "curiosité")).code());
    }

    @Test
    void closingNeedsAnOutcomeAndRecordsTheEdit() {
        request("Deletion request", null, null);
        when(repo.close("REQ-001", "DS-01", "Données supprimées", null)).thenReturn(1);
        service.close(ds, "REQ-001", new CloseRequest("Données supprimées", null));
        verify(log).record(ds, "data_requests", "REQ-001", "Edit", "Support");
    }

    @Test
    void anIncidentMustStateWhetherInpdpWasNotified() {
        request("Incident / breach", null, null);
        assertEquals("INPDP_REQUIRED", assertThrows(ApiException.class,
                () -> service.close(ds, "REQ-001", new CloseRequest("ok", null))).code());
    }

    @Test
    void closedRequestCannotBeClosedAgainAndColleagueRequestIsProtected() {
        request("Access request", null, LocalDate.of(2026, 12, 5));
        assertEquals(409, assertThrows(ApiException.class,
                () -> service.close(ds, "REQ-001", new CloseRequest("ok", null))).status().value());
        request("Access request", "DS-02", null);
        assertEquals("NOT_ASSIGNED", assertThrows(ApiException.class,
                () -> service.close(ds, "REQ-001", new CloseRequest("ok", null))).code());
    }

    private void deletion(UUID pid, String handledBy, LocalDate closed) {
        when(repo.find("REQ-001")).thenReturn(Optional.of(new DataRequestStaffView("REQ-001", "Deletion request",
                pid == null ? null : pid.toString(), handledBy, LocalDate.of(2026, 12, 1), closed, null, false,
                closed == null ? "Open" : "Closed", 3)));
    }

    @Test
    void eraseDeletesTheAccountClosesAndLogs() {
        UUID pid = UUID.randomUUID();
        deletion(pid, "DS-01", null);
        when(repo.deleteUser(pid)).thenReturn(1);
        when(repo.close(eq("REQ-001"), eq("DS-01"), anyString(), isNull())).thenReturn(1);
        service.erase(ds, "REQ-001");
        verify(repo).deleteUser(pid);
        verify(log).record(ds, "users", "REQ-001", "Delete", "Support");
    }

    @Test
    void eraseIsRefusedWithoutRoleOrAssignmentOrOpenDeletionRequest() {
        UUID pid = UUID.randomUUID();
        assertEquals(403, assertThrows(ApiException.class, () -> service.erase(safety, "REQ-001")).status().value());
        deletion(pid, null, null);
        assertEquals("NOT_ASSIGNED", assertThrows(ApiException.class, () -> service.erase(ds, "REQ-001")).code());
        deletion(pid, "DS-02", null);
        assertEquals("NOT_ASSIGNED", assertThrows(ApiException.class, () -> service.erase(ds, "REQ-001")).code());
        deletion(pid, "DS-01", LocalDate.of(2026, 12, 5));
        assertEquals("INVALID_STATE", assertThrows(ApiException.class, () -> service.erase(ds, "REQ-001")).code());
        request("Access request", "DS-01", null);
        assertEquals("NOT_A_DELETION", assertThrows(ApiException.class, () -> service.erase(ds, "REQ-001")).code());
        verify(repo, never()).deleteUser(any());
    }

    @Test
    void eraseWithoutLinkedAccountIsAConflict() {
        deletion(null, "DS-01", null);
        assertEquals("NO_ACCOUNT", assertThrows(ApiException.class, () -> service.erase(ds, "REQ-001")).code());
    }

    @Test
    void badRequestIdIsNotFound() {
        assertEquals("REQUEST_NOT_FOUND", assertThrows(ApiException.class,
                () -> service.get(ds, "../x", null)).code());
    }
}
