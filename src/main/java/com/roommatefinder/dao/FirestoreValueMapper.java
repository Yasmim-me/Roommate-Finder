package com.roommatefinder.dao;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class FirestoreValueMapper {
    private final ObjectMapper mapper;

    public FirestoreValueMapper(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public ObjectNode document(Map<String, Object> values) {
        ObjectNode root = mapper.createObjectNode();
        ObjectNode fields = root.putObject("fields");
        values.forEach((key, value) -> fields.set(key, encode(value)));
        return root;
    }

    public Map<String, Object> values(JsonNode document) {
        Map<String, Object> result = new LinkedHashMap<>();
        document.path("fields").fields().forEachRemaining(entry -> result.put(entry.getKey(), decode(entry.getValue())));
        String name = document.path("name").asText();
        if (!name.isBlank()) {
            result.put("id", name.substring(name.lastIndexOf('/') + 1));
        }
        return result;
    }

    private JsonNode encode(Object value) {
        ObjectNode encoded = mapper.createObjectNode();
        if (value == null) return encoded.put("nullValue", "NULL_VALUE");
        if (value instanceof Boolean b) return encoded.put("booleanValue", b);
        if (value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long) {
            return encoded.put("integerValue", value.toString());
        }
        if (value instanceof Float || value instanceof Double) return encoded.put("doubleValue", ((Number) value).doubleValue());
        if (value instanceof Map<?, ?> map) {
            ObjectNode fields = mapper.createObjectNode();
            map.forEach((k, v) -> fields.set(String.valueOf(k), encode(v)));
            return encoded.set("mapValue", mapper.createObjectNode().set("fields", fields));
        }
        if (value instanceof Iterable<?> iterable) {
            ArrayNode values = mapper.createArrayNode();
            iterable.forEach(item -> values.add(encode(item)));
            return encoded.set("arrayValue", mapper.createObjectNode().set("values", values));
        }
        return encoded.put("stringValue", String.valueOf(value));
    }

    private Object decode(JsonNode node) {
        if (node.has("stringValue")) return node.get("stringValue").asText();
        if (node.has("integerValue")) return node.get("integerValue").asLong();
        if (node.has("doubleValue")) return node.get("doubleValue").asDouble();
        if (node.has("booleanValue")) return node.get("booleanValue").asBoolean();
        if (node.has("nullValue")) return null;
        if (node.has("arrayValue")) {
            JsonNode values = node.path("arrayValue").path("values");
            if (!values.isArray()) return List.of();
            java.util.ArrayList<Object> decoded = new java.util.ArrayList<>();
            values.forEach(item -> decoded.add(decode(item)));
            return decoded;
        }
        if (node.has("mapValue")) {
            Map<String, Object> map = new LinkedHashMap<>();
            Iterator<Map.Entry<String, JsonNode>> fields = node.path("mapValue").path("fields").fields();
            fields.forEachRemaining(entry -> map.put(entry.getKey(), decode(entry.getValue())));
            return map;
        }
        return null;
    }
}
