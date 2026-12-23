package com.example.unieats.entities;

import com.google.firebase.firestore.Exclude;

/** Firestore document: users/{userId}. */
public class User {
    public static final String STATUS_ACTIVE = "Đang hoạt động";
    public static final String STATUS_DISABLED = "Tạm dừng";

    private String userId;
    private String name;
    private String email;
    private String phone;
    private String role = "USER"; // USER, MODERATOR, ADMIN
    private String avatarUrl;
    private boolean active = true;
    private long createdAt;
    private long updatedAt;
    private boolean expanded = false;

    public User() {}

    public User(String userId, String name, String email, String phone, String role) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = createdAt;
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }

    @Exclude
    public String getStatus() { return active ? STATUS_ACTIVE : STATUS_DISABLED; }

    @Exclude
    public boolean isAdmin() { return "ADMIN".equalsIgnoreCase(role); }

    @Exclude
    public boolean isModerator() { return isAdmin() || "MODERATOR".equalsIgnoreCase(role); }

    @Exclude
    public boolean isExpanded() { return expanded; }
    @Exclude
    public void setExpanded(boolean expanded) { this.expanded = expanded; }
}
