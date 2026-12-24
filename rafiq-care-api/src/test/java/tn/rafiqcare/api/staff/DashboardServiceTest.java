package tn.rafiqcare.api.staff;

import org.junit.jupiter.api.Test;
import tn.rafiqcare.api.staff.DashboardService.Average;
import tn.rafiqcare.api.staff.DashboardService.Bucket;

import static org.junit.jupiter.api.Assertions.*;

class DashboardServiceTest {

    @Test
    void groupsUnderFiveAreHiddenAndNeverCarryANumber() {
        Bucket small = DashboardService.bucket("Open", 4);
        assertTrue(small.hidden());
        assertNull(small.count());
    }

    @Test
    void groupsOfFiveOrMoreAreShown() {
        Bucket b = DashboardService.bucket("Nutrition", 5);
        assertFalse(b.hidden());
        assertEquals(5L, b.count());
    }

    @Test
    void averagesNeedAtLeastFiveAnswers() {
        Average hidden = DashboardService.average(4.5, 4);
        assertTrue(hidden.hidden());
        assertNull(hidden.value());
        Average ok = DashboardService.average(3.0193548387, 155);
        assertFalse(ok.hidden());
        assertEquals(3.02, ok.value());
    }
}
