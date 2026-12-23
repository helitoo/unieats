package com.example.unieats.activities.profiles;

import android.os.Bundle;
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
import com.example.unieats.adapters.RestaurantAdapter;
import com.example.unieats.adapters.ReviewShortAdapter;
import com.example.unieats.entities.Restaurant;
import com.example.unieats.entities.ReviewShort;
import com.example.unieats.entities.Review;
import com.example.unieats.helpers.DataRepository;
import com.example.unieats.helpers.FirebaseManager;

import java.util.ArrayList;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private ImageView tvBack;
    private TextView btnTabReviews, btnTabContributed;
    private RecyclerView rvHistoryList;

    private final List<ReviewShort> reviewShorts = new ArrayList<>();
    private final List<Restaurant> contributed = new ArrayList<>();
    private ReviewShortAdapter reviewShortAdapter;
    private RestaurantAdapter restaurantAdapter;
    private boolean isReviewTab = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_history);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        reviewShortAdapter = new ReviewShortAdapter(reviewShorts);
        restaurantAdapter = new RestaurantAdapter(contributed);
        setupListeners();
        switchTab(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);
        btnTabReviews = findViewById(R.id.btnTabReviews);
        btnTabContributed = findViewById(R.id.btnTabContributed);
        rvHistoryList = findViewById(R.id.rvHistoryList);

        rvHistoryList.setLayoutManager(new LinearLayoutManager(this));
    }

    private void loadData() {
        String uid = FirebaseManager.getInstance().getUid();
        if (uid == null) return;

        DataRepository.getReviewsByUser(uid, new DataRepository.Callback<List<Review>>() {
            @Override
            public void onSuccess(List<Review> reviews) {
                reviewShorts.clear();
                for (Review r : reviews) reviewShorts.add(r.toShort());
                reviewShortAdapter.notifyDataSetChanged();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(HistoryActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });

        DataRepository.getRestaurantsByCreator(uid, new DataRepository.Callback<List<Restaurant>>() {
            @Override
            public void onSuccess(List<Restaurant> list) {
                contributed.clear();
                // The card's tag chip shows moderation status of each contribution.
                for (Restaurant r : list) r.setTag(statusLabel(r.getStatus()));
                contributed.addAll(list);
                restaurantAdapter.notifyDataSetChanged();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(HistoryActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    static String statusLabel(String status) {
        if ("APPROVED".equalsIgnoreCase(status)) return "Đã duyệt";
        if ("REJECTED".equalsIgnoreCase(status)) return "Bị từ chối";
        if ("CLOSED".equalsIgnoreCase(status)) return "Đã đóng cửa";
        return "Chờ duyệt";
    }

    private void setupListeners() {
        tvBack.setOnClickListener(v -> finish());

        btnTabReviews.setOnClickListener(v -> switchTab(true));
        btnTabContributed.setOnClickListener(v -> switchTab(false));
    }

    private void switchTab(boolean reviews) {
        isReviewTab = reviews;
        int activeColor = getResources().getColor(R.color.orange_500, getTheme());
        int inactiveColor = getResources().getColor(R.color.neutral_700, getTheme());

        if (isReviewTab) {
            btnTabReviews.setBackgroundResource(R.drawable.bg_chip_selected);
            btnTabReviews.setTextColor(activeColor);

            btnTabContributed.setBackgroundResource(R.drawable.bg_chip_normal);
            btnTabContributed.setTextColor(inactiveColor);

            rvHistoryList.setAdapter(reviewShortAdapter);
        } else {
            btnTabContributed.setBackgroundResource(R.drawable.bg_chip_selected);
            btnTabContributed.setTextColor(activeColor);

            btnTabReviews.setBackgroundResource(R.drawable.bg_chip_normal);
            btnTabReviews.setTextColor(inactiveColor);

            rvHistoryList.setAdapter(restaurantAdapter);
        }
    }
}
