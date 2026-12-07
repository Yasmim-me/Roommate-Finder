package com.roommatefinder.service;

import com.roommatefinder.model.HousingPost;
import com.roommatefinder.model.UserProfile;
import com.roommatefinder.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ValidationService {
    public void validateProfile(UserProfile profile) {
        requireText(profile.getName(), "Name");
        requireText(profile.getCity(), "City");
        requireText(profile.getPets(), "Pets");
        requireText(profile.getAllergies(), "Allergies");
        requireText(profile.getGender(), "Gender");
        requireText(profile.getPhoto(), "Photo");
        nonNegative(profile.getRent(), "Rent");
        nonNegative(profile.getBedrooms(), "Bedrooms");
    }

    public void validatePost(HousingPost post) {
        requireText(post.getName(), "Name");
        requireText(post.getCity(), "City");
        requireText(post.getPets(), "Pets");
        requireText(post.getAllergies(), "Allergies");
        requireText(post.getGender(), "Gender");
        requireText(post.getPhoto(), "Photo");
        nonNegative(post.getRent(), "Rent");
        nonNegative(post.getBedrooms(), "Bedrooms");
    }

    public String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, field + " is required. Enter N/A if it does not apply.");
        }
        return value.trim();
    }

    private void nonNegative(Integer value, String field) {
        if (value == null || value < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, field + " must be a non-negative whole number.");
        }
    }
}
