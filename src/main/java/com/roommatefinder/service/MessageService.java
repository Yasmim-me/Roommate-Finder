package com.roommatefinder.service;

import com.roommatefinder.dao.FirestoreDao;
import com.roommatefinder.model.AuthenticatedUser;
import com.roommatefinder.model.MatchRequest;
import com.roommatefinder.model.MessageRecord;
import com.roommatefinder.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class MessageService {
    private final FirestoreDao firestore;
    private final MatchService matches;
    private final ValidationService validation;
    private final AuditService audit;

    public MessageService(FirestoreDao firestore, MatchService matches,
                          ValidationService validation, AuditService audit) {
        this.firestore = firestore;
        this.matches = matches;
        this.validation = validation;
        this.audit = audit;
    }

    public List<MessageRecord> conversation(AuthenticatedUser user, String matchId) {
        matches.requireAcceptedParticipant(user, matchId);
        return firestore.queryEqual("Message", "matchRequestId", matchId,
                        MessageRecord.class, user.idToken()).stream()
                .filter(message -> "MESSAGE".equals(message.getRecordType()))
                .filter(message -> matchId.equals(message.getMatchRequestId()))
                .filter(message -> user.uid().equals(message.getSenderId()) || user.uid().equals(message.getReceiverId()))
                .sorted(Comparator.comparing(MessageRecord::getSentAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    public MessageRecord send(AuthenticatedUser user, String matchId, String content) {
        String cleanContent = validation.requireText(content, "Message");
        MatchRequest match = matches.requireAcceptedParticipant(user, matchId);
        MessageRecord message = new MessageRecord();
        message.setMatchRequestId(matchId);
        message.setSenderId(user.uid());
        message.setReceiverId(user.uid().equals(match.getSenderId()) ? match.getReceiverId() : match.getSenderId());
        message.setContent(cleanContent);
        message.setRecordType("MESSAGE");
        message.setSentAt(Instant.now().toString());
        return firestore.create("Message", message, user.idToken());
    }

    public MessageRecord report(AuthenticatedUser user, String targetUserId, String matchId, String reason) {
        String cleanReason = validation.requireText(reason, "Report reason");
        if (targetUserId == null || targetUserId.isBlank() || targetUserId.equals(user.uid())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Select another user to report.");
        }
        if (matchId != null && !matchId.isBlank()) {
            MatchRequest match = matches.requireAcceptedParticipant(user, matchId);
            boolean targetIsParticipant = targetUserId.equals(match.getSenderId()) || targetUserId.equals(match.getReceiverId());
            if (!targetIsParticipant) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "The reported user is not part of this conversation.");
            }
        }
        MessageRecord report = new MessageRecord();
        report.setMatchRequestId(matchId);
        report.setSenderId(user.uid());
        report.setReceiverId(targetUserId);
        report.setTargetUserId(targetUserId);
        report.setContent(cleanReason);
        report.setRecordType("REPORT");
        report.setSentAt(Instant.now().toString());
        MessageRecord saved = firestore.create("Message", report, user.idToken());
        audit.safetyReport(saved.getId(), user.uid(), targetUserId);
        return saved;
    }
}
