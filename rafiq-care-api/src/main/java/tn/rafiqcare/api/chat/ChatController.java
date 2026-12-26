package tn.rafiqcare.api.chat;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.rafiqcare.api.chat.ChatDtos.*;
import tn.rafiqcare.api.security.AuthUser;

import java.util.List;

/** M5 : chat. Le user_pid vient du jeton ; une conversation n'est visible que par sa propriétaire. */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chat;

    public ChatController(ChatService chat) {
        this.chat = chat;
    }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionView start(@AuthenticationPrincipal AuthUser user) {
        return chat.startSession(user.userPid());
    }

    @GetMapping("/sessions")
    public List<SessionView> sessions(@AuthenticationPrincipal AuthUser user) {
        return chat.sessions(user.userPid());
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public List<MessageView> history(@AuthenticationPrincipal AuthUser user, @PathVariable String sessionId) {
        return chat.history(user.userPid(), sessionId);
    }

    @PostMapping("/sessions/{sessionId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public ChatReply send(@AuthenticationPrincipal AuthUser user, @PathVariable String sessionId,
                          @Valid @RequestBody SendMessageRequest request) {
        return chat.send(user.userPid(), sessionId, request.text());
    }

    /** Avis : une note de 1 à 5 sur une réponse. */
    @PutMapping("/messages/{messageId}/feedback")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rate(@AuthenticationPrincipal AuthUser user, @PathVariable String messageId,
                     @Valid @RequestBody FeedbackRequest request) {
        chat.rate(user.userPid(), messageId, request.rating());
    }
}
