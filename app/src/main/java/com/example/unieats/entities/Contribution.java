package com.example.unieats.entities;

import java.util.ArrayList;
import java.util.List;

/** Firestore document: contributions/{contributionId}. Links to the PENDING restaurant it created. */
public class Contribution {
    private String contributionId;
    private String userId;
    private String restaurantId;
    private String restaurantName;
    private String address;
    private Double latitude;
    private Double longitude;
    private String coverImageUrl;
    private List<String> menuImages = new ArrayList<>();
    private String note;
    private String status = "PENDING"; // PENDING, APPROVED, REJECTED
    private long createdAt;

    public Contribution() {}

    public String getContributionId() { return contributionId; }
    public void setContributionId(String contributionId) { this.contributionId = contributionId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getRestaurantId() { return restaurantId; }
    public void setRestaurantId(String restaurantId) { this.restaurantId = restaurantId; }

    public String getRestaurantName() { return restaurantName; }
    public void setRestaurantName(String restaurantName) { this.restaurantName = restaurantName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public String getCoverImageUrl() { return coverImageUrl; }
    public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }

    public List<String> getMenuImages() { return menuImages; }
    public void setMenuImages(List<String> menuImages) { this.menuImages = menuImages; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
