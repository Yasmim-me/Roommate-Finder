package com.roommatefinder.service;

import com.roommatefinder.dao.FirestoreDao;
import com.roommatefinder.model.AuthenticatedUser;
import com.roommatefinder.model.UserProfile;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class ProfileService {
    private final FirestoreDao firestore;
    private final ValidationService validation;

    public ProfileService(FirestoreDao firestore, ValidationService validation) {
        this.firestore = firestore;
        this.validation = validation;
    }

    public UserProfile get(AuthenticatedUser user) {
        return firestore.get("UserProfile", user.uid(), UserProfile.class, user.idToken())
                .orElseGet(() -> {
                    UserProfile profile = new UserProfile();
                    profile.setId(user.uid());
                    profile.setUserId(user.uid());
                    return profile;
                });
    }

    public UserProfile save(AuthenticatedUser user, UserProfile profile) {
        profile.setId(user.uid());
        profile.setUserId(user.uid());
        profile.setUpdatedAt(Instant.now().toString());
        if (profile.isComplete()) validation.validateProfile(profile);
        return firestore.set("UserProfile", user.uid(), profile, user.idToken());
    }
}
