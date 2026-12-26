package com.example.unieats.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.unieats.R;
import com.example.unieats.activities.MainActivity;
import com.example.unieats.activities.restaurants.ContributeRestaurantActivity;
import com.example.unieats.adapters.CategoryAdapter;
import com.example.unieats.adapters.RestaurantAdapter;
import com.example.unieats.entities.Category;
import com.example.unieats.entities.Restaurant;
import com.example.unieats.helpers.FooterHelper;
import com.example.unieats.helpers.DataRepository;
import com.example.unieats.helpers.LocationHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HomeFragment extends Fragment {

    private View llSearchBar, llHotSectionHeader;
    private TextView tvAddRestaurant, tvSeeAllNearby;
    private RecyclerView rvCategories;
    private RecyclerView rvNearbyRestaurants;
    private RecyclerView rvHotRestaurants;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
        rvCategories.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvNearbyRestaurants.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvHotRestaurants.setLayoutManager(new LinearLayoutManager(requireContext()));
        setupListeners();
        loadCategories();
        loadRestaurants();
    }

    private void initViews(View view) {
        tvAddRestaurant = view.findViewById(R.id.tvAddRestaurant);
        tvSeeAllNearby = view.findViewById(R.id.tvSeeAllNearby);
        llSearchBar = view.findViewById(R.id.llSearchBar);
        llHotSectionHeader = view.findViewById(R.id.llHotSectionHeader);
        rvCategories = view.findViewById(R.id.rvCategories);
        rvNearbyRestaurants = view.findViewById(R.id.rvNearbyRestaurants);
        rvHotRestaurants = view.findViewById(R.id.rvHotRestaurants);
    }

    private void loadCategories() {
        DataRepository.getCategories(new DataRepository.Callback<List<Category>>() {
            @Override
            public void onSuccess(List<Category> categoryList) {
                if (!isAdded()) return;
                rvCategories.setAdapter(new CategoryAdapter(categoryList, category -> {
                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).switchTab(FooterHelper.Tab.SEARCH, category.getName());
                    }
                }));
            }

            @Override
            public void onError(String message) {
                showError(message);
            }
        });
    }

    private void loadRestaurants() {
        DataRepository.getApprovedRestaurants(new DataRepository.Callback<List<Restaurant>>() {
            @Override
            public void onSuccess(List<Restaurant> all) {
                if (!isAdded()) return;
                LocationHelper.applyDistances(requireContext(), all);
                LocationHelper.requestFix(requireContext(), () -> { if (isAdded()) loadRestaurants(); });

                // Nearby: closest first when location is known, otherwise newest first.
                List<Restaurant> nearby = new ArrayList<>(all);
                Collections.sort(nearby, (a, b) -> {
                    float da = a.getDistanceMeters(), db = b.getDistanceMeters();
                    if (da < 0 && db < 0) return 0;
                    if (da < 0) return 1;
                    if (db < 0) return -1;
                    return Float.compare(da, db);
                });
                rvNearbyRestaurants.setAdapter(new RestaurantAdapter(new ArrayList<>(nearby.subList(0, Math.min(3, nearby.size())))));

                List<Restaurant> hot = new ArrayList<>(all);
                Collections.sort(hot, TrendingFragment.HOT_ORDER);
                rvHotRestaurants.setAdapter(new RestaurantAdapter(new ArrayList<>(hot.subList(0, Math.min(5, hot.size())))));
            }

            @Override
            public void onError(String message) {
                showError(message);
            }
        });
    }

    private void showError(String message) {
        if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }

    private void setupListeners() {
        if (tvAddRestaurant != null) {
            tvAddRestaurant.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), ContributeRestaurantActivity.class);
                startActivity(intent);
            });
        }

        llSearchBar.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchTab(FooterHelper.Tab.SEARCH);
            }
        });

        View.OnClickListener openTrending = v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchTab(FooterHelper.Tab.TRENDING);
            }
        };

        if (tvSeeAllNearby != null) {
            tvSeeAllNearby.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).switchTab(FooterHelper.Tab.SEARCH);
                }
            });
        }

        if (llHotSectionHeader != null) {
            llHotSectionHeader.setOnClickListener(openTrending);
        }
    }
}
