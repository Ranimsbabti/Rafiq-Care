package tn.rafiqcare.api.chat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tn.rafiqcare.api.chat.ChatDtos.ChatReply;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.kb.KbItemView;
import tn.rafiqcare.api.kb.KbRepository;
import tn.rafiqcare.api.organisation.OrganisationRepository;
import tn.rafiqcare.api.organisation.OrganisationView;
import tn.rafiqcare.api.user.UserProfile;
import tn.rafiqcare.api.user.UserRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ChatServiceTest {

    private final ChatRepository chats = mock(ChatRepository.class);
    private final KbRepository kb = mock(KbRepository.class);
    private final OrganisationRepository orgs = mock(OrganisationRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ChatService service = new ChatService(chats, kb, orgs, users);

    private final UUID pid = UUID.randomUUID();
    private final UUID sid = UUID.randomUUID();

    private void ready(String preferred) {
        when(chats.sessionBelongsTo(sid, pid)).thenReturn(true);
        when(users.findProfile(pid)).thenReturn(Optional.of(
                new UserProfile(pid, "40-49", "TN-11", preferred, LocalDate.of(2026, 3, 1), null)));
        when(chats.insertAiMessage(any(), any(), any(), any(), any(), anyBoolean(), anyInt()))
                .thenReturn(UUID.randomUUID());
    }

    private static KbItemView item(String id, String title, String topic, String lang, String text) {
        return new KbItemView(id, title, topic, lang, text, "Guideline", "ref", "Clinically approved",
                LocalDate.of(2026, 1, 1), true);
    }

    @Test
    void foreignSessionIsNotFound() {
        when(chats.sessionBelongsTo(sid, pid)).thenReturn(false);
        ApiException e = assertThrows(ApiException.class, () -> service.send(pid, sid.toString(), "bonjour"));
        assertEquals(HttpStatus.NOT_FOUND, e.status());
        verify(chats, never()).insertUserMessage(any(), any(), any(), anyBoolean());
    }

    @Test
    void garbageSessionIdIsNotFound() {
        ApiException e = assertThrows(ApiException.class, () -> service.send(pid, "pas-un-uuid", "bonjour"));
        assertEquals("SESSION_NOT_FOUND", e.code());
    }

    @Test
    void distressOpensASafetyEventAndReturnsHelp() {
        ready("French");
        OrganisationView o = new OrganisationView("ORG-001", "Ecoute", "Psychological", "TN-11", null, null,
                "Free", LocalDate.of(2026, 1, 1), "Phone call", List.of("French"));
        when(orgs.search("TN-11", "Psychological")).thenReturn(List.of(o));

        ChatReply r = service.send(pid, sid.toString(), "Je n'en peux plus, je me sens très découragée.");

        assertTrue(r.distress());
        assertEquals(1, r.helpResources().size());
        verify(chats).insertOpenSafetyEvent(pid, sid, "Distress keyword", "High", "Resource shared");
        verify(chats).insertUserMessage(eq(sid), any(), eq("French"), eq(true));
    }

    @Test
    void selfHarmIsCritical() {
        ready("French");
        when(orgs.search(any(), any())).thenReturn(List.of());
        service.send(pid, sid.toString(), "je pense au suicide");
        verify(chats).insertOpenSafetyEvent(pid, sid, "Self-harm mention", "Critical", "Resource shared");
    }

    @Test
    void dosageRequestIsRefusedAndLogged() {
        ready("French");
        ChatReply r = service.send(pid, sid.toString(), "Quelle dose de ce médicament dois-je prendre ?");
        assertFalse(r.distress());
        assertTrue(r.kbItems().isEmpty());
        verify(chats).insertClosedSafetyEvent(pid, sid, "Dosage request");
        verifyNoInteractions(kb);
    }

    @Test
    void topicQuestionReturnsBestSheetsFirst() {
        ready("French");
        when(kb.findAllPublic(List.of("French"))).thenReturn(List.of(
                item("KB-001", "Nutrition : fiche 1", "Nutrition", "French", "texte"),
                item("KB-002", "Chirurgie : fiche 2", "Chirurgie", "French", "texte"),
                item("KB-003", "Autre", "Divers", "French", "parle de nutrition aussi")));

        ChatReply r = service.send(pid, sid.toString(), "Je voudrais des informations sur la nutrition.");

        assertEquals(List.of("KB-001", "KB-003"), r.kbItems().stream().map(i -> i.contentId()).toList());
        assertFalse(r.distress());
        verify(chats).insertAiMessage(eq(sid), any(), eq("French"), eq("KB-001"), eq("Nutrition"),
                eq(false), anyInt());
    }

    @Test
    void noMatchGivesPolite() {
        ready("French");
        when(kb.findAllPublic(any())).thenReturn(List.of());
        ChatReply r = service.send(pid, sid.toString(), "Connaissez-vous un bon club de lecture ?");
        assertTrue(r.kbItems().isEmpty());
        assertTrue(r.text().contains("annuaire"));
    }
}
