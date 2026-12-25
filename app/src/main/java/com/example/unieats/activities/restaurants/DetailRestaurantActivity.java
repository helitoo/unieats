package com.example.unieats.activities.restaurants;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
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
import com.example.unieats.adapters.MenuAdapter;
import com.example.unieats.adapters.RestaurantImageAdapter;
import com.example.unieats.entities.Menu;
import com.example.unieats.entities.Restaurant;
import com.example.unieats.helpers.DataRepository;
import com.example.unieats.helpers.FooterHelper;
import com.example.unieats.helpers.ImageHelper;

import java.text.DecimalFormat;
import java.util.List;
import java.util.Locale;

public class DetailRestaurantActivity extends AppCompatActivity {

    public static final String EXTRA_RESTAURANT_ID = "EXTRA_RESTAURANT_ID";

    private ImageView tvBack, tvBookmark, ivCover;
    private TextView tvDetailName, tvDetailAddress, tvDetailOpeningTime, tvDetailPriceRange;
    private TextView tvRatingScore, tvReviewCountText, tvPhotosCount;
    private View cvRatingCard, llWriteReviewPrompt, llMenuSection;
    private Button btnSubmitReview, btnDirections;
    private RecyclerView rvAttachedPhotos, rvMenu;

    private String restaurantId;
    private Restaurant currentRestaurant;
    private boolean isSaved = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_detail_restaurant);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        restaurantId = getIntent().getStringExtra(EXTRA_RESTAURANT_ID);
        if (restaurantId == null || restaurantId.isEmpty()) {
            Toast.makeText(this, "Không tìm thấy quán ăn", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        FooterHelper.setupFooter(this, FooterHelper.Tab.HOME);
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (restaurantId != null) loadRestaurant(); // rating changes after writing a review
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);
        ivCover = findViewById(R.id.ivCover);
        tvBookmark = findViewById(R.id.tvBookmark);
        tvDetailName = findViewById(R.id.tvDetailName);
        tvDetailAddress = findViewById(R.id.tvDetailAddress);
        tvDetailOpeningTime = findViewById(R.id.tvDetailOpeningTime);
        tvDetailPriceRange = findViewById(R.id.tvDetailPriceRange);
        tvRatingScore = findViewById(R.id.tvRatingScore);
        tvReviewCountText = findViewById(R.id.tvReviewCountText);
        tvPhotosCount = findViewById(R.id.tvPhotosCount);
        cvRatingCard = findViewById(R.id.cvRatingCard);
        llWriteReviewPrompt = findViewById(R.id.llWriteReviewPrompt);
        btnSubmitReview = findViewById(R.id.btnSubmitReview);
        btnDirections = findViewById(R.id.btnDirections);
        rvAttachedPhotos = findViewById(R.id.rvAttachedPhotos);

        llMenuSection = findViewById(R.id.llMenuSection);
        rvMenu = findViewById(R.id.rvMenu);
        rvMenu.setLayoutManager(new LinearLayoutManager(this));

        rvAttachedPhotos.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
    }

    private void loadRestaurant() {
        DataRepository.getRestaurant(restaurantId, new DataRepository.Callback<Restaurant>() {
            @Override
            public void onSuccess(Restaurant r) {
                if (isDestroyed()) return; // Glide throws on a destroyed activity
                currentRestaurant = r;
                bindRestaurant(r);
            }

            @Override
            public void onError(String message) {
                Toast.makeText(DetailRestaurantActivity.this, message, Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        DataRepository.getMenus(restaurantId, new DataRepository.Callback<List<Menu>>() {
            @Override
            public void onSuccess(List<Menu> menus) {
                llMenuSection.setVisibility(menus.isEmpty() ? View.GONE : View.VISIBLE);
                rvMenu.setAdapter(new MenuAdapter(menus));
            }

            @Override
            public void onError(String message) {
                // The section stays hidden; getRestaurant above already reports connection problems.
            }
        });

        DataRepository.isSaved(restaurantId, new DataRepository.Callback<Boolean>() {
            @Override
            public void onSuccess(Boolean saved) {
                isSaved = saved;
                updateBookmarkIcon();
            }

            @Override
            public void onError(String message) {
            }
        });
    }

    private void bindRestaurant(Restaurant r) {
        tvDetailName.setText(r.getName());
        tvDetailAddress.setText(String.format("Địa chỉ: %s", r.getAddress() != null ? r.getAddress() : "Chưa cập nhật"));
        if (r.getOpeningTime() != null && r.getClosingTime() != null) {
            tvDetailOpeningTime.setText(String.format("Giờ mở cửa: %s - %s · %s", r.getOpeningTime(), r.getClosingTime(),
                    r.isOpenNow() ? "Đang mở" : "Đã đóng"));
        } else {
            tvDetailOpeningTime.setText("Giờ mở cửa: Chưa cập nhật");
        }
        DecimalFormat df = new DecimalFormat("#,###");
        tvDetailPriceRange.setText(String.format("Giá: %s - %s đ", df.format(r.getPriceRangeMin()), df.format(r.getPriceRangeMax())));
        tvRatingScore.setText(String.format(Locale.getDefault(), "%.1f", r.getRatingAvg()));
        tvReviewCountText.setText(String.format(Locale.getDefault(), "%d Đánh giá", r.getReviewCount()));
        ImageHelper.loadDrawable(ivCover, r.getCoverImageUrl());

        tvPhotosCount.setText(String.format(Locale.getDefault(), "%d ảnh đính kèm", r.getAttachedPhotos().size()));
        rvAttachedPhotos.setAdapter(new RestaurantImageAdapter(r.getAttachedPhotos()));

        // Reviews only make sense on published restaurants.
        boolean approved = "APPROVED".equalsIgnoreCase(r.getStatus());
        llWriteReviewPrompt.setVisibility(approved ? View.VISIBLE : View.GONE);
        btnSubmitReview.setVisibility(approved ? View.VISIBLE : View.GONE);
    }

    private void updateBookmarkIcon() {
        tvBookmark.setImageResource(isSaved ? R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark);
    }

    private void setupListeners() {
        tvBack.setOnClickListener(v -> finish());

        tvBookmark.setOnClickListener(v -> {
            boolean target = !isSaved;
            tvBookmark.setEnabled(false);
            DataRepository.setSaved(restaurantId, target, new DataRepository.Callback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    tvBookmark.setEnabled(true);
                    isSaved = target;
                    updateBookmarkIcon();
                    Toast.makeText(DetailRestaurantActivity.this, target ? "Đã lưu quán ăn thành công" : "Đã hủy lưu quán ăn", Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onError(String message) {
                    tvBookmark.setEnabled(true);
                    Toast.makeText(DetailRestaurantActivity.this, message, Toast.LENGTH_SHORT).show();
                }
            });
        });

        btnDirections.setOnClickListener(v -> openDirections());

        cvRatingCard.setOnClickListener(v -> {
            if (currentRestaurant == null) return;
            Intent intent = new Intent(DetailRestaurantActivity.this, ReviewActivity.class);
            intent.putExtra(EXTRA_RESTAURANT_ID, restaurantId);
            intent.putExtra("EXTRA_RESTAURANT_NAME", currentRestaurant.getName());
            startActivity(intent);
        });

        View.OnClickListener goToWriteReview = v -> {
            if (currentRestaurant == null) return;
            Intent intent = new Intent(DetailRestaurantActivity.this, WriteReviewActivity.class);
            intent.putExtra(EXTRA_RESTAURANT_ID, restaurantId);
            startActivity(intent);
        };
        llWriteReviewPrompt.setOnClickListener(goToWriteReview);
        btnSubmitReview.setOnClickListener(goToWriteReview);
    }

    private void openDirections() {
        if (currentRestaurant == null) return;
        Restaurant r = currentRestaurant;
        String destination = (r.getLatitude() != null && r.getLongitude() != null)
                ? r.getLatitude() + "," + r.getLongitude()
                : (r.getAddress() != null ? r.getAddress() : r.getName());

        Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(destination)));
        mapIntent.setPackage("com.google.android.apps.maps");
        try {
            startActivity(mapIntent);
        } catch (Exception e) {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + Uri.encode(destination))));
        }
    }
}
