package com.example.trackpoint.adapter;

import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackpoint.R;
import com.example.trackpoint.network.dto.NotificationDto;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(NotificationDto item);
    }

    private final List<NotificationDto> notifications;
    private final OnNotificationClickListener listener;

    public NotificationAdapter(List<NotificationDto> notifications, OnNotificationClickListener listener) {
        this.notifications = notifications;
        this.listener = listener;
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        NotificationDto item = notifications.get(position);
        holder.bind(item, listener);
    }

    @Override
    public int getItemCount() {
        return notifications != null ? notifications.size() : 0;
    }

    static class NotificationViewHolder extends RecyclerView.ViewHolder {

        LinearLayout cardNotification;
        ImageView imgNotifCategory;
        TextView tvNotifTitle, tvNotifTime, tvNotifMessage;
        View viewUnreadDot;

        public NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            cardNotification = itemView.findViewById(R.id.cardNotification);
            imgNotifCategory = itemView.findViewById(R.id.imgNotifCategory);
            tvNotifTitle = itemView.findViewById(R.id.tvNotifTitle);
            tvNotifTime = itemView.findViewById(R.id.tvNotifTime);
            tvNotifMessage = itemView.findViewById(R.id.tvNotifMessage);
            viewUnreadDot = itemView.findViewById(R.id.viewUnreadDot);
        }

        public void bind(NotificationDto item, OnNotificationClickListener listener) {
            if (item == null) return;

            if (tvNotifTitle != null) {
                tvNotifTitle.setText(item.getTitle() != null ? item.getTitle() : "TrackPoint Notification");
            }

            if (tvNotifMessage != null) {
                tvNotifMessage.setText(item.getMessage() != null ? item.getMessage() : "");
            }

            if (tvNotifTime != null) {
                tvNotifTime.setText(formatTimestamp(item.getTimestamp()));
            }

            // Unread vs Read visual styling
            if (!item.isRead()) {
                if (cardNotification != null) {
                    cardNotification.setBackgroundResource(R.drawable.action_card);
                    cardNotification.setAlpha(1.0f);
                }
                if (viewUnreadDot != null) viewUnreadDot.setVisibility(View.VISIBLE);
                if (tvNotifTitle != null) tvNotifTitle.setTypeface(null, Typeface.BOLD);
            } else {
                if (cardNotification != null) {
                    cardNotification.setBackgroundResource(R.drawable.action_card);
                    cardNotification.setAlpha(0.75f);
                }
                if (viewUnreadDot != null) viewUnreadDot.setVisibility(View.GONE);
                if (tvNotifTitle != null) tvNotifTitle.setTypeface(null, Typeface.NORMAL);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onNotificationClick(item);
            });
        }

        private String formatTimestamp(String rawTimestamp) {
            if (rawTimestamp == null || rawTimestamp.isEmpty()) return "";
            try {
                SimpleDateFormat inFmt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
                Date d = inFmt.parse(rawTimestamp);
                if (d != null) {
                    return new SimpleDateFormat("MMM d, h:mm a", Locale.US).format(d);
                }
            } catch (Exception ignored) {}
            return rawTimestamp;
        }
    }
}
