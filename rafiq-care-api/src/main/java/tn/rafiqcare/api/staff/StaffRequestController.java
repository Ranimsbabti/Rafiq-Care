package tn.rafiqcare.api.staff;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.StaffRequestDtos.*;

import java.util.List;

/** B5 : demandes des utilisatrices. Le paramètre facultatif ?purpose= renseigne la finalité du journal d'accès. */
@RestController
@RequestMapping("/api/staff/requests")
public class StaffRequestController {

    private final StaffRequestService requests;

    public StaffRequestController(StaffRequestService requests) {
        this.requests = requests;
    }

    @GetMapping
    public List<DataRequestStaffView> list(@AuthenticationPrincipal StaffUser me,
                                           @RequestParam(required = false) String status,
                                           @RequestParam(required = false) String type,
                                           @RequestParam(required = false) String purpose) {
        return requests.list(me, status, type, purpose);
    }

    @GetMapping("/{requestId}")
    public DataRequestStaffView get(@AuthenticationPrincipal StaffUser me, @PathVariable String requestId,
                                    @RequestParam(required = false) String purpose) {
        return requests.get(me, requestId, purpose);
    }

    @PostMapping("/{requestId}/assign")
    public DataRequestStaffView assign(@AuthenticationPrincipal StaffUser me, @PathVariable String requestId) {
        return requests.assign(me, requestId);
    }

    /** Efface le compte lié à une demande de suppression, puis clôture la demande. Irréversible. */
    @PostMapping("/{requestId}/erase")
    public DataRequestStaffView erase(@AuthenticationPrincipal StaffUser me, @PathVariable String requestId) {
        return requests.erase(me, requestId);
    }

    @PostMapping("/{requestId}/close")
    public DataRequestStaffView close(@AuthenticationPrincipal StaffUser me, @PathVariable String requestId,
                                      @Valid @RequestBody CloseRequest body) {
        return requests.close(me, requestId, body);
    }
}
