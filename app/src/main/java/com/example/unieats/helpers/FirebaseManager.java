package com.example.unieats.helpers;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class FirebaseManager {

    private static FirebaseManager instance;
    private final FirebaseAuth auth;
    private final FirebaseFirestore db;

    private FirebaseManager() {
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
    }

    public static synchronized FirebaseManager getInstance() {
        if (instance == null) {
            instance = new FirebaseManager();
        }
        return instance;
    }

    // --- AUTHENTICATION ---
    public FirebaseAuth getAuth() { return auth; }

    public FirebaseUser getCurrentUser() { return auth.getCurrentUser(); }

    public String getUid() {
        FirebaseUser u = auth.getCurrentUser();
        return u != null ? u.getUid() : null;
    }

    public boolean isLoggedIn() { return auth.getCurrentUser() != null; }

    // --- FIRESTORE COLLECTIONS ---
    public FirebaseFirestore getDb() { return db; }

    public CollectionReference getUsersRef() { return db.collection("users"); }

    public CollectionReference getCategoriesRef() { return db.collection("categories"); }

    public CollectionReference getRestaurantsRef() { return db.collection("restaurants"); }

    public CollectionReference getMenusRef(String restaurantId) {
        return getRestaurantsRef().document(restaurantId).collection("menus");
    }

    public CollectionReference getReviewsRef() { return db.collection("reviews"); }

    public CollectionReference getSavedRestaurantsRef(String userId) {
        return getUsersRef().document(userId).collection("saved_restaurants");
    }

    public CollectionReference getContributionsRef() { return db.collection("contributions"); }
}
