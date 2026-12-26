package tn.rafiqcare.api.staff;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.SafetyDtos.*;

import java.util.List;

/** B3 : file de sécurité (réservée au Safety reviewer et à l'Admin). */
@RestController
@RequestMapping("/api/staff/safety")
public class SafetyController {

    private final SafetyService safety;

    public SafetyController(SafetyService safety) {
        this.safety = safety;
    }

    @GetMapping
    public List<SafetyEventView> queue(@AuthenticationPrincipal StaffUser me,
                                       @RequestParam(required = false) String status) {
        return safety.queue(me, status);
    }

    @GetMapping("/{eventId}")
    public SafetyEventView get(@AuthenticationPrincipal StaffUser me, @PathVariable String eventId) {
        return safety.get(me, eventId);
    }

    @PostMapping("/{eventId}/assign")
    public SafetyEventView assign(@AuthenticationPrincipal StaffUser me, @PathVariable String eventId,
                                  @Valid @RequestBody(required = false) AssignRequest body) {
        return safety.assign(me, eventId, body);
    }

    @PostMapping("/{eventId}/status")
    public SafetyEventView status(@AuthenticationPrincipal StaffUser me, @PathVariable String eventId,
                                  @Valid @RequestBody UpdateStatusRequest body) {
        return safety.updateStatus(me, eventId, body);
    }
}
