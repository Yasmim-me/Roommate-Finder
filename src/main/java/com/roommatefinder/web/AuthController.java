package com.roommatefinder.web;

import com.roommatefinder.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> register(@RequestBody Credentials credentials) {
        return auth.register(credentials.email(), credentials.password());
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Credentials credentials) {
        return auth.login(credentials.email(), credentials.password());
    }

    public record Credentials(String email, String password) {}
}
