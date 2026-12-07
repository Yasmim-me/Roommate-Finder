package com.roommatefinder.web;

import com.roommatefinder.model.AuthenticatedUser;
import com.roommatefinder.model.HousingPost;
import com.roommatefinder.model.SearchFilters;
import com.roommatefinder.service.AuthService;
import com.roommatefinder.service.HousingPostService;
import com.roommatefinder.service.SearchService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HousingPostController {
    private final AuthService auth;
    private final HousingPostService posts;
    private final SearchService search;

    public HousingPostController(AuthService auth, HousingPostService posts, SearchService search) {
        this.auth = auth;
        this.posts = posts;
        this.search = search;
    }

    @GetMapping("/posts")
    public List<HousingPost> list(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return posts.list(auth.authenticate(authorization));
    }

    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public HousingPost create(@RequestHeader(value = "Authorization", required = false) String authorization,
                              @RequestBody HousingPost post) {
        return posts.create(auth.authenticate(authorization), post);
    }

    @DeleteMapping("/posts/{postId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(value = "Authorization", required = false) String authorization,
                       @PathVariable String postId) {
        posts.delete(auth.authenticate(authorization), postId);
    }

    @GetMapping("/search")
    public Map<String, Object> search(@RequestHeader(value = "Authorization", required = false) String authorization,
                                      @RequestParam(required = false) String city,
                                      @RequestParam(required = false) Integer maxRent,
                                      @RequestParam(required = false) Integer bedrooms,
                                      @RequestParam(required = false) String pets,
                                      @RequestParam(required = false) String allergies,
                                      @RequestParam(required = false) String gender) {
        AuthenticatedUser user = auth.authenticate(authorization);
        return search.search(user, new SearchFilters(city, maxRent, bedrooms, pets, allergies, gender));
    }
}
