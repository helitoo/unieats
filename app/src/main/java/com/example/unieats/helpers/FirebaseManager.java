package com.example.unieats.helpers;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class FirebaseManager {

    public static final String OFFLINE_MESSAGE = "Không có kết nối mạng, vui lòng thử lại";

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

    /** Without a network, Firestore and Cloudinary queue the work and never call back, so callers must fail fast. */
    public static boolean isOffline() {
        ConnectivityManager cm = (ConnectivityManager) FirebaseApp.getInstance().getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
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
