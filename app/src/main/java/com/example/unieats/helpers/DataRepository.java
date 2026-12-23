package com.example.unieats.helpers;

import com.example.unieats.entities.Category;
import com.example.unieats.entities.Contribution;
import com.example.unieats.entities.Restaurant;
import com.example.unieats.entities.Review;
import com.example.unieats.entities.User;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Single access point to Firestore for every screen (replaces the former in-memory MockData).
 * Results are delivered on the main thread by the Firebase SDK.
 */
public final class DataRepository {

    public interface Callback<T> {
        void onSuccess(T result);
        void onError(String message);
    }

    private static User currentUser;

    private DataRepository() {
    }

    private static FirebaseManager fm() {
        return FirebaseManager.getInstance();
    }

    // ------------------------------------------------------------------ SESSION / AUTH

    /** Profile of the signed-in user, cached after signIn/signUp/loadCurrentUser. */
    public static User getCachedUser() {
        return currentUser;
    }

    /** Reads users/{uid}; creates it if missing; rejects (and signs out) a disabled account. */
    public static void loadCurrentUser(Callback<User> cb) {
        FirebaseUser fu = fm().getCurrentUser();
        if (fu == null) {
            cb.onError("Chưa đăng nhập");
            return;
        }
        DocumentReference ref = fm().getUsersRef().document(fu.getUid());
        ref.get().addOnSuccessListener(doc -> {
            User user = doc.exists() ? doc.toObject(User.class) : null;
            if (user == null) {
                String name = fu.getDisplayName() != null ? fu.getDisplayName() : "Người dùng";
                User created = new User(fu.getUid(), name, fu.getEmail(), null, "USER");
                ref.set(created).addOnSuccessListener(v -> {
                    currentUser = created;
                    cb.onSuccess(created);
                }).addOnFailureListener(e -> cb.onError(message(e)));
                return;
            }
            user.setUserId(fu.getUid());
            if (!user.isActive()) {
                signOut();
                cb.onError("Tài khoản của bạn đã bị tạm dừng. Vui lòng liên hệ quản trị viên.");
                return;
            }
            currentUser = user;
            cb.onSuccess(user);
        }).addOnFailureListener(e -> cb.onError(message(e)));
    }

    public static void signIn(String email, String password, Callback<User> cb) {
        fm().getAuth().signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(r -> loadCurrentUser(cb))
                .addOnFailureListener(e -> cb.onError(message(e)));
    }

    public static void signUp(String name, String email, String password, Callback<User> cb) {
        fm().getAuth().createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(r -> {
                    String uid = r.getUser().getUid();
                    User user = new User(uid, name, email, null, "USER");
                    fm().getUsersRef().document(uid).set(user)
                            .addOnSuccessListener(v -> {
                                currentUser = user;
                                cb.onSuccess(user);
                            })
                            .addOnFailureListener(e -> cb.onError(message(e)));
                })
                .addOnFailureListener(e -> cb.onError(message(e)));
    }

