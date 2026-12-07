package com.roommatefinder.web;

import com.roommatefinder.model.AuthenticatedUser;
import com.roommatefinder.model.MessageRecord;
import com.roommatefinder.service.AuthService;
import com.roommatefinder.service.MessageService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class MessageController {
    private final AuthService auth;
    private final MessageService messages;

    public MessageController(AuthService auth, MessageService messages) {
        this.auth = auth;
        this.messages = messages;
    }

    @GetMapping("/messages")
    public List<MessageRecord> conversation(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam String matchId) {
        return messages.conversation(auth.authenticate(authorization), matchId);
    }

    @PostMapping("/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageRecord send(@RequestHeader(value = "Authorization", required = false) String authorization,
                              @RequestBody SendMessage request) {
        AuthenticatedUser user = auth.authenticate(authorization);
        return messages.send(user, request.matchRequestId(), request.content());
    }

    @PostMapping("/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageRecord report(@RequestHeader(value = "Authorization", required = false) String authorization,
                                @RequestBody ReportUser request) {
        AuthenticatedUser user = auth.authenticate(authorization);
        return messages.report(user, request.targetUserId(), request.matchRequestId(), request.reason());
    }

    public record SendMessage(String matchRequestId, String content) {}
    public record ReportUser(String targetUserId, String matchRequestId, String reason) {}
}
