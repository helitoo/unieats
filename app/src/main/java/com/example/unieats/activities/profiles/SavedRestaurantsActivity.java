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
import com.example.unieats.entities.Restaurant;
import com.example.unieats.helpers.DataRepository;

import java.util.ArrayList;
import java.util.List;

public class SavedRestaurantsActivity extends AppCompatActivity {

    private ImageView tvBack;
    private RecyclerView rvSavedRestaurants;
    private RestaurantAdapter adapter;
    private final List<Restaurant> savedList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_saved_restaurants);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        setupSavedList();
        setupListeners();
        rvSavedRestaurants.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSaved();
    }

    private void initViews() {
        tvBack = findViewById(R.id.tvBack);
        rvSavedRestaurants = findViewById(R.id.rvSavedRestaurants);

        rvSavedRestaurants.setLayoutManager(new LinearLayoutManager(this));
    }

    private void setupSavedList() {
        adapter = new RestaurantAdapter(savedList, (restaurant, position) ->
                DataRepository.setSaved(restaurant.getRestaurantId(), false, new DataRepository.Callback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        int pos = savedList.indexOf(restaurant);
                        if (pos >= 0) {
                            savedList.remove(pos);
                            adapter.notifyItemRemoved(pos);
                        }
                        Toast.makeText(SavedRestaurantsActivity.this, String.format("Đã hủy lưu \"%s\"", restaurant.getName()), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String message) {
                        Toast.makeText(SavedRestaurantsActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                }));
    }

    private void loadSaved() {
        DataRepository.getSavedRestaurants(new DataRepository.Callback<List<Restaurant>>() {
            @Override
            public void onSuccess(List<Restaurant> list) {
                savedList.clear();
                savedList.addAll(list);
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(SavedRestaurantsActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupListeners() {
        tvBack.setOnClickListener(v -> finish());
    }
}
