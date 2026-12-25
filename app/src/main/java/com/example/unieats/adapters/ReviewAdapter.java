package com.example.unieats.adapters;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.unieats.R;
import com.example.unieats.activities.restaurants.DetailRestaurantActivity;
import com.example.unieats.activities.restaurants.WriteReviewActivity;
import com.example.unieats.entities.Review;
import com.example.unieats.entities.User;
import com.example.unieats.helpers.DataRepository;
import com.example.unieats.helpers.FirebaseManager;

import java.util.List;
import java.util.Locale;

public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.ViewHolder> {

    private final List<Review> reviewList;

    public ReviewAdapter(List<Review> reviewList) {
        this.reviewList = reviewList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_review, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Review item = reviewList.get(position);
        Context ctx = holder.itemView.getContext();
        String uid = FirebaseManager.getInstance().getUid();
        User me = DataRepository.getCachedUser();

        StringBuilder stars = new StringBuilder();
        for (int i = 0; i < 5; i++) stars.append(i < item.getRating() ? '★' : '☆');
        holder.tvUserName.setText(String.format("%s · %s", item.getUserName() != null ? item.getUserName() : "Người dùng", stars));
        holder.tvComment.setText(String.format("“%s”", item.getComment() != null ? item.getComment() : ""));

        // Like
        bindLike(holder, item, uid != null && item.getLikedBy().contains(uid));
        holder.tvLike.setOnClickListener(v -> {
            holder.tvLike.setEnabled(false);
            DataRepository.toggleLike(item, new DataRepository.Callback<Boolean>() {
                @Override
                public void onSuccess(Boolean liked) {
                    holder.tvLike.setEnabled(true);
                    int pos = reviewList.indexOf(item); // the holder may show another review by now
                    if (pos >= 0) notifyItemChanged(pos);
                }

                @Override
                public void onError(String message) {
                    holder.tvLike.setEnabled(true);
                    Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show();
                }
            });
        });

        // Photos
        if (!item.getPhotos().isEmpty()) {
            holder.rvReviewPhotos.setVisibility(View.VISIBLE);
            holder.rvReviewPhotos.setLayoutManager(new LinearLayoutManager(ctx, LinearLayoutManager.HORIZONTAL, false));
            holder.rvReviewPhotos.setAdapter(new ReviewPhotoAdapter(item.getPhotos()));
        } else {
            holder.rvReviewPhotos.setVisibility(View.GONE);
        }

        // Author: edit / delete own review
        boolean isAuthor = uid != null && uid.equals(item.getUserId());
        holder.llAuthorActions.setVisibility(isAuthor ? View.VISIBLE : View.GONE);
        holder.btnEditReview.setOnClickListener(v -> {
            Intent intent = new Intent(ctx, WriteReviewActivity.class);
            intent.putExtra(DetailRestaurantActivity.EXTRA_RESTAURANT_ID, item.getRestaurantId());
            intent.putExtra(WriteReviewActivity.EXTRA_REVIEW_ID, item.getReviewId());
            ctx.startActivity(intent);
        });
        holder.btnDeleteReview.setOnClickListener(v -> confirmDelete(holder, item, "Xóa đánh giá của bạn?"));

        // Moderator: remove someone else's inappropriate review
        boolean canModerate = !isAuthor && me != null && me.isModerator();
        holder.tvReason.setVisibility(View.GONE);
        holder.llAdminActions.setVisibility(canModerate ? View.VISIBLE : View.GONE);
        holder.btnHide.setVisibility(View.GONE);
        holder.btnWarn.setText("Xóa đánh giá vi phạm");
        holder.btnWarn.setOnClickListener(v -> confirmDelete(holder, item, "Xóa đánh giá vi phạm của " + item.getUserName() + "?"));
    }

    private void bindLike(ViewHolder holder, Review item, boolean liked) {
        Context ctx = holder.itemView.getContext();
        int color = ContextCompat.getColor(ctx, liked ? R.color.orange_500 : R.color.neutral_700);
        holder.tvLike.setBackgroundResource(liked ? R.drawable.bg_chip_selected : R.drawable.bg_chip_normal);
        holder.tvLike.setTextColor(color);
        TextViewCompat.setCompoundDrawableTintList(holder.tvLike, ColorStateList.valueOf(color));
        holder.tvLike.setText(String.format(Locale.getDefault(), "%d", item.getLikeCount()));
    }

    private void confirmDelete(ViewHolder holder, Review item, String message) {
        Context ctx = holder.itemView.getContext();
        new AlertDialog.Builder(ctx)
                .setTitle("Xác nhận xóa")
                .setMessage(message)
                .setPositiveButton("Xóa", (d, w) -> DataRepository.deleteReview(item, new DataRepository.Callback<Void>() {
                    @Override
                    public void onSuccess(Void result) {
                        int pos = reviewList.indexOf(item); // the holder may show another review by now
                        if (pos >= 0) {
                            reviewList.remove(pos);
                            notifyItemRemoved(pos);
                        }
                        Toast.makeText(ctx, "Đã xóa đánh giá", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String error) {
                        Toast.makeText(ctx, error, Toast.LENGTH_SHORT).show();
                    }
                }))
                .setNegativeButton("Hủy", null)
                .show();
    }

    @Override
    public int getItemCount() {
        return reviewList != null ? reviewList.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvUserName, tvComment, tvReason, tvLike;
        RecyclerView rvReviewPhotos;
        View llAdminActions, llAuthorActions;
        Button btnHide, btnWarn, btnEditReview, btnDeleteReview;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUserName = itemView.findViewById(R.id.tvUserName);
            tvComment = itemView.findViewById(R.id.tvComment);
            tvReason = itemView.findViewById(R.id.tvReason);
            tvLike = itemView.findViewById(R.id.tvLike);
            rvReviewPhotos = itemView.findViewById(R.id.rvReviewPhotos);
            llAdminActions = itemView.findViewById(R.id.llAdminActions);
            btnHide = itemView.findViewById(R.id.btnHide);
            btnWarn = itemView.findViewById(R.id.btnWarn);
            llAuthorActions = itemView.findViewById(R.id.llAuthorActions);
            btnEditReview = itemView.findViewById(R.id.btnEditReview);
            btnDeleteReview = itemView.findViewById(R.id.btnDeleteReview);
        }
    }
}
