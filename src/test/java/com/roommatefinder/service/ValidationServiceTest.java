package com.roommatefinder.service;

import com.roommatefinder.model.HousingPost;
import com.roommatefinder.model.UserProfile;
import com.roommatefinder.web.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationServiceTest {
    private final ValidationService validation = new ValidationService();

    @Test
    void acceptsCompleteProfileWithNonNegativeNumbers() {
        UserProfile profile = profile();
        assertDoesNotThrow(() -> validation.validateProfile(profile));
    }

    @Test
    void rejectsBlankRequiredProfileField() {
        UserProfile profile = profile();
        profile.setCity("  ");
        assertThrows(ApiException.class, () -> validation.validateProfile(profile));
    }

    @Test
    void rejectsNegativePostRent() {
        HousingPost post = new HousingPost();
        post.setName("Taylor");
        post.setCity("San Marcos");
        post.setPets("N/A");
        post.setAllergies("N/A");
        post.setRent(-1);
        post.setBedrooms(2);
        post.setGender("N/A");
        post.setPhoto("https://example.com/photo.jpg");
        assertThrows(ApiException.class, () -> validation.validatePost(post));
    }

    private UserProfile profile() {
        UserProfile profile = new UserProfile();
        profile.setName("Taylor");
        profile.setCity("San Marcos");
        profile.setPets("N/A");
        profile.setAllergies("N/A");
        profile.setRent(1200);
        profile.setBedrooms(2);
        profile.setGender("N/A");
        profile.setPhoto("https://example.com/photo.jpg");
        profile.setComplete(true);
        return profile;
    }
}
