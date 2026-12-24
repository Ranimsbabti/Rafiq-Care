package tn.rafiqcare.api.staff;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.StaffKbDtos.*;

import java.util.List;

/** B2 : validation des contenus. */
@RestController
@RequestMapping("/api/staff/kb")
public class StaffKbController {

    private final StaffKbService kb;

    public StaffKbController(StaffKbService kb) {
        this.kb = kb;
    }

    @GetMapping
    public List<StaffKbView> list(@AuthenticationPrincipal StaffUser staff,
                                  @RequestParam(required = false) String status) {
        return kb.list(staff, status);
    }

    @GetMapping("/{contentId}")
    public StaffKbView get(@AuthenticationPrincipal StaffUser staff, @PathVariable String contentId) {
        return kb.get(staff, contentId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffKbView create(@AuthenticationPrincipal StaffUser staff, @Valid @RequestBody KbDraftRequest body) {
        return kb.create(staff, body);
    }

    @PutMapping("/{contentId}")
    public StaffKbView update(@AuthenticationPrincipal StaffUser staff, @PathVariable String contentId,
                              @Valid @RequestBody KbDraftRequest body) {
        return kb.update(staff, contentId, body);
    }

    @PostMapping("/{contentId}/approve")
    public StaffKbView approve(@AuthenticationPrincipal StaffUser staff, @PathVariable String contentId,
                               @RequestBody(required = false) ApproveRequest body) {
        return kb.approve(staff, contentId, body);
    }

    @PostMapping("/{contentId}/retire")
    public StaffKbView retire(@AuthenticationPrincipal StaffUser staff, @PathVariable String contentId) {
        return kb.retire(staff, contentId);
    }
}
