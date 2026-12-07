package com.roommatefinder.service;

import com.roommatefinder.dao.FirestoreDao;
import com.roommatefinder.model.AuthenticatedUser;
import com.roommatefinder.model.HousingPost;
import com.roommatefinder.model.SearchFilters;
import com.roommatefinder.model.UserProfile;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class SearchService {
    private final FirestoreDao firestore;

    public SearchService(FirestoreDao firestore) {
        this.firestore = firestore;
    }

    public Map<String, Object> search(AuthenticatedUser user, SearchFilters filters) {
        List<Map<String, Object>> profiles = firestore.list("UserProfile", UserProfile.class, user.idToken()).stream()
                .filter(UserProfile::isComplete)
                .filter(profile -> !user.uid().equals(profile.getUserId()))
                .filter(profile -> matches(profile.getCity(), profile.getRent(), profile.getBedrooms(),
                        profile.getPets(), profile.getAllergies(), profile.getGender(), filters))
                .map(profile -> scoredProfile(profile, filters))
                .sorted(scoreOrder())
                .toList();

        List<Map<String, Object>> posts = firestore.list("HousingPost", HousingPost.class, user.idToken()).stream()
                .filter(post -> matches(post.getCity(), post.getRent(), post.getBedrooms(), post.getPets(),
                        post.getAllergies(), post.getGender(), filters))
                .map(post -> scoredPost(post, filters))
                .sorted(scoreOrder())
                .toList();

        return Map.of("profiles", profiles, "posts", posts);
    }

    private Map<String, Object> scoredProfile(UserProfile profile, SearchFilters filters) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("profile", profile);
        result.put("compatibilityScore", score(profile.getCity(), profile.getRent(), profile.getBedrooms(),
                profile.getPets(), profile.getAllergies(), profile.getGender(), filters));
        return result;
    }

    private Map<String, Object> scoredPost(HousingPost post, SearchFilters filters) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("post", post);
        result.put("compatibilityScore", score(post.getCity(), post.getRent(), post.getBedrooms(),
                post.getPets(), post.getAllergies(), post.getGender(), filters));
        return result;
    }

    private Comparator<Map<String, Object>> scoreOrder() {
        return Comparator.<Map<String, Object>, Integer>comparing(item -> (Integer) item.get("compatibilityScore"))
                .reversed();
    }

    private boolean matches(String city, Integer rent, Integer bedrooms, String pets,
                            String allergies, String gender, SearchFilters f) {
        return (blank(f.city()) || equal(city, f.city()))
                && (f.maxRent() == null || f.maxRent() < 0 || (rent != null && rent <= f.maxRent()))
                && (f.bedrooms() == null || f.bedrooms() < 0 || f.bedrooms().equals(bedrooms))
                && (blank(f.pets()) || equal(pets, f.pets()))
                && (blank(f.allergies()) || equal(allergies, f.allergies()))
                && (blank(f.gender()) || equal(gender, f.gender()));
    }

    private int score(String city, Integer rent, Integer bedrooms, String pets,
                      String allergies, String gender, SearchFilters f) {
        int selected = 0;
        int matching = 0;
        if (!blank(f.city())) { selected++; if (equal(city, f.city())) matching++; }
        if (f.maxRent() != null && f.maxRent() >= 0) { selected++; if (rent != null && rent <= f.maxRent()) matching++; }
        if (f.bedrooms() != null && f.bedrooms() >= 0) { selected++; if (f.bedrooms().equals(bedrooms)) matching++; }
        if (!blank(f.pets())) { selected++; if (equal(pets, f.pets())) matching++; }
        if (!blank(f.allergies())) { selected++; if (equal(allergies, f.allergies())) matching++; }
        if (!blank(f.gender())) { selected++; if (equal(gender, f.gender())) matching++; }
        return selected == 0 ? 100 : Math.round((matching * 100f) / selected);
    }

    private boolean equal(String left, String right) {
        return left != null && left.trim().toLowerCase(Locale.ROOT)
                .equals(right.trim().toLowerCase(Locale.ROOT));
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
