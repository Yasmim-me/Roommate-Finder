package com.roommatefinder.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.roommatefinder.config.FirebaseProperties;
import com.roommatefinder.dao.FirebaseRestClient;
import com.roommatefinder.dao.FirestoreDao;
import com.roommatefinder.dao.RemoteServiceException;
import com.roommatefinder.model.AuthenticatedUser;
import com.roommatefinder.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class AuthService {
    private static final String AUTH_URL = "https://identitytoolkit.googleapis.com/v1/accounts:";
    private final FirebaseRestClient client;
    private final FirestoreDao firestore;
    private final ObjectMapper mapper;
    private final FirebaseProperties properties;
    private final AuditService audit;

    public AuthService(FirebaseRestClient client, FirestoreDao firestore, ObjectMapper mapper,
                       FirebaseProperties properties, AuditService audit) {
        this.client = client;
        this.firestore = firestore;
        this.mapper = mapper;
        this.properties = properties;
        this.audit = audit;
    }

    public Map<String, Object> register(String email, String password) {
        email = normalizeAndValidateEmail(email);
        validatePassword(password);
        try {
            ObjectNode request = mapper.createObjectNode()
                    .put("email", email).put("password", password).put("returnSecureToken", true);
            JsonNode signUp = client.post(endpoint("signUp"), request, null);
            ObjectNode verification = mapper.createObjectNode()
                    .put("requestType", "VERIFY_EMAIL")
                    .put("idToken", signUp.path("idToken").asText());
            client.post(endpoint("sendOobCode"), verification, null);
            audit.authentication(email, true, "REGISTRATION_VERIFICATION_SENT");
            return Map.of("email", email, "message", "Verification email sent. Verify your email before logging in.");
        } catch (RemoteServiceException ex) {
            audit.authentication(email, false, "REGISTRATION_" + ex.getMessage());
            throw mapAuthError(ex);
        }
    }

    public Map<String, Object> login(String email, String password) {
        email = normalizeAndValidateEmail(email);
        validatePassword(password);
        try {
            ObjectNode request = mapper.createObjectNode()
                    .put("email", email).put("password", password).put("returnSecureToken", true);
            JsonNode response = client.post(endpoint("signInWithPassword"), request, null);
            String idToken = response.path("idToken").asText();
            AuthenticatedUser user = lookup(idToken);
            requireVerifiedStudent(user);

            Map<String, Object> record = new LinkedHashMap<>();
            record.put("uid", user.uid());
            record.put("email", user.email());
            record.put("isVerified", true);
            record.put("lastLoginAt", Instant.now().toString());
            firestore.set("User", user.uid(), record, idToken);
            audit.authentication(email, true, "LOGIN");

            return Map.of("idToken", idToken, "uid", user.uid(), "email", user.email(),
                    "expiresIn", response.path("expiresIn").asText("3600"));
        } catch (RemoteServiceException ex) {
            audit.authentication(email, false, "LOGIN_" + ex.getMessage());
            throw mapAuthError(ex);
        } catch (ApiException ex) {
            audit.authentication(email, false, "LOGIN_NOT_VERIFIED");
            throw ex;
        }
    }

    public AuthenticatedUser authenticate(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "A Firebase ID token is required.");
        }
        String token = authorizationHeader.substring(7).trim();
        if (token.isBlank()) throw new ApiException(HttpStatus.UNAUTHORIZED, "A Firebase ID token is required.");
        try {
            AuthenticatedUser user = lookup(token);
            requireVerifiedStudent(user);
            return user;
        } catch (RemoteServiceException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Your session is invalid or expired. Please log in again.");
        }
    }

    private AuthenticatedUser lookup(String idToken) {
        JsonNode response = client.post(endpoint("lookup"),
                mapper.createObjectNode().put("idToken", idToken), null);
        JsonNode user = response.path("users").path(0);
        if (user.isMissingNode()) throw new ApiException(HttpStatus.UNAUTHORIZED, "Firebase account not found.");
        return new AuthenticatedUser(user.path("localId").asText(),
                user.path("email").asText().toLowerCase(Locale.ROOT),
                user.path("emailVerified").asBoolean(false), idToken);
    }

    private void requireVerifiedStudent(AuthenticatedUser user) {
        if (!user.email().endsWith("@csusm.edu") || !user.verified()) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "Verify your @csusm.edu email before accessing Roommate Finder.");
        }
    }

    private String normalizeAndValidateEmail(String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("^[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@csusm\\.edu$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A valid @csusm.edu email address is required.");
        }
        return normalized;
    }

    private void validatePassword(String password) {
        if (password == null || password.length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must contain at least 6 characters.");
        }
    }

    private String endpoint(String method) {
        return AUTH_URL + method + "?key=" + properties.apiKey();
    }

    private ApiException mapAuthError(RemoteServiceException ex) {
        String message = switch (ex.getMessage()) {
            case "EMAIL_EXISTS" -> "An account already exists for this email.";
            case "EMAIL_NOT_FOUND", "INVALID_PASSWORD", "INVALID_LOGIN_CREDENTIALS" -> "Incorrect email or password.";
            case "TOO_MANY_ATTEMPTS_TRY_LATER" -> "Too many attempts. Please try again later.";
            default -> "Firebase Authentication could not complete the request.";
        };
        HttpStatus status = ex.getStatusCode() == 429 ? HttpStatus.TOO_MANY_REQUESTS : HttpStatus.BAD_REQUEST;
        return new ApiException(status, message);
    }
}
