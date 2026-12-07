package com.roommatefinder.web;

import com.roommatefinder.model.AuthenticatedUser;
import com.roommatefinder.model.UserProfile;
import com.roommatefinder.service.AuthService;
import com.roommatefinder.service.ProfileService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {
    private final AuthService auth;
    private final ProfileService profiles;

    public ProfileController(AuthService auth, ProfileService profiles) {
        this.auth = auth;
        this.profiles = profiles;
    }

    @GetMapping
    public UserProfile get(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return profiles.get(auth.authenticate(authorization));
    }

    @PutMapping
    public UserProfile save(@RequestHeader(value = "Authorization", required = false) String authorization,
                            @RequestBody UserProfile profile) {
        AuthenticatedUser user = auth.authenticate(authorization);
        return profiles.save(user, profile);
    }
}