    public static void sendPasswordReset(String email, Callback<Void> cb) {
        fm().getAuth().setLanguageCode("vi");
        fm().getAuth().sendPasswordResetEmail(email)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(message(e)));
    }

    public static void updateProfile(String name, String phone, Callback<User> cb) {
        String uid = fm().getUid();
        if (uid == null) {
            cb.onError("Chưa đăng nhập");
            return;
        }
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("phone", phone);
        data.put("updatedAt", System.currentTimeMillis());
        fm().getUsersRef().document(uid).update(data)
                .addOnSuccessListener(v -> {
                    if (currentUser != null) {
                        currentUser.setName(name);
                        currentUser.setPhone(phone);
                    }
                    cb.onSuccess(currentUser);
                })
                .addOnFailureListener(e -> cb.onError(message(e)));
    }

    public static void signOut() {
        currentUser = null;
        fm().getAuth().signOut();
    }

    // ------------------------------------------------------------------ CATEGORIES

    public static void getCategories(Callback<List<Category>> cb) {
        fm().getCategoriesRef().orderBy("categoryId").get()
                .addOnSuccessListener(snap -> cb.onSuccess(snap.toObjects(Category.class)))
                .addOnFailureListener(e -> cb.onError(message(e)));
    }

    // ------------------------------------------------------------------ RESTAURANTS

    /** Restaurants visible to everyone (status APPROVED). */
    public static void getApprovedRestaurants(Callback<List<Restaurant>> cb) {
        queryRestaurants(fm().getRestaurantsRef().whereEqualTo("status", "APPROVED"), cb);
    }

    /** Every restaurant, for moderation. */
    public static void getAllRestaurants(Callback<List<Restaurant>> cb) {
        queryRestaurants(fm().getRestaurantsRef(), cb);
    }

    /** Restaurants contributed by the given user, any status. */
    public static void getRestaurantsByCreator(String uid, Callback<List<Restaurant>> cb) {
        queryRestaurants(fm().getRestaurantsRef().whereEqualTo("createdBy", uid), cb);
    }

    private static void queryRestaurants(Query query, Callback<List<Restaurant>> cb) {
        query.get().addOnSuccessListener(snap -> {
            List<Restaurant> list = toRestaurants(snap);
            // Newest first; sorted here so no composite index is needed.
            Collections.sort(list, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
            cb.onSuccess(list);
        }).addOnFailureListener(e -> cb.onError(message(e)));
    }

    private static List<Restaurant> toRestaurants(QuerySnapshot snap) {
        List<Restaurant> list = new ArrayList<>();
        for (QueryDocumentSnapshot d : snap) {
            Restaurant r = d.toObject(Restaurant.class);
            r.setRestaurantId(d.getId());
            list.add(r);
        }
        return list;
    }

    public static void getRestaurant(String id, Callback<Restaurant> cb) {
        fm().getRestaurantsRef().document(id).get().addOnSuccessListener(doc -> {
            Restaurant r = doc.exists() ? doc.toObject(Restaurant.class) : null;
            if (r == null) {
                cb.onError("Quán ăn không tồn tại hoặc đã bị xóa");
                return;
            }
            r.setRestaurantId(doc.getId());
            cb.onSuccess(r);
        }).addOnFailureListener(e -> cb.onError(message(e)));
    }

    /** Moderation: changes the restaurant status and mirrors APPROVED/REJECTED onto its contribution. */
    public static void updateRestaurantStatus(String restaurantId, String status, Callback<Void> cb) {
        fm().getContributionsRef().whereEqualTo("restaurantId", restaurantId).get()
                .addOnSuccessListener(contribs -> {
                    WriteBatch batch = fm().getDb().batch();
                    batch.update(fm().getRestaurantsRef().document(restaurantId),
                            "status", status, "updatedAt", System.currentTimeMillis());
                    if ("APPROVED".equals(status) || "REJECTED".equals(status)) {
                        for (QueryDocumentSnapshot c : contribs) batch.update(c.getReference(), "status", status);
                    }
                    batch.commit().addOnSuccessListener(v -> cb.onSuccess(null))
                            .addOnFailureListener(e -> cb.onError(message(e)));
                })
                .addOnFailureListener(e -> cb.onError(message(e)));
    }

    /** Owner deletes their restaurant together with its reviews, menus and their contribution record. */
    public static void deleteRestaurant(String restaurantId, Callback<Void> cb) {
        DocumentReference ref = fm().getRestaurantsRef().document(restaurantId);
        Task<QuerySnapshot> reviews = fm().getReviewsRef().whereEqualTo("restaurantId", restaurantId).get();
        Task<QuerySnapshot> menus = fm().getMenusRef(restaurantId).get();
        // Owner-only path: filtering by userId is what lets security rules allow this query.
        Task<QuerySnapshot> contribs = fm().getContributionsRef().whereEqualTo("restaurantId", restaurantId)
                .whereEqualTo("userId", fm().getUid()).get();
        Tasks.whenAllSuccess(reviews, menus, contribs).addOnSuccessListener(results -> {
            WriteBatch batch = fm().getDb().batch();
            for (Object o : results) {
                for (DocumentSnapshot d : ((QuerySnapshot) o).getDocuments()) batch.delete(d.getReference());
            }
            batch.delete(ref);
            batch.commit().addOnSuccessListener(v -> cb.onSuccess(null))
                    .addOnFailureListener(e -> cb.onError(message(e)));
        }).addOnFailureListener(e -> cb.onError(message(e)));
    }

    /** Creates a PENDING restaurant and the contribution record pointing to it, atomically. */
    public static void contributeRestaurant(Restaurant restaurant, Contribution contribution, Callback<String> cb) {
        String uid = fm().getUid();
        if (uid == null) {
            cb.onError("Vui lòng đăng nhập để đóng góp");
            return;
        }
        long now = System.currentTimeMillis();
        DocumentReference rRef = fm().getRestaurantsRef().document();
        DocumentReference cRef = fm().getContributionsRef().document();
        restaurant.setRestaurantId(rRef.getId());
        restaurant.setStatus("PENDING");
        restaurant.setCreatedBy(uid);
        restaurant.setCreatedAt(now);
        restaurant.setUpdatedAt(now);
        contribution.setContributionId(cRef.getId());
        contribution.setRestaurantId(rRef.getId());
        contribution.setUserId(uid);
        contribution.setStatus("PENDING");
        contribution.setCreatedAt(now);

        WriteBatch batch = fm().getDb().batch();
        batch.set(rRef, restaurant);
        batch.set(cRef, contribution);
        batch.commit().addOnSuccessListener(v -> cb.onSuccess(rRef.getId()))
                .addOnFailureListener(e -> cb.onError(message(e)));
    }

    // ------------------------------------------------------------------ SAVED RESTAURANTS

    public static void isSaved(String restaurantId, Callback<Boolean> cb) {
        String uid = fm().getUid();
        if (uid == null) {
            cb.onSuccess(false);
            return;
        }
        fm().getSavedRestaurantsRef(uid).document(restaurantId).get()
                .addOnSuccessListener(doc -> cb.onSuccess(doc.exists()))
                .addOnFailureListener(e -> cb.onError(message(e)));
    }

    public static void setSaved(String restaurantId, boolean save, Callback<Void> cb) {
        String uid = fm().getUid();
        if (uid == null) {
            cb.onError("Vui lòng đăng nhập");
            return;
        }
        DocumentReference ref = fm().getSavedRestaurantsRef(uid).document(restaurantId);
        Task<Void> task;
        if (save) {
            Map<String, Object> data = new HashMap<>();
            data.put("restaurantId", restaurantId);
            data.put("createdAt", System.currentTimeMillis());
            task = ref.set(data);
        } else {
            task = ref.delete();
        }
        task.addOnSuccessListener(v -> cb.onSuccess(null)).addOnFailureListener(e -> cb.onError(message(e)));
    }

    /** Saved restaurants of the current user, most recently saved first; deleted restaurants are skipped. */
    public static void getSavedRestaurants(Callback<List<Restaurant>> cb) {
        String uid = fm().getUid();
        if (uid == null) {
            cb.onSuccess(new ArrayList<>());
            return;
        }
        fm().getSavedRestaurantsRef(uid).orderBy("createdAt", Query.Direction.DESCENDING).get()
                .addOnSuccessListener(saved -> {
                    List<Task<DocumentSnapshot>> gets = new ArrayList<>();
                    for (QueryDocumentSnapshot s : saved) gets.add(fm().getRestaurantsRef().document(s.getId()).get());
                    // whenAllComplete: a restaurant that became unreadable (rejected/deleted) is skipped, not fatal.
                    Tasks.whenAllComplete(gets).addOnSuccessListener(done -> {
                        List<Restaurant> list = new ArrayList<>();
                        for (Task<?> t : done) {
                            if (!t.isSuccessful()) continue;
                            DocumentSnapshot d = (DocumentSnapshot) t.getResult();
                            Restaurant r = d.exists() ? d.toObject(Restaurant.class) : null;
                            if (r == null) continue;
                            r.setRestaurantId(d.getId());
                            list.add(r);
                        }
                        cb.onSuccess(list);
                    }).addOnFailureListener(e -> cb.onError(message(e)));
                })
                .addOnFailureListener(e -> cb.onError(message(e)));
    }

    // ------------------------------------------------------------------ REVIEWS

    public static void getReviewsForRestaurant(String restaurantId, Callback<List<Review>> cb) {
        queryReviews(fm().getReviewsRef().whereEqualTo("restaurantId", restaurantId), cb);
    }

    public static void getReviewsByUser(String uid, Callback<List<Review>> cb) {
        queryReviews(fm().getReviewsRef().whereEqualTo("userId", uid), cb);
    }

    private static void queryReviews(Query query, Callback<List<Review>> cb) {
        query.get().addOnSuccessListener(snap -> {
            List<Review> list = new ArrayList<>();
            for (QueryDocumentSnapshot d : snap) {
                Review r = d.toObject(Review.class);
                r.setReviewId(d.getId());
                list.add(r);
            }
            Collections.sort(list, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
            cb.onSuccess(list);
        }).addOnFailureListener(e -> cb.onError(message(e)));
    }

    public static void getReview(String reviewId, Callback<Review> cb) {
        fm().getReviewsRef().document(reviewId).get().addOnSuccessListener(doc -> {
            Review r = doc.exists() ? doc.toObject(Review.class) : null;
            if (r == null) {
                cb.onError("Đánh giá không tồn tại");
                return;
            }
            r.setReviewId(doc.getId());
            cb.onSuccess(r);
        }).addOnFailureListener(e -> cb.onError(message(e)));
    }

    /**
     * Creates (reviewId == null) or updates a review and keeps the restaurant's
     * ratingAvg / reviewCount consistent in the same transaction.
     */
    public static void saveReview(Review review, Callback<Void> cb) {
        DocumentReference restRef = fm().getRestaurantsRef().document(review.getRestaurantId());
        boolean isNew = review.getReviewId() == null;
        DocumentReference revRef = isNew ? fm().getReviewsRef().document() : fm().getReviewsRef().document(review.getReviewId());
        long now = System.currentTimeMillis();

        fm().getDb().runTransaction(tx -> {
            DocumentSnapshot rest = tx.get(restRef);
            if (!rest.exists()) {
                throw new FirebaseFirestoreException("Quán ăn không tồn tại", FirebaseFirestoreException.Code.NOT_FOUND);
            }
            double avg = rest.getDouble("ratingAvg") != null ? rest.getDouble("ratingAvg") : 0;
            int count = rest.getLong("reviewCount") != null ? rest.getLong("reviewCount").intValue() : 0;

            if (isNew) {
                review.setReviewId(revRef.getId());
                review.setCreatedAt(now);
                review.setUpdatedAt(now);
                tx.set(revRef, review);
                tx.update(restRef, "ratingAvg", RatingMath.add(avg, count, review.getRating()), "reviewCount", count + 1);
            } else {
                DocumentSnapshot old = tx.get(revRef);
                if (!old.exists()) {
                    throw new FirebaseFirestoreException("Đánh giá không tồn tại", FirebaseFirestoreException.Code.NOT_FOUND);
                }
                int oldRating = old.getLong("rating") != null ? old.getLong("rating").intValue() : review.getRating();
                Map<String, Object> data = new HashMap<>();
                data.put("rating", review.getRating());
                data.put("comment", review.getComment());
                data.put("photos", review.getPhotos());
                data.put("updatedAt", now);
                tx.update(revRef, data);
                tx.update(restRef, "ratingAvg", RatingMath.edit(avg, count, oldRating, review.getRating()));
            }
            return null;
        }).addOnSuccessListener(v -> cb.onSuccess(null)).addOnFailureListener(e -> cb.onError(message(e)));
    }

    public static void deleteReview(Review review, Callback<Void> cb) {
        DocumentReference restRef = fm().getRestaurantsRef().document(review.getRestaurantId());
        DocumentReference revRef = fm().getReviewsRef().document(review.getReviewId());
        fm().getDb().runTransaction(tx -> {
            DocumentSnapshot rest = tx.get(restRef);
            DocumentSnapshot rev = tx.get(revRef);
            if (!rev.exists()) return null; // already gone
            if (rest.exists()) {
                double avg = rest.getDouble("ratingAvg") != null ? rest.getDouble("ratingAvg") : 0;
                int count = rest.getLong("reviewCount") != null ? rest.getLong("reviewCount").intValue() : 0;
                int rating = rev.getLong("rating") != null ? rev.getLong("rating").intValue() : 0;
                tx.update(restRef, "ratingAvg", RatingMath.remove(avg, count, rating), "reviewCount", Math.max(0, count - 1));
            }
            tx.delete(revRef);
            return null;
        }).addOnSuccessListener(v -> cb.onSuccess(null)).addOnFailureListener(e -> cb.onError(message(e)));
    }

    /** Toggles the current user's like; returns true when the review is now liked. */
    public static void toggleLike(Review review, Callback<Boolean> cb) {
        String uid = fm().getUid();
        if (uid == null) {
            cb.onError("Vui lòng đăng nhập");
            return;
        }
        DocumentReference ref = fm().getReviewsRef().document(review.getReviewId());
        boolean like = !review.getLikedBy().contains(uid);
        ref.update("likedBy", like ? FieldValue.arrayUnion(uid) : FieldValue.arrayRemove(uid),
                        "likeCount", FieldValue.increment(like ? 1 : -1))
                .addOnSuccessListener(v -> {
                    if (like) review.getLikedBy().add(uid);
                    else review.getLikedBy().remove(uid);
                    review.setLikeCount(Math.max(0, review.getLikeCount() + (like ? 1 : -1)));
                    cb.onSuccess(like);
                })
                .addOnFailureListener(e -> cb.onError(message(e)));
    }

    // ------------------------------------------------------------------ USERS (ADMIN)

    public static void getUsers(Callback<List<User>> cb) {
        fm().getUsersRef().get().addOnSuccessListener(snap -> {
            List<User> list = new ArrayList<>();
            for (QueryDocumentSnapshot d : snap) {
                User u = d.toObject(User.class);
                u.setUserId(d.getId());
                list.add(u);
            }
            Collections.sort(list, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
            cb.onSuccess(list);
        }).addOnFailureListener(e -> cb.onError(message(e)));
    }

    public static void setUserActive(String uid, boolean active, Callback<Void> cb) {
        fm().getUsersRef().document(uid).update("active", active, "updatedAt", System.currentTimeMillis())
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(message(e)));
    }

    // ------------------------------------------------------------------ ERRORS

    public static String message(Exception e) {
        if (e instanceof FirebaseAuthInvalidUserException) return "Tài khoản không tồn tại hoặc đã bị vô hiệu hóa";
        if (e instanceof FirebaseAuthInvalidCredentialsException) return "Email hoặc mật khẩu không đúng";
        if (e instanceof FirebaseAuthUserCollisionException) return "Email này đã được đăng ký";
        if (e instanceof FirebaseAuthWeakPasswordException) return "Mật khẩu quá yếu (tối thiểu 6 ký tự)";
        if (e instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code code = ((FirebaseFirestoreException) e).getCode();
            if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED) return "Bạn không có quyền thực hiện thao tác này";
            if (code == FirebaseFirestoreException.Code.UNAVAILABLE) return "Không có kết nối mạng, vui lòng thử lại";
        }
        return e.getMessage() != null ? e.getMessage() : "Đã xảy ra lỗi, vui lòng thử lại";
    }
}
