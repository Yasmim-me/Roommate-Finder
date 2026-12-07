package com.roommatefinder.service;

import com.roommatefinder.dao.FirestoreDao;
import com.roommatefinder.model.AuthenticatedUser;
import com.roommatefinder.model.MatchRequest;
import com.roommatefinder.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class MatchService {
    private final FirestoreDao firestore;
    private final AuditService audit;

    public MatchService(FirestoreDao firestore, AuditService audit) {
        this.firestore = firestore;
        this.audit = audit;
    }

    public MatchRequest create(AuthenticatedUser user, String receiverId) {
        if (receiverId == null || receiverId.isBlank() || user.uid().equals(receiverId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Select another student to match with.");
        }
        boolean duplicate = list(user).stream().anyMatch(match ->
                samePair(match, user.uid(), receiverId) && !"DECLINED".equals(match.getStatus()));
        if (duplicate) throw new ApiException(HttpStatus.CONFLICT, "A match request already exists for these students.");

        MatchRequest request = new MatchRequest();
        request.setSenderId(user.uid());
        request.setReceiverId(receiverId);
        request.setStatus("PENDING");
        request.setCreatedAt(Instant.now().toString());
        request.setUpdatedAt(request.getCreatedAt());
        MatchRequest saved = firestore.create("MatchRequest", request, user.idToken());
        audit.matchTransition(saved.getId(), user.uid(), "PENDING");
        return saved;
    }

    public List<MatchRequest> list(AuthenticatedUser user) {
        Map<String, MatchRequest> unique = new LinkedHashMap<>();
        firestore.queryEqual("MatchRequest", "senderId", user.uid(), MatchRequest.class, user.idToken())
                .forEach(match -> unique.put(match.getId(), match));
        firestore.queryEqual("MatchRequest", "receiverId", user.uid(), MatchRequest.class, user.idToken())
                .forEach(match -> unique.put(match.getId(), match));
        return unique.values().stream()
                .sorted(Comparator.comparing(MatchRequest::getUpdatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    public MatchRequest updateStatus(AuthenticatedUser user, String matchId, String status) {
        String normalized = status == null ? "" : status.toUpperCase(Locale.ROOT);
        if (!normalized.equals("ACCEPTED") && !normalized.equals("DECLINED")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Status must be ACCEPTED or DECLINED.");
        }
        MatchRequest match = get(user, matchId);
        if (!user.uid().equals(match.getReceiverId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the receiving student can respond to this request.");
        }
        if (!"PENDING".equals(match.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "This match request has already been resolved.");
        }
        match.setStatus(normalized);
        match.setUpdatedAt(Instant.now().toString());
        MatchRequest saved = firestore.set("MatchRequest", matchId, match, user.idToken());
        audit.matchTransition(matchId, user.uid(), normalized);
        return saved;
    }

    public MatchRequest requireAcceptedParticipant(AuthenticatedUser user, String matchId) {
        MatchRequest match = get(user, matchId);
        if (!"ACCEPTED".equals(match.getStatus())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Messages are available only after a match is accepted.");
        }
        return match;
    }

    private MatchRequest get(AuthenticatedUser user, String id) {
        MatchRequest match = firestore.get("MatchRequest", id, MatchRequest.class, user.idToken())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Match request not found."));
        if (!user.uid().equals(match.getSenderId()) && !user.uid().equals(match.getReceiverId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not a participant in this match.");
        }
        return match;
    }

    private boolean samePair(MatchRequest match, String first, String second) {
        return (first.equals(match.getSenderId()) && second.equals(match.getReceiverId()))
                || (second.equals(match.getSenderId()) && first.equals(match.getReceiverId()));
    }
}
