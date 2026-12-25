package com.example.unieats.activities.restaurants;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.unieats.R;
import com.example.unieats.adapters.ReviewAdapter;
import com.example.unieats.entities.Review;
import com.example.unieats.entities.User;
import com.example.unieats.helpers.DataRepository;

import java.util.List;

public class ReviewActivity extends AppCompatActivity {

    private ImageView tvBack;
    private TextView tvRestaurantName;
    private Button btnWriteReview;
    private RecyclerView rvReviews;
    private String restaurantId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_review);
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

        tvBack = findViewById(R.id.tvBack);
        tvRestaurantName = findViewById(R.id.tvRestaurantName);
        btnWriteReview = findViewById(R.id.btnWriteReview);
        rvReviews = findViewById(R.id.rvReviews);
        rvReviews.setLayoutManager(new LinearLayoutManager(this));

        String name = getIntent().getStringExtra("EXTRA_RESTAURANT_NAME");
        tvRestaurantName.setText(name != null ? name : "");

        tvBack.setOnClickListener(v -> finish());
        btnWriteReview.setOnClickListener(v -> {
            Intent intent = new Intent(ReviewActivity.this, WriteReviewActivity.class);
            intent.putExtra(DetailRestaurantActivity.EXTRA_RESTAURANT_ID, restaurantId);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (restaurantId == null) return;
        // The profile decides whether moderator actions show; reviews are listed even when it cannot be loaded.
        DataRepository.requireUser(new DataRepository.Callback<User>() {
            @Override
            public void onSuccess(User user) {
                loadReviews();
            }

            @Override
            public void onError(String message) {
                loadReviews();
            }
        });
    }

    private void loadReviews() {
        DataRepository.getReviewsForRestaurant(restaurantId, new DataRepository.Callback<List<Review>>() {
            @Override
            public void onSuccess(List<Review> reviews) {
                rvReviews.setAdapter(new ReviewAdapter(reviews));
                if (reviews.isEmpty()) {
                    Toast.makeText(ReviewActivity.this, "Chưa có đánh giá nào. Hãy là người đầu tiên!", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onError(String message) {
                Toast.makeText(ReviewActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
