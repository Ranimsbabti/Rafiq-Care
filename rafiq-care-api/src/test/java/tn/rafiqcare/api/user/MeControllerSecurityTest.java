package tn.rafiqcare.api.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.rafiqcare.api.config.SecurityConfig;
import tn.rafiqcare.api.consent.ConsentRepository;
import tn.rafiqcare.api.security.JwtService;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Droits : sans jeton valide → 401 ; avec jeton → uniquement les données du propriétaire du jeton. */
@WebMvcTest(MeController.class)
@Import({SecurityConfig.class, JwtService.class})
@TestPropertySource(properties = {
        "app.security.jwt-secret=test-only-jwt-secret-0123456789-abcdef",
        "app.security.enc-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "app.security.phone-pepper=test-only-pepper-0123456789",
        "app.security.jwt-minutes=60",
        "app.consent.current-version=v1.0",
        "app.sms.expose-code=false",
        "app.sms.code-ttl-seconds=300"})
class MeControllerSecurityTest {

    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @MockitoBean UserRepository users;
    @MockitoBean ConsentRepository consents;

    @Test
    void noTokenMeansUnauthorized() throws Exception {
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me/consents")).andExpect(status().isUnauthorized());
    }

    @Test
    void forgedTokenMeansUnauthorized() throws Exception {
        mvc.perform(get("/api/me").header("Authorization", "Bearer faux.jeton.ici"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validTokenReturnsOnlyTheTokenOwnersData() throws Exception {
        UUID me = UUID.randomUUID();
        when(users.findProfile(me)).thenReturn(Optional.of(
                new UserProfile(me, "40-49", "TN-11", "French", LocalDate.of(2026, 3, 1), null)));
        when(consents.findByUser(me)).thenReturn(List.of());

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + jwt.issue(me, "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userPid").value(me.toString()))
                .andExpect(jsonPath("$.phone").doesNotExist());

        verify(users).findProfile(me);
        verifyNoMoreInteractions(users);
    }
}
