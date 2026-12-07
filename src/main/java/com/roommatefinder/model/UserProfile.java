package com.roommatefinder.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class UserProfile {
    private String id;
    private String userId;
    private String name;
    private String city;
    private String pets;
    private String allergies;
    private Integer rent;
    private Integer bedrooms;
    private String gender;
    private String photo;
    @JsonProperty("isComplete")
    private boolean complete;
    private String updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getPets() { return pets; }
    public void setPets(String pets) { this.pets = pets; }
    public String getAllergies() { return allergies; }
    public void setAllergies(String allergies) { this.allergies = allergies; }
    public Integer getRent() { return rent; }
    public void setRent(Integer rent) { this.rent = rent; }
    public Integer getBedrooms() { return bedrooms; }
    public void setBedrooms(Integer bedrooms) { this.bedrooms = bedrooms; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getPhoto() { return photo; }
    public void setPhoto(String photo) { this.photo = photo; }
    public boolean isComplete() { return complete; }
    public void setComplete(boolean complete) { this.complete = complete; }
    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}
