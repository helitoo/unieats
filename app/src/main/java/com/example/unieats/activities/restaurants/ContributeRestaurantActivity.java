package com.example.unieats.activities.restaurants;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.location.Address;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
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
import com.example.unieats.entities.Category;
import com.example.unieats.entities.Contribution;
import com.example.unieats.entities.Restaurant;
import com.example.unieats.helpers.CloudinaryManager;
import com.example.unieats.helpers.DataRepository;
import com.example.unieats.helpers.LocationHelper;
import com.example.unieats.helpers.TextHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class ContributeRestaurantActivity extends AppCompatActivity {

    private static final int MAX_MENU_PHOTOS = 5;

    private ImageView tvBack;
    private TextView tvUploadCover, tvUploadMenu;
    private EditText etName, etAddress, etCategory, etPriceMin, etPriceMax, etOpeningTime, etClosingTime;
    private Button btnSubmit;
    private Uri coverUri = null;
    private final List<Uri> menuUris = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();
    private Category selectedCategory;

    private final ActivityResultLauncher<String> pickCoverLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    coverUri = uri;
                    tvUploadCover.setText("✓ Đã chọn ảnh bìa quán");
                    tvUploadCover.setTextColor(ContextCompat.getColor(this, R.color.orange_500));
                }
            });

    private final ActivityResultLauncher<String> pickMenuLauncher =
            registerForActivityResult(new ActivityResultContracts.GetMultipleContents(), uris -> {
                if (uris == null || uris.isEmpty()) return;
                menuUris.clear();
                menuUris.addAll(uris.subList(0, Math.min(uris.size(), MAX_MENU_PHOTOS)));
                tvUploadMenu.setText(String.format(Locale.getDefault(), "✓ Đã chọn %d ảnh thực đơn", menuUris.size()));
                tvUploadMenu.setTextColor(ContextCompat.getColor(this, R.color.orange_500));
                if (uris.size() > MAX_MENU_PHOTOS) {
                    Toast.makeText(this, "Chỉ lấy tối đa " + MAX_MENU_PHOTOS + " ảnh thực đơn", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_contribute_restaurant);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        setupListeners();
        loadCategories();
    }

    private void loadCategories() {
        DataRepository.getCategories(new DataRepository.Callback<List<Category>>() {
            @Override
            public void onSuccess(List<Category> result) {
                categories = result;
            }

            @Override
            public void onError(String message) {
                Toast.makeText(ContributeRestaurantActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);
        tvUploadCover = findViewById(R.id.tvUploadCover);
        tvUploadMenu = findViewById(R.id.tvUploadMenu);
        etName = findViewById(R.id.etName);
        etAddress = findViewById(R.id.etAddress);
        etCategory = findViewById(R.id.etCategory);
        etPriceMin = findViewById(R.id.etPriceMin);
        etPriceMax = findViewById(R.id.etPriceMax);
        etOpeningTime = findViewById(R.id.etOpeningTime);
        etClosingTime = findViewById(R.id.etClosingTime);
        btnSubmit = findViewById(R.id.btnSubmit);

        etCategory.setFocusable(false);
        etCategory.setClickable(true);
    }

    private void setupListeners() {
        tvBack.setOnClickListener(v -> finish());
        etCategory.setOnClickListener(v -> showCategorySelectionDialog());
        etOpeningTime.setOnClickListener(v -> pickTime(etOpeningTime, 7));
        etClosingTime.setOnClickListener(v -> pickTime(etClosingTime, 22));
        tvUploadCover.setOnClickListener(v -> pickCoverLauncher.launch("image/*"));
        tvUploadMenu.setOnClickListener(v -> pickMenuLauncher.launch("image/*"));
        btnSubmit.setOnClickListener(v -> submit());
    }

    private void pickTime(EditText target, int defaultHour) {
        new TimePickerDialog(this, (view, h, m) -> target.setText(String.format(Locale.US, "%02d:%02d", h, m)),
                defaultHour, 0, true).show();
    }

    private void showCategorySelectionDialog() {
        if (categories.isEmpty()) {
            Toast.makeText(this, "Đang tải danh mục, vui lòng thử lại", Toast.LENGTH_SHORT).show();
            loadCategories(); // the first load may have failed
            return;
        }
        String[] names = new String[categories.size()];
        for (int i = 0; i < names.length; i++) names[i] = categories.get(i).getName();
        new AlertDialog.Builder(this)
                .setTitle("Chọn danh mục món ăn")
                .setItems(names, (dialog, which) -> {
                    selectedCategory = categories.get(which);
                    etCategory.setText(names[which]);
                })
                .show();
    }

    private void submit() {
        String name = etName.getText().toString().trim();
        String address = etAddress.getText().toString().trim();
        String minStr = etPriceMin.getText().toString().trim();
        String maxStr = etPriceMax.getText().toString().trim();
        String opening = etOpeningTime.getText().toString().trim();
        String closing = etClosingTime.getText().toString().trim();

        if (name.length() < 2) {
            etName.setError("Vui lòng nhập tên quán");
            return;
        }
        if (address.length() < 5) {
            etAddress.setError("Vui lòng nhập địa chỉ chi tiết");
            return;
        }
        if (selectedCategory == null) {
            Toast.makeText(this, "Vui lòng chọn danh mục", Toast.LENGTH_SHORT).show();
            return;
        }
        double minPrice, maxPrice;
        try {
            minPrice = Double.parseDouble(minStr);
            maxPrice = Double.parseDouble(maxStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Vui lòng nhập khoảng giá", Toast.LENGTH_SHORT).show();
            return;
        }
        if (minPrice <= 0 || maxPrice < minPrice) {
            etPriceMax.setError("Giá cao nhất phải ≥ giá thấp nhất và > 0");
            return;
        }
        if (opening.isEmpty() || closing.isEmpty()) {
            Toast.makeText(this, "Vui lòng chọn giờ mở và đóng cửa", Toast.LENGTH_SHORT).show();
            return;
        }
        if (coverUri == null) {
            Toast.makeText(this, "Vui lòng chọn 1 ảnh bìa cho quán", Toast.LENGTH_SHORT).show();
            return;
        }

        Restaurant r = new Restaurant();
        r.setName(name);
        r.setSlug(slugify(name));
        r.setAddress(address);
        r.setPriceRangeMin(minPrice);
        r.setPriceRangeMax(maxPrice);
        r.setOpeningTime(opening);
        r.setClosingTime(closing);
        r.setTag(selectedCategory.getName());
        r.setCategoryIds(new ArrayList<>(Collections.singletonList(selectedCategory.getCategoryId())));

        setBusy("Đang xác định vị trí...");
        LocationHelper.geocode(this, address, place -> {
            if (place != null) {
                r.setLatitude(place.getLatitude());
                r.setLongitude(place.getLongitude());
            }
            uploadAndSave(r, place);
        });
    }

    private void uploadAndSave(Restaurant r, Address place) {
        setBusy("Đang tải ảnh lên...");
        List<Uri> all = new ArrayList<>();
        all.add(coverUri);
        all.addAll(menuUris);
        CloudinaryManager.uploadImages(this, all, "restaurants", new CloudinaryManager.MultiUploadListener() {
            @Override
            public void onSuccess(List<String> urls) {
                r.setCoverImageUrl(urls.get(0));
                r.setAttachedPhotos(new ArrayList<>(urls.subList(1, urls.size())));

                Contribution c = new Contribution();
                c.setRestaurantName(r.getName());
                c.setAddress(r.getAddress());
                c.setLatitude(r.getLatitude());
                c.setLongitude(r.getLongitude());
                c.setCoverImageUrl(r.getCoverImageUrl());
                c.setMenuImages(r.getAttachedPhotos());
                c.setNote(place == null ? "Chưa xác định được tọa độ từ địa chỉ" : null);

                setBusy("Đang gửi...");
                DataRepository.contributeRestaurant(r, c, new DataRepository.Callback<String>() {
                    @Override
                    public void onSuccess(String id) {
                        Toast.makeText(ContributeRestaurantActivity.this,
                                "Đã gửi đóng góp thành công! Quán đang chờ kiểm duyệt.", Toast.LENGTH_LONG).show();
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        setIdle();
                        Toast.makeText(ContributeRestaurantActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onError(String error) {
                setIdle();
                Toast.makeText(ContributeRestaurantActivity.this, "Tải ảnh thất bại: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setBusy(String label) {
        btnSubmit.setEnabled(false);
        btnSubmit.setText(label);
    }

    private void setIdle() {
        btnSubmit.setEnabled(true);
        btnSubmit.setText("Gửi duyệt");
    }

    static String slugify(String text) {
        String s = TextHelper.removeAccents(text).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return s + "-" + Long.toString(System.currentTimeMillis() % 100000, 36);
    }
}
