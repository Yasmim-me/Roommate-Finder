package com.roommatefinder.service;

import com.roommatefinder.dao.FirestoreDao;
import com.roommatefinder.model.AuthenticatedUser;
import com.roommatefinder.model.HousingPost;
import com.roommatefinder.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class HousingPostService {
    private final FirestoreDao firestore;
    private final ValidationService validation;

    public HousingPostService(FirestoreDao firestore, ValidationService validation) {
        this.firestore = firestore;
        this.validation = validation;
    }

    public HousingPost create(AuthenticatedUser user, HousingPost post) {
        validation.validatePost(post);
        post.setId(null);
        post.setAuthorId(user.uid());
        post.setCreatedAt(Instant.now().toString());
        return firestore.create("HousingPost", post, user.idToken());
    }

    public List<HousingPost> list(AuthenticatedUser user) {
        return firestore.list("HousingPost", HousingPost.class, user.idToken()).stream()
                .sorted(Comparator.comparing(HousingPost::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    public void delete(AuthenticatedUser user, String postId) {
        HousingPost post = firestore.get("HousingPost", postId, HousingPost.class, user.idToken())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Housing post not found."));
        if (!user.uid().equals(post.getAuthorId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the post author can delete this listing.");
        }
        firestore.delete("HousingPost", postId, user.idToken());
    }
}
