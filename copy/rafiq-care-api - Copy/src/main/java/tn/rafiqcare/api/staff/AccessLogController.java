package tn.rafiqcare.api.staff;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.AccessLogService.LogEntry;

import java.time.LocalDate;
import java.util.List;

/** B6 : consultation du journal d'accès (Data steward / Admin). */
@RestController
@RequestMapping("/api/staff/access-log")
public class AccessLogController {

    private final AccessLogService log;

    public AccessLogController(AccessLogService log) {
        this.log = log;
    }

    @GetMapping
    public List<LogEntry> list(@AuthenticationPrincipal StaffUser me,
                               @RequestParam(required = false) String staffId,
                               @RequestParam(required = false) String table,
                               @RequestParam(required = false) String action,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                               @RequestParam(required = false) Integer limit) {
        return log.list(me, staffId, table, action, from, to, limit);
    }
}
