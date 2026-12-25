package com.example.unieats.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.unieats.R;
import com.example.unieats.entities.User;
import com.example.unieats.helpers.DataRepository;
import com.example.unieats.helpers.FirebaseManager;

import java.util.List;

public class ManageUserAdapter extends RecyclerView.Adapter<ManageUserAdapter.ViewHolder> {

    public interface OnUserChangedListener {
        void onUserChanged();
    }

    private final List<User> userList;
    private final OnUserChangedListener changedListener;

    public ManageUserAdapter(List<User> userList, OnUserChangedListener changedListener) {
        this.userList = userList;
        this.changedListener = changedListener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user_manage, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        User user = userList.get(position);

        holder.tvUserName.setText(user.getName() != null ? user.getName() : "Người dùng");
        
        String roleStr = user.isAdmin() ? "Quản trị viên" : user.isModerator() ? "Kiểm duyệt viên" : "Người dùng";
        String statusStr = user.getStatus();

        holder.tvUserRoleStatus.setText(String.format("%s · %s", roleStr, statusStr));

        holder.tvUserEmail.setText(String.format("Email: %s", user.getEmail() != null ? user.getEmail() : "N/A"));
        holder.tvUserPhone.setText(String.format("Số điện thoại: %s", user.getPhone() != null && !user.getPhone().isEmpty() ? user.getPhone() : "Chưa cập nhật"));
        holder.tvUserRoleDetail.setText(String.format("Vai trò: %s", roleStr));

        // Update active/inactive state UI
        if (user.isActive()) {
            holder.tvStatusBadge.setText("Đang hoạt động");
            holder.tvStatusBadge.setTextColor(Color.parseColor("#16A34A"));
            holder.btnToggleStatus.setText("Tạm dừng");
            holder.btnToggleStatus.setBackgroundResource(R.drawable.bg_button_orange);
            holder.btnToggleStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.neutral_0));
        } else {
            holder.tvStatusBadge.setText("Tạm dừng");
            holder.tvStatusBadge.setTextColor(Color.parseColor("#DC2626"));
            holder.btnToggleStatus.setText("Kích hoạt");
            holder.btnToggleStatus.setBackgroundResource(R.drawable.bg_button_google);
            holder.btnToggleStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.orange_500));
        }

        // Expandable visibility
        if (user.isExpanded()) {
            holder.llExpandableDetail.setVisibility(View.VISIBLE);
            holder.ivChevron.setImageResource(R.drawable.ic_chevron_down);
        } else {
            holder.llExpandableDetail.setVisibility(View.GONE);
            holder.ivChevron.setImageResource(R.drawable.ic_chevron_right);
        }

        // Toggle Expand
        holder.llHeader.setOnClickListener(v -> {
            int pos = holder.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                user.setExpanded(!user.isExpanded());
                notifyItemChanged(pos);
            }
        });

        // Toggle Status (persisted). Admins cannot lock their own account.
        boolean isMe = user.getUserId() != null && user.getUserId().equals(FirebaseManager.getInstance().getUid());
        holder.btnToggleStatus.setVisibility(isMe ? View.GONE : View.VISIBLE);
        holder.btnToggleStatus.setOnClickListener(v -> {
            boolean target = !user.isActive();
            holder.btnToggleStatus.setEnabled(false);
            DataRepository.setUserActive(user.getUserId(), target, new DataRepository.Callback<Void>() {
                @Override
                public void onSuccess(Void result) {
                    holder.btnToggleStatus.setEnabled(true);
                    user.setActive(target);
                    int pos = userList.indexOf(user); // the holder may show another user by now
                    if (pos >= 0) notifyItemChanged(pos);
                    if (changedListener != null) changedListener.onUserChanged();
                }

                @Override
                public void onError(String message) {
                    holder.btnToggleStatus.setEnabled(true);
                    Toast.makeText(v.getContext(), message, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    @Override
    public int getItemCount() {
        return userList != null ? userList.size() : 0;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        LinearLayout llHeader, llExpandableDetail;
        TextView tvUserName, tvUserRoleStatus, tvStatusBadge;
        TextView tvUserEmail, tvUserPhone, tvUserRoleDetail;
        ImageView ivChevron;
        Button btnToggleStatus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            llHeader = itemView.findViewById(R.id.llHeader);
            llExpandableDetail = itemView.findViewById(R.id.llExpandableDetail);
            tvUserName = itemView.findViewById(R.id.tvUserName);
            tvUserRoleStatus = itemView.findViewById(R.id.tvUserRoleStatus);
            tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
            tvUserEmail = itemView.findViewById(R.id.tvUserEmail);
            tvUserPhone = itemView.findViewById(R.id.tvUserPhone);
            tvUserRoleDetail = itemView.findViewById(R.id.tvUserRoleDetail);
            ivChevron = itemView.findViewById(R.id.ivChevron);
            btnToggleStatus = itemView.findViewById(R.id.btnToggleStatus);
        }
    }
}
