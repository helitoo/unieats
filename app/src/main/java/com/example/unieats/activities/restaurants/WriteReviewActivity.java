package com.example.unieats.activities.restaurants;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.unieats.R;
import com.example.unieats.entities.Restaurant;
import com.example.unieats.entities.Review;
import com.example.unieats.entities.ReviewPhoto;
import com.example.unieats.entities.User;
import com.example.unieats.helpers.CloudinaryManager;
import com.example.unieats.helpers.DataRepository;
import com.example.unieats.helpers.FirebaseManager;

import java.util.ArrayList;
import java.util.List;

public class WriteReviewActivity extends AppCompatActivity {

    public static final String EXTRA_REVIEW_ID = "EXTRA_REVIEW_ID";
    private static final int MAX_COMMENT = 1000;

    private ImageView tvBack, tvStar1, tvStar2, tvStar3, tvStar4, tvStar5;
    private TextView tvRestaurantName;
    private TextView[] photoBoxes;
    private EditText etReviewComment;
    private CheckBox cbShareSocial;
    private Button btnPostReview;
    private int selectedRating = 4;

    private String restaurantId;
    private Restaurant restaurant;
    private Review editingReview; // null when writing a new review

    // One slot per photo box: either an already-uploaded URL (String) or a newly picked Uri.
    private final Object[] photoSlots = new Object[3];
    private int pickingSlot = -1;

