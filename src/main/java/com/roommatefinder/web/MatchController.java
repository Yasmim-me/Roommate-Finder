package com.roommatefinder.web;

import com.roommatefinder.model.AuthenticatedUser;
import com.roommatefinder.model.MatchRequest;
import com.roommatefinder.service.AuthService;
import com.roommatefinder.service.MatchService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchController {
    private final AuthService auth;
    private final MatchService matches;

    public MatchController(AuthService auth, MatchService matches) {
        this.auth = auth;
        this.matches = matches;
    }

    @GetMapping
    public List<MatchRequest> list(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return matches.list(auth.authenticate(authorization));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MatchRequest create(@RequestHeader(value = "Authorization", required = false) String authorization,
                               @RequestBody CreateMatch request) {
        return matches.create(auth.authenticate(authorization), request.receiverId());
    }

    @PatchMapping("/{matchId}")
    public MatchRequest update(@RequestHeader(value = "Authorization", required = false) String authorization,
                               @PathVariable String matchId, @RequestBody UpdateMatch request) {
        AuthenticatedUser user = auth.authenticate(authorization);
        return matches.updateStatus(user, matchId, request.status());
    }

    public record CreateMatch(String receiverId) {}
    public record UpdateMatch(String status) {}
}
