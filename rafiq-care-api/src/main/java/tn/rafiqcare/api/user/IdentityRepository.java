package tn.rafiqcare.api.user;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/** Table identities : la seule qui contient le téléphone et le nom (chiffrés). */
@Repository
public class IdentityRepository {

    private final JdbcTemplate jdbc;

    public IdentityRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID userPid, byte[] phoneEnc, String phoneHash, byte[] displayNameEnc) {
        jdbc.update("""
                INSERT INTO identities (user_pid, phone_number_enc, phone_hash, display_name_enc)
                VALUES (?, ?, ?, ?)
                """, userPid, phoneEnc, phoneHash, displayNameEnc);
    }

    public Optional<UUID> findUserPidByPhoneHash(String phoneHash) {
        return jdbc.query("SELECT user_pid FROM identities WHERE phone_hash = ?",
                (rs, i) -> rs.getObject("user_pid", UUID.class), phoneHash).stream().findFirst();
    }
}
