package com.example.unieats.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.unieats.R;
import com.example.unieats.activities.MainActivity;
import com.example.unieats.adapters.RestaurantAdapter;
import com.example.unieats.entities.Restaurant;
import com.example.unieats.helpers.FooterHelper;
import com.example.unieats.helpers.DataRepository;
import com.example.unieats.helpers.LocationHelper;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class TrendingFragment extends Fragment {

    /** Most-reviewed first, then best rated. */
    public static final Comparator<Restaurant> HOT_ORDER = (a, b) -> {
        int c = Integer.compare(b.getReviewCount(), a.getReviewCount());
        return c != 0 ? c : Double.compare(b.getRatingAvg(), a.getRatingAvg());
    };

    private ImageView tvBack, tvHeaderSearchIcon;
    private RecyclerView rvHotRestaurants;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_trending, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
        setupHotRestaurants();
        setupListeners();
    }

    private void initViews(View view) {
        tvBack = view.findViewById(R.id.tvBack);
        tvHeaderSearchIcon = view.findViewById(R.id.tvHeaderSearchIcon);
        rvHotRestaurants = view.findViewById(R.id.rvHotRestaurants);

        rvHotRestaurants.setLayoutManager(new LinearLayoutManager(requireContext()));
    }

    private void setupHotRestaurants() {
        DataRepository.getApprovedRestaurants(new DataRepository.Callback<List<Restaurant>>() {
            @Override
            public void onSuccess(List<Restaurant> list) {
                if (!isAdded()) return;
                LocationHelper.applyDistances(requireContext(), list);
                Collections.sort(list, HOT_ORDER);
                rvHotRestaurants.setAdapter(new RestaurantAdapter(list));
            }

            @Override
            public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupListeners() {
        tvBack.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchTab(FooterHelper.Tab.HOME);
            }
        });

        tvHeaderSearchIcon.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchTab(FooterHelper.Tab.SEARCH);
            }
        });
    }
}
