package tn.rafiqcare.api.user;

import org.junit.jupiter.api.Test;
import tn.rafiqcare.api.error.ApiException;

import static org.junit.jupiter.api.Assertions.*;

class PhoneNumbersTest {

    @Test
    void allAcceptedFormatsGiveTheSameNormalizedNumber() {
        assertEquals("+21622123456", PhoneNumbers.normalize("22123456"));
        assertEquals("+21622123456", PhoneNumbers.normalize("22 123 456"));
        assertEquals("+21622123456", PhoneNumbers.normalize("21622123456"));
        assertEquals("+21622123456", PhoneNumbers.normalize("+216 22-123-456"));
    }

    @Test
    void invalidNumbersAreRejected() {
        for (String bad : new String[]{"", "abc", "123", "+3312345678", "+2162212345", null}) {
            ApiException e = assertThrows(ApiException.class, () -> PhoneNumbers.normalize(bad));
            assertEquals("INVALID_PHONE", e.code());
        }
    }
}
