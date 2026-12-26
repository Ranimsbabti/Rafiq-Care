package tn.rafiqcare.api.kb;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tn.rafiqcare.api.error.ApiException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KbServiceTest {

    private final KbRepository repo = mock(KbRepository.class);
    private final KbService service = new KbService(repo);

    @Test
    void blankFiltersAreIgnored() {
        when(repo.search(null, null, null)).thenReturn(List.of());
        service.list("  ", "", null);
        verify(repo).search(null, null, null);
    }

    @Test
    void filtersAreTrimmedAndPassedToTheRepository() {
        service.list(" Nutrition ", "French", " fatigue ");
        verify(repo).search("Nutrition", "French", "fatigue");
    }

    @Test
    void unknownLanguageIsRefused() {
        ApiException e = assertThrows(ApiException.class, () -> service.list(null, "Spanish", null));
        assertEquals("INVALID_LANGUAGE", e.code());
        verifyNoInteractions(repo);
    }

    @Test
    void tooLongKeywordIsRefused() {
        ApiException e = assertThrows(ApiException.class, () -> service.list(null, null, "a".repeat(101)));
        assertEquals("INVALID_QUERY", e.code());
        verifyNoInteractions(repo);
    }

    @Test
    void malformedIdIsNotFoundWithoutTouchingTheDatabase() {
        for (String bad : new String[]{"KB-1", "kb-0001", "1; DROP TABLE kb_items", "../etc"}) {
            ApiException e = assertThrows(ApiException.class, () -> service.get(bad));
            assertEquals(HttpStatus.NOT_FOUND, e.status());
        }
        verifyNoInteractions(repo);
    }

    @Test
    void unknownOrHiddenItemIsNotFound() {
        when(repo.findById("KB-0099")).thenReturn(Optional.empty());
        ApiException e = assertThrows(ApiException.class, () -> service.get("KB-0099"));
        assertEquals("KB_NOT_FOUND", e.code());
    }

    @Test
    void likeWildcardsAreEscaped() {
        assertEquals("100\\%\\_\\\\", KbRepository.escapeLike("100%_\\"));
    }
}