    private final ActivityResultLauncher<String> pickPhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && pickingSlot >= 0) {
                    photoSlots[pickingSlot] = uri;
                    renderPhotoBoxes();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_write_review);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        restaurantId = getIntent().getStringExtra(DetailRestaurantActivity.EXTRA_RESTAURANT_ID);
        if (restaurantId == null) {
            finish();
            return;
        }

        initViews();
        setupListeners();
        updateStarRating(selectedRating);
        btnPostReview.setEnabled(false); // until restaurant (and review being edited) are loaded
        DataRepository.requireUser(new DataRepository.Callback<User>() {
            @Override
            public void onSuccess(User user) {
                loadData();
            }

            @Override
            public void onError(String message) {
                fail(message);
            }
        });
    }

    private void fail(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);
        tvRestaurantName = findViewById(R.id.tvRestaurantName);
        tvStar1 = findViewById(R.id.tvStar1);
        tvStar2 = findViewById(R.id.tvStar2);
        tvStar3 = findViewById(R.id.tvStar3);
        tvStar4 = findViewById(R.id.tvStar4);
        tvStar5 = findViewById(R.id.tvStar5);
        photoBoxes = new TextView[]{findViewById(R.id.tvAddPhoto1), findViewById(R.id.tvAddPhoto2), findViewById(R.id.tvAddPhoto3)};
        etReviewComment = findViewById(R.id.etReviewComment);
        cbShareSocial = findViewById(R.id.cbShareSocial);
        btnPostReview = findViewById(R.id.btnPostReview);
    }

    private void loadData() {
        DataRepository.getRestaurant(restaurantId, new DataRepository.Callback<Restaurant>() {
            @Override
            public void onSuccess(Restaurant r) {
                restaurant = r;
                tvRestaurantName.setText(r.getName());
                DataRepository.Callback<Review> onReview = new DataRepository.Callback<Review>() {
                    @Override
                    public void onSuccess(Review review) {
                        if (review != null) {
                            startEditing(review);
                        } else if (!"APPROVED".equals(r.getStatus())) {
                            fail("Chỉ có thể đánh giá quán đã được duyệt");
                        } else {
                            btnPostReview.setEnabled(true);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        fail(message);
                    }
                };
                // One review per user and restaurant: "write" opens the existing one for editing.
                String reviewId = getIntent().getStringExtra(EXTRA_REVIEW_ID);
                if (reviewId != null) DataRepository.getReview(reviewId, onReview);
                else DataRepository.getMyReview(restaurantId, onReview);
            }

            @Override
            public void onError(String message) {
                fail(message);
            }
        });
    }

    private void startEditing(Review review) {
        editingReview = review;
        selectedRating = review.getRating();
        updateStarRating(selectedRating);
        etReviewComment.setText(review.getComment());
        List<ReviewPhoto> photos = review.getPhotos();
        for (int i = 0; i < photoSlots.length && i < photos.size(); i++) photoSlots[i] = photos.get(i).getPhotoUrl();
        renderPhotoBoxes();
        btnPostReview.setText("Cập nhật đánh giá");
        btnPostReview.setEnabled(true);
    }

    private void setupListeners() {
        tvBack.setOnClickListener(v -> finish());

        ImageView[] stars = new ImageView[]{tvStar1, tvStar2, tvStar3, tvStar4, tvStar5};
        for (int i = 0; i < stars.length; i++) {
            final int rating = i + 1;
            stars[i].setOnClickListener(v -> {
                selectedRating = rating;
                updateStarRating(selectedRating);
            });
        }

        for (int i = 0; i < photoBoxes.length; i++) {
            final int slot = i;
            photoBoxes[i].setOnClickListener(v -> {
                pickingSlot = slot;
                pickPhotoLauncher.launch("image/*");
            });
            photoBoxes[i].setOnLongClickListener(v -> {
                photoSlots[slot] = null;
                renderPhotoBoxes();
                return true;
            });
        }

        btnPostReview.setOnClickListener(v -> submit());
    }

    private void renderPhotoBoxes() {
        for (int i = 0; i < photoBoxes.length; i++) {
            boolean has = photoSlots[i] != null;
            photoBoxes[i].setText(has ? "✓ Ảnh " + (i + 1) : "⊕");
            photoBoxes[i].setTextColor(ContextCompat.getColor(this, has ? R.color.orange_500 : R.color.neutral_700));
        }
    }

    private void submit() {
        String comment = etReviewComment.getText().toString().trim();
        if (comment.isEmpty()) {
            etReviewComment.setError("Vui lòng nhập nội dung đánh giá!");
            return;
        }
        if (comment.length() > MAX_COMMENT) {
            etReviewComment.setError("Tối đa " + MAX_COMMENT + " ký tự");
            return;
        }
        User me = DataRepository.getCachedUser();
        String uid = FirebaseManager.getInstance().getUid();
        if (uid == null || me == null) {
            Toast.makeText(this, "Vui lòng đăng nhập lại", Toast.LENGTH_SHORT).show();
            return;
        }

        btnPostReview.setEnabled(false);
        btnPostReview.setText("Đang tải ảnh...");

        List<Uri> newUris = new ArrayList<>();
        for (Object o : photoSlots) if (o instanceof Uri) newUris.add((Uri) o);

        CloudinaryManager.uploadImages(this, newUris, "reviews", new CloudinaryManager.MultiUploadListener() {
            @Override
            public void onSuccess(List<String> uploaded) {
                List<ReviewPhoto> photos = new ArrayList<>();
                int next = 0;
                for (Object o : photoSlots) {
                    if (o instanceof String) photos.add(new ReviewPhoto((String) o));
                    else if (o instanceof Uri) photos.add(new ReviewPhoto(uploaded.get(next++)));
                }
                saveReview(uid, me, comment, photos);
            }

            @Override
            public void onError(String error) {
                resetButton();
                Toast.makeText(WriteReviewActivity.this, "Tải ảnh thất bại: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveReview(String uid, User me, String comment, List<ReviewPhoto> photos) {
        Review review = editingReview != null ? editingReview : new Review();
        review.setUserId(uid);
        review.setUserName(me.getName());
        review.setRestaurantId(restaurantId);
        review.setRestaurantName(restaurant.getName());
        review.setRestaurantAddress(restaurant.getAddress());
        review.setRating(selectedRating);
        review.setComment(comment);
        review.setPhotos(photos);

        btnPostReview.setText("Đang đăng...");
        DataRepository.saveReview(review, new DataRepository.Callback<Void>() {
            @Override
            public void onSuccess(Void result) {
                Toast.makeText(WriteReviewActivity.this, editingReview != null ? "Đã cập nhật đánh giá!" : "Đăng đánh giá thành công!", Toast.LENGTH_SHORT).show();
                if (cbShareSocial.isChecked()) shareReview(comment);
                finish();
            }

            @Override
            public void onError(String message) {
                resetButton();
                Toast.makeText(WriteReviewActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void shareReview(String comment) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, String.format("%s ★%d trên UniEats: \"%s\" — %s",
                restaurant.getName(), selectedRating, comment, restaurant.getAddress()));
        startActivity(Intent.createChooser(send, "Chia sẻ đánh giá"));
    }

    private void resetButton() {
        btnPostReview.setEnabled(true);
        btnPostReview.setText(editingReview != null ? "Cập nhật đánh giá" : "Đăng đánh giá");
    }

    private void updateStarRating(int rating) {
        ImageView[] stars = new ImageView[]{tvStar1, tvStar2, tvStar3, tvStar4, tvStar5};
        int orangeColor = ContextCompat.getColor(this, R.color.orange_500);
        int grayColor = ContextCompat.getColor(this, R.color.neutral_300);
        for (int i = 0; i < stars.length; i++) {
            stars[i].setImageResource(i < rating ? R.drawable.ic_star_filled : R.drawable.ic_star_outline);
            stars[i].setColorFilter(i < rating ? orangeColor : grayColor);
        }
    }
}
