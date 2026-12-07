package com.roommatefinder.model;

public record SearchFilters(String city, Integer maxRent, Integer bedrooms,
                            String pets, String allergies, String gender) {
}
