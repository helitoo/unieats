package com.example.unieats.entities;

import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.List;

/** Firestore document: reviews/{reviewId}. Photos are embedded (review_photos). */
public class Review {
    private String reviewId;
    private String userId;
    private String userName;
    private String restaurantId;
    private String restaurantName;
    private String restaurantAddress;
    private int rating;
    private String comment;
    private int likeCount;
    private List<String> likedBy = new ArrayList<>();
    private long createdAt;
    private long updatedAt;
    private List<ReviewPhoto> photos = new ArrayList<>();

    public Review() {}

    public String getReviewId() { return reviewId; }
    public void setReviewId(String reviewId) { this.reviewId = reviewId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getRestaurantId() { return restaurantId; }
    public void setRestaurantId(String restaurantId) { this.restaurantId = restaurantId; }

    public String getRestaurantName() { return restaurantName; }
    public void setRestaurantName(String restaurantName) { this.restaurantName = restaurantName; }

    public String getRestaurantAddress() { return restaurantAddress; }
    public void setRestaurantAddress(String restaurantAddress) { this.restaurantAddress = restaurantAddress; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public int getLikeCount() { return likeCount; }
    public void setLikeCount(int likeCount) { this.likeCount = likeCount; }

    public List<String> getLikedBy() {
        if (likedBy == null) likedBy = new ArrayList<>();
        return likedBy;
    }
    public void setLikedBy(List<String> likedBy) { this.likedBy = likedBy; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    public List<ReviewPhoto> getPhotos() {
        if (photos == null) photos = new ArrayList<>();
        return photos;
    }
    public void setPhotos(List<ReviewPhoto> photos) { this.photos = photos; }

    @Exclude
    public ReviewShort toShort() {
        ReviewShort s = new ReviewShort(restaurantName, restaurantAddress, rating, comment);
        s.setReviewId(reviewId);
        s.setRestaurantId(restaurantId);
        return s;
    }
}
