package tn.rafiqcare.api.crypto;

import org.springframework.stereotype.Service;
import tn.rafiqcare.api.config.AppProperties;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Protège le téléphone et le nom :
 *  - encrypt/decrypt : AES-256-GCM (confidentialité + détection de modification),
 *    stocké dans identities.phone_number_enc / display_name_enc ;
 *  - phoneHash : HMAC-SHA256 avec un secret serveur ("poivre"), stocké dans identities.phone_hash,
 *    pour retrouver un compte à la connexion sans déchiffrer.
 */
@Service
public class CryptoService {

    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final SecretKeySpec aesKey;
    private final SecretKeySpec hmacKey;
    private final SecureRandom random = new SecureRandom();

    public CryptoService(AppProperties props) {
        byte[] key;
        try {
            key = Base64.getDecoder().decode(props.security().encKey());
        } catch (RuntimeException e) {
            throw new IllegalStateException("ENC_KEY doit être une clé de 32 octets encodée en Base64");
        }
        if (key.length != 32) {
            throw new IllegalStateException("ENC_KEY doit faire exactement 32 octets (AES-256)");
        }
        this.aesKey = new SecretKeySpec(key, "AES");
        Arrays.fill(key, (byte) 0);

        String pepper = props.security().phonePepper();
        if (pepper == null || pepper.length() < 16) {
            throw new IllegalStateException("PHONE_PEPPER manquant ou trop court (16 caractères minimum)");
        }
        this.hmacKey = new SecretKeySpec(pepper.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    /** Résultat = IV (12 octets) suivi du texte chiffré. L'IV est aléatoire à chaque appel. */
    public byte[] encrypt(String plain) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Chiffrement impossible", e);
        }
    }

    public String decrypt(byte[] data) {
        try {
            ByteBuffer buf = ByteBuffer.wrap(data);
            byte[] iv = new byte[IV_BYTES];
            buf.get(iv);
            byte[] encrypted = new byte[buf.remaining()];
            buf.get(encrypted);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, aesKey, new GCMParameterSpec(TAG_BITS, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Déchiffrement impossible (donnée modifiée ou mauvaise clé)", e);
        }
    }

    /** Empreinte de 64 caractères hexadécimaux (colonne CHAR(64)). */
    public String phoneHash(String normalizedPhone) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(hmacKey);
            return HexFormat.of().formatHex(mac.doFinal(normalizedPhone.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Calcul du hash impossible", e);
        }
    }
}
