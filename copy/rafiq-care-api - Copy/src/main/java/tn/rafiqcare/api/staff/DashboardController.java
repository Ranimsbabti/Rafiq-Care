package tn.rafiqcare.api.staff;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.rafiqcare.api.staff.DashboardService.Dashboard;

/** B7 : tableau de bord agrégé (tout membre connecté du personnel). */
@RestController
@RequestMapping("/api/staff/dashboard")
public class DashboardController {

    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping
    public Dashboard get() {
        return dashboard.build();
    }
}
