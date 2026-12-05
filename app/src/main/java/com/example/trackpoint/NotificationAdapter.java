package com.example.trackpoint;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackpoint.network.dto.NotificationLogDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(NotificationLogDto notification, int position);
    }

    private final List<NotificationLogDto> notifications;
    private final OnNotificationClickListener listener;

    public NotificationAdapter(List<NotificationLogDto> notifications, OnNotificationClickListener listener) {
        this.notifications = notifications;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification_log, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        NotificationLogDto item = notifications.get(position);

        holder.tvTitle.setText(item.getTitle());
        holder.tvMessage.setText(item.getMessage());

        String category = item.getCategory();
        if (category != null && !category.trim().isEmpty()) {
            holder.tvCategory.setText(category.replace("_", " "));
            holder.tvCategory.setVisibility(View.VISIBLE);
        } else {
            holder.tvCategory.setVisibility(View.GONE);
        }

        holder.tvTimestamp.setText(formatTimestamp(item.getTimestamp()));

        if (item.isRead()) {
            holder.layoutCardContainer.setBackgroundResource(R.drawable.notification_read);
            holder.tvTitle.setTypeface(null, Typeface.NORMAL);
            holder.viewRedDot.setVisibility(View.GONE);
        } else {
            holder.layoutCardContainer.setBackgroundResource(R.drawable.notification_unread);
            holder.tvTitle.setTypeface(null, Typeface.BOLD);
            holder.viewRedDot.setVisibility(View.VISIBLE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onNotificationClick(item, holder.getAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return notifications.size();
    }

    private static String formatTimestamp(String timestampStr) {
        if (timestampStr == null || timestampStr.trim().isEmpty()) return "";
        try {
            String cleanStr = timestampStr.replace("Z", "+00:00");
            if (cleanStr.contains(".")) {
                int dotIdx = cleanStr.indexOf(".");
                int endIdx = cleanStr.indexOf("+");
                if (endIdx > dotIdx) {
                    cleanStr = cleanStr.substring(0, dotIdx) + cleanStr.substring(endIdx);
                } else {
                    cleanStr = cleanStr.substring(0, dotIdx);
                }
            }

            SimpleDateFormat sdfInput = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            Date date = sdfInput.parse(cleanStr);
            if (date != null) {
                SimpleDateFormat sdfOutput = new SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault());
                return sdfOutput.format(date);
            }
        } catch (Exception e) {
            return timestampStr;
        }
        return timestampStr;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        LinearLayout layoutCardContainer;
        TextView tvCategory, tvTitle, tvMessage, tvTimestamp;
        View viewRedDot;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            layoutCardContainer = itemView.findViewById(R.id.layoutCardContainer);
            tvCategory = itemView.findViewById(R.id.tvCategory);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            viewRedDot = itemView.findViewById(R.id.viewRedDot);
        }
    }
}
