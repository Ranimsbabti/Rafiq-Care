package tn.rafiqcare.api.organisation;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tn.rafiqcare.api.error.ApiException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrganisationServiceTest {

    private final OrganisationRepository repo = mock(OrganisationRepository.class);
    private final OrganisationService service = new OrganisationService(repo);

    @Test
    void validFiltersAreAccepted() {
        when(repo.search("TN-11", "Psychological")).thenReturn(List.of());
        service.search("TN-11", "Psychological");
        verify(repo).search("TN-11", "Psychological");
    }

    @Test
    void noFilterListsEverything() {
        service.search(null, " ");
        verify(repo).search(null, null);
    }

    @Test
    void invalidGovernorateIsRefused() {
        for (String bad : new String[]{"TN-99", "Tunis", "TN-1", "TN-11' OR '1'='1"}) {
            ApiException e = assertThrows(ApiException.class, () -> service.search(bad, null));
            assertEquals("INVALID_GOVERNORATE", e.code());
        }
        verifyNoInteractions(repo);
    }

    @Test
    void invalidServiceTypeIsRefused() {
        ApiException e = assertThrows(ApiException.class, () -> service.search(null, "Pizza"));
        assertEquals("INVALID_SERVICE_TYPE", e.code());
        verifyNoInteractions(repo);
    }

    @Test
    void malformedOrUnknownIdIsNotFound() {
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ApiException.class, () -> service.get("ORG-1")).status());
        when(repo.findById("ORG-999")).thenReturn(Optional.empty());
        assertEquals("ORG_NOT_FOUND",
                assertThrows(ApiException.class, () -> service.get("ORG-999")).code());
    }
}
