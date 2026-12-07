package com.roommatefinder.dao;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.roommatefinder.config.FirebaseProperties;
import org.springframework.stereotype.Repository;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public class FirestoreDao {
    private final FirebaseRestClient client;
    private final FirestoreValueMapper firestoreMapper;
    private final ObjectMapper mapper;
    private final String baseUrl;

    public FirestoreDao(FirebaseRestClient client, FirestoreValueMapper firestoreMapper,
                        ObjectMapper mapper, FirebaseProperties properties) {
        this.client = client;
        this.firestoreMapper = firestoreMapper;
        this.mapper = mapper;
        this.baseUrl = "https://firestore.googleapis.com/v1/projects/" + properties.projectId()
                + "/databases/(default)/documents";
    }

    public <T> T set(String collection, String id, T value, String idToken) {
        Map<String, Object> values = mapper.convertValue(value, new TypeReference<>() {});
        values.remove("id");
        JsonNode saved = client.patch(documentUrl(collection, id), firestoreMapper.document(values), idToken);
        return convert(saved, value.getClass());
    }

    public <T> T create(String collection, T value, String idToken) {
        String id = UUID.randomUUID().toString();
        return set(collection, id, value, idToken);
    }

    public <T> Optional<T> get(String collection, String id, Class<T> type, String idToken) {
        try {
            return Optional.of(convert(client.get(documentUrl(collection, id), idToken), type));
        } catch (RemoteServiceException ex) {
            if (ex.getStatusCode() == 404) return Optional.empty();
            throw ex;
        }
    }

    public <T> List<T> list(String collection, Class<T> type, String idToken) {
        List<T> all = new ArrayList<>();
        String pageToken = null;
        do {
            String url = baseUrl + "/" + segment(collection) + "?pageSize=100";
            if (pageToken != null) url += "&pageToken=" + segment(pageToken);
            JsonNode response = client.get(url, idToken);
            response.path("documents").forEach(document -> all.add(convert(document, type)));
            pageToken = response.path("nextPageToken").asText(null);
        } while (pageToken != null && !pageToken.isBlank());
        return all;
    }

    public <T> List<T> queryEqual(String collection, String field, String value,
                                  Class<T> type, String idToken) {
        ObjectNode query = mapper.createObjectNode();
        ObjectNode structured = query.putObject("structuredQuery");
        ArrayNode from = structured.putArray("from");
        from.addObject().put("collectionId", collection);
        ObjectNode fieldFilter = structured.putObject("where").putObject("fieldFilter");
        fieldFilter.putObject("field").put("fieldPath", field);
        fieldFilter.put("op", "EQUAL");
        fieldFilter.putObject("value").put("stringValue", value);
        JsonNode response = client.post(baseUrl + ":runQuery", query, idToken);
        List<T> results = new ArrayList<>();
        response.forEach(row -> {
            if (row.has("document")) results.add(convert(row.get("document"), type));
        });
        return results;
    }

    public void delete(String collection, String id, String idToken) {
        client.delete(documentUrl(collection, id), idToken);
    }

    private String documentUrl(String collection, String id) {
        return baseUrl + "/" + segment(collection) + "/" + segment(id);
    }

    private String segment(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private <T> T convert(JsonNode document, Class<?> rawType) {
        @SuppressWarnings("unchecked")
        Class<T> type = (Class<T>) rawType;
        return mapper.convertValue(firestoreMapper.values(document), type);
    }
}
