package com.example.unieats.entities;

import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Firestore document: restaurants/{restaurantId}. */
public class Restaurant {
    private String restaurantId;
    private String name;
    private String slug;
    private String address;
    private Double latitude;
    private Double longitude;
    private double priceRangeMin;
    private double priceRangeMax;
    private String openingTime;
    private String closingTime;
    private double ratingAvg;
    private int reviewCount;
    private String coverImageUrl;
    private String status = "PENDING"; // PENDING, APPROVED, REJECTED, CLOSED
    private String createdBy;
    private long createdAt;
    private long updatedAt;
    private List<Integer> categoryIds = new ArrayList<>();
    // Category name shown as a chip on cards.
    private String tag;
    // Menu and space photos (Cloudinary URLs).
    private List<String> attachedPhotos = new ArrayList<>();

    // UI-only
    private String distance;
    private float distanceMeters = -1;
    private boolean expanded = false;

    public Restaurant() {}

    public String getRestaurantId() { return restaurantId; }
    public void setRestaurantId(String restaurantId) { this.restaurantId = restaurantId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public double getPriceRangeMin() { return priceRangeMin; }
    public void setPriceRangeMin(double priceRangeMin) { this.priceRangeMin = priceRangeMin; }

    public double getPriceRangeMax() { return priceRangeMax; }
    public void setPriceRangeMax(double priceRangeMax) { this.priceRangeMax = priceRangeMax; }

    public String getOpeningTime() { return openingTime; }
    public void setOpeningTime(String openingTime) { this.openingTime = openingTime; }

    public String getClosingTime() { return closingTime; }
    public void setClosingTime(String closingTime) { this.closingTime = closingTime; }

    public double getRatingAvg() { return ratingAvg; }
    public void setRatingAvg(double ratingAvg) { this.ratingAvg = ratingAvg; }

    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }

    public String getCoverImageUrl() { return coverImageUrl; }
    public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public List<Integer> getCategoryIds() {
        if (categoryIds == null) categoryIds = new ArrayList<>();
        return categoryIds;
    }
    public void setCategoryIds(List<Integer> categoryIds) { this.categoryIds = categoryIds; }

    public String getTag() { return tag; }
    public void setTag(String tag) { this.tag = tag; }

    public List<String> getAttachedPhotos() {
        if (attachedPhotos == null) attachedPhotos = new ArrayList<>();
        return attachedPhotos;
    }
    public void setAttachedPhotos(List<String> attachedPhotos) { this.attachedPhotos = attachedPhotos; }

    @Exclude public String getDistance() { return distance; }
    @Exclude public void setDistance(String distance) { this.distance = distance; }

    @Exclude public float getDistanceMeters() { return distanceMeters; }
    @Exclude public void setDistanceMeters(float distanceMeters) { this.distanceMeters = distanceMeters; }

    @Exclude public boolean isExpanded() { return expanded; }
    @Exclude public void setExpanded(boolean expanded) { this.expanded = expanded; }

    /** True when the current local time is inside opening–closing (handles overnight hours). */
    @Exclude
    public boolean isOpenNow() {
        if ("CLOSED".equalsIgnoreCase(status)) return false;
        int open = toMinutes(openingTime), close = toMinutes(closingTime);
        if (open < 0 || close < 0) return true; // no hours recorded: don't hide it
        Calendar c = Calendar.getInstance();
        int now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        return isOpenAt(open, close, now);
    }

    /** Minutes since midnight. Equal opening and closing times mean open around the clock. */
    public static boolean isOpenAt(int open, int close, int now) {
        return open < close ? (now >= open && now < close) : (now >= open || now < close);
    }

    static int toMinutes(String hhmm) {
        if (hhmm == null) return -1;
        String[] p = hhmm.trim().split(":");
        if (p.length != 2) return -1;
        try {
            int h = Integer.parseInt(p[0]), m = Integer.parseInt(p[1]);
            return (h < 0 || h > 23 || m < 0 || m > 59) ? -1 : h * 60 + m;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
