package com.example.unieats.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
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
import com.example.unieats.helpers.TextHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class SearchFragment extends Fragment {

    private ImageView tvBack, tvClearQuery;
    private TextView tvResultCount, tvSortOrder;
    private EditText etSearchQuery;
    private RecyclerView rvSearchResults;

    private RestaurantAdapter adapter;
    private final List<Restaurant> fullList = new ArrayList<>();
    private final List<Restaurant> filteredList = new ArrayList<>();
    private boolean isAscending = true;
    private String initialQuery = "";

    public static SearchFragment newInstance(String initialQuery) {
        SearchFragment fragment = new SearchFragment();
        Bundle args = new Bundle();
        if (initialQuery != null) {
            args.putString("ARG_QUERY", initialQuery);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_search, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getArguments() != null) {
            initialQuery = getArguments().getString("ARG_QUERY", "");
        }

        initViews(view);
        setupData();
        setupListeners(view);

        if (initialQuery != null && !initialQuery.isEmpty()) {
            etSearchQuery.setText(initialQuery);
        }
    }

    private void initViews(View view) {
        tvBack = view.findViewById(R.id.tvBack);
        tvClearQuery = view.findViewById(R.id.tvClearQuery);
        tvResultCount = view.findViewById(R.id.tvResultCount);
        tvSortOrder = view.findViewById(R.id.tvSortOrder);
        etSearchQuery = view.findViewById(R.id.etSearchQuery);
        rvSearchResults = view.findViewById(R.id.rvSearchResults);

        rvSearchResults.setLayoutManager(new LinearLayoutManager(requireContext()));
    }

    private void setupData() {
        adapter = new RestaurantAdapter(filteredList);
        rvSearchResults.setAdapter(adapter);
        updateResultCount();

        DataRepository.getApprovedRestaurants(new DataRepository.Callback<List<Restaurant>>() {
            @Override
            public void onSuccess(List<Restaurant> result) {
                if (!isAdded()) return;
                LocationHelper.applyDistances(requireContext(), result);
                fullList.clear();
                fullList.addAll(result);
                filter(etSearchQuery.getText().toString());
                LocationHelper.requestFix(requireContext(), () -> {
                    if (!isAdded()) return;
                    LocationHelper.applyDistances(requireContext(), fullList);
                    filter(etSearchQuery.getText().toString());
                });
            }

            @Override
            public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String activeChipFilter = "";

    private void setupListeners(View view) {
        tvBack.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchTab(FooterHelper.Tab.HOME);
            }
        });

        tvClearQuery.setOnClickListener(v -> etSearchQuery.setText(""));

        etSearchQuery.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        tvSortOrder.setOnClickListener(v -> {
            isAscending = !isAscending;
            if (isAscending) {
                tvSortOrder.setText("Tăng dần (giá)");
                Toast.makeText(requireContext(), "Sắp xếp giá tăng dần", Toast.LENGTH_SHORT).show();
            } else {
                tvSortOrder.setText("Giảm dần (giá)");
                Toast.makeText(requireContext(), "Sắp xếp giá giảm dần", Toast.LENGTH_SHORT).show();
            }
            filter(etSearchQuery.getText().toString());
        });

        setupChipListeners(view);
    }

    private void setupChipListeners(View view) {
        TextView chip1 = view.findViewById(R.id.chip1);
        TextView chip2 = view.findViewById(R.id.chip2);
        TextView chip3 = view.findViewById(R.id.chip3);
        TextView chip4 = view.findViewById(R.id.chip4);
        TextView chip5 = view.findViewById(R.id.chip5);

        TextView[] chips = new TextView[]{chip1, chip2, chip3, chip4, chip5};
        for (TextView chip : chips) {
            if (chip != null) {
                chip.setOnClickListener(v -> {
                    String text = chip.getText().toString();
                    if (text.equalsIgnoreCase(activeChipFilter)) {
                        activeChipFilter = ""; // toggle off
                        chip.setBackgroundResource(R.drawable.bg_chip_normal);
                        chip.setTextColor(getResources().getColor(R.color.neutral_700, requireActivity().getTheme()));
                    } else {
                        activeChipFilter = text;
                        for (TextView c : chips) {
                            if (c != null) {
                                c.setBackgroundResource(R.drawable.bg_chip_normal);
                                c.setTextColor(getResources().getColor(R.color.neutral_700, requireActivity().getTheme()));
                            }
                        }
                        chip.setBackgroundResource(R.drawable.bg_chip_selected);
                        chip.setTextColor(getResources().getColor(R.color.orange_500, requireActivity().getTheme()));
                        if ((chip.getId() == R.id.chip3 || chip.getId() == R.id.chip5) // near me, 1 km
                                && LocationHelper.lastKnownLocation(requireContext()) == null) {
                            Toast.makeText(requireContext(), "Chưa xác định được vị trí của bạn, hãy bật định vị và cấp quyền", Toast.LENGTH_LONG).show();
                        }
                    }
                    filter(etSearchQuery.getText().toString());
                });
            }
        }
    }

    private void filter(String query) {
        filteredList.clear();
        String plainQuery = TextHelper.removeAccents(query).trim();

        for (Restaurant item : fullList) {
            // Text search match
            boolean matchesQuery = plainQuery.isEmpty() ||
                    TextHelper.removeAccents(item.getName()).contains(plainQuery) ||
                    TextHelper.removeAccents(item.getAddress()).contains(plainQuery) ||
                    TextHelper.removeAccents(item.getTag()).contains(plainQuery);

            if (!matchesQuery) continue;

            // Chip filter match
            boolean matchesChip = true;
            if (!activeChipFilter.isEmpty()) {
                String chipLower = activeChipFilter.toLowerCase(Locale.getDefault());
                if (chipLower.contains("giá tốt")) {
                    matchesChip = item.getPriceRangeMin() <= 35000;
                } else if (chipLower.contains("đánh giá cao")) {
                    matchesChip = Math.round(item.getRatingAvg() * 10) >= 45; // 4.5 as shown on the card
                } else if (chipLower.contains("1 km")) {
                    matchesChip = item.getDistanceMeters() >= 0 && item.getDistanceMeters() <= 1000;
                } else if (chipLower.contains("gần tôi")) {
                    matchesChip = item.getDistanceMeters() >= 0 && item.getDistanceMeters() <= 3000;
                } else if (chipLower.contains("đang mở")) {
                    matchesChip = item.isOpenNow();
                } else {
                    matchesChip = (item.getTag() != null && item.getTag().toLowerCase(Locale.getDefault()).contains(chipLower))
                            || (item.getName() != null && item.getName().toLowerCase(Locale.getDefault()).contains(chipLower));
                }
            }

            if (matchesChip) {
                filteredList.add(item);
            }
        }

        sortList();
        updateResultCount();
    }

    private void sortList() {
        Collections.sort(filteredList, new Comparator<Restaurant>() {
            @Override
            public int compare(Restaurant o1, Restaurant o2) {
                if (isAscending) {
                    return Double.compare(o1.getPriceRangeMin(), o2.getPriceRangeMin());
                } else {
                    return Double.compare(o2.getPriceRangeMin(), o1.getPriceRangeMin());
                }
            }
        });
        adapter.notifyDataSetChanged();
    }

    private void updateResultCount() {
        tvResultCount.setText(String.format(Locale.getDefault(), "%d quán phù hợp với bạn", filteredList.size()));
    }
}
