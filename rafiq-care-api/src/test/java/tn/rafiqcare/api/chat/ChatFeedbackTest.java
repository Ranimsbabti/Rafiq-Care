package tn.rafiqcare.api.chat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.kb.KbRepository;
import tn.rafiqcare.api.organisation.OrganisationRepository;
import tn.rafiqcare.api.user.UserRepository;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Avis de 1 à 5 sur les réponses du chat. */
class ChatFeedbackTest {

    private final ChatRepository chats = mock(ChatRepository.class);
    private final ChatService service = new ChatService(chats, mock(KbRepository.class),
            mock(OrganisationRepository.class), mock(UserRepository.class));

    private final UUID pid = UUID.randomUUID();
    private final UUID mid = UUID.randomUUID();

    @Test
    void ratingIsSaved() {
        when(chats.saveFeedback(mid, pid, 4)).thenReturn(1);
        service.rate(pid, mid.toString(), 4);
        verify(chats).saveFeedback(mid, pid, 4);
    }

    @Test
    void someoneElsesMessageIsNotFound() {
        when(chats.saveFeedback(mid, pid, 4)).thenReturn(0);
        ApiException e = assertThrows(ApiException.class, () -> service.rate(pid, mid.toString(), 4));
        assertEquals(HttpStatus.NOT_FOUND, e.status());
    }

    @Test
    void garbageMessageIdIsNotFound() {
        ApiException e = assertThrows(ApiException.class, () -> service.rate(pid, "pas-un-uuid", 4));
        assertEquals("MESSAGE_NOT_FOUND", e.code());
        verifyNoInteractions(chats);
    }
}
