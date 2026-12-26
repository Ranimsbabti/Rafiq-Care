package tn.rafiqcare.api.crypto;

import org.junit.jupiter.api.Test;
import tn.rafiqcare.api.TestProps;

import static org.junit.jupiter.api.Assertions.*;

class CryptoServiceTest {

    private final CryptoService crypto = new CryptoService(TestProps.props());

    @Test
    void encryptThenDecryptGivesBackTheOriginal() {
        assertEquals("+21612345678", crypto.decrypt(crypto.encrypt("+21612345678")));
    }

    @Test
    void sameTextGivesDifferentCiphertextBecauseOfRandomIv() {
        assertFalse(java.util.Arrays.equals(crypto.encrypt("+21612345678"), crypto.encrypt("+21612345678")));
    }

    @Test
    void ciphertextDoesNotContainThePhoneInClear() {
        byte[] enc = crypto.encrypt("+21612345678");
        assertFalse(new String(enc, java.nio.charset.StandardCharsets.ISO_8859_1).contains("12345678"));
    }

    @Test
    void tamperedCiphertextIsRejected() {
        byte[] enc = crypto.encrypt("+21612345678");
        enc[enc.length - 1] ^= 1;
        assertThrows(IllegalStateException.class, () -> crypto.decrypt(enc));
    }

    @Test
    void phoneHashIsStable64HexAndDependsOnPepper() {
        String h1 = crypto.phoneHash("+21612345678");
        assertEquals(h1, crypto.phoneHash("+21612345678"));
        assertEquals(64, h1.length());
        assertTrue(h1.matches("[0-9a-f]{64}"));
        assertNotEquals(h1, crypto.phoneHash("+21687654321"));
        CryptoService other = new CryptoService(TestProps.props(60, TestProps.JWT_SECRET, "another-pepper-0123456789"));
        assertNotEquals(h1, other.phoneHash("+21612345678"));
    }

    @Test
    void invalidKeysAreRefusedAtStartup() {
        var bad = new tn.rafiqcare.api.config.AppProperties(
                new tn.rafiqcare.api.config.AppProperties.Security("x", "c2hvcnQ=", TestProps.PEPPER, 60),
                null, null);
        assertThrows(IllegalStateException.class, () -> new CryptoService(bad));
    }
}
