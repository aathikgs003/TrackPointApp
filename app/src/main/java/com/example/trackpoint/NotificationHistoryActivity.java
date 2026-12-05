package com.example.trackpoint;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackpoint.network.dto.GenericResponseDto;
import com.example.trackpoint.network.dto.NotificationLogDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.ArrayList;
import java.util.List;

public class NotificationHistoryActivity extends AppCompatActivity {

    private ImageView btnBack;
    private TextView tvUnreadCount, btnMarkAllRead, tvEmptyNotifications;
    private RecyclerView rvNotifications;

    private TrackPointRepository repository;
    private NotificationAdapter adapter;
    private final List<NotificationLogDto> notificationList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        repository = TrackPointRepository.getInstance(this);

        btnBack = findViewById(R.id.btnBack);
        tvUnreadCount = findViewById(R.id.tvUnreadCount);
        btnMarkAllRead = findViewById(R.id.btnMarkAllRead);
        tvEmptyNotifications = findViewById(R.id.tvEmptyNotifications);
        rvNotifications = findViewById(R.id.rvNotifications);

        if (btnBack != null) btnBack.setOnClickListener(v -> finish());

        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter(notificationList, (notification, position) -> {
            if (!notification.isRead()) {
                notification.setRead(true);
                adapter.notifyItemChanged(position);
                updateUnreadSummary();

                if (notification.getId() != null) {
                    repository.markNotificationAsRead(notification.getId(), null);
                }
            }
        });
        rvNotifications.setAdapter(adapter);

        if (btnMarkAllRead != null) {
            btnMarkAllRead.setOnClickListener(v -> markAllAsRead());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotificationHistory();
    }

    private void loadNotificationHistory() {
        repository.getNotificationHistory(new TrackPointRepository.RepositoryCallback<List<NotificationLogDto>>() {
            @Override
            public void onSuccess(List<NotificationLogDto> result) {
                notificationList.clear();
                if (result != null) {
                    notificationList.addAll(result);
                }
                adapter.notifyDataSetChanged();
                updateUnreadSummary();

                if (notificationList.isEmpty()) {
                    if (tvEmptyNotifications != null) tvEmptyNotifications.setVisibility(View.VISIBLE);
                    rvNotifications.setVisibility(View.GONE);
                } else {
                    if (tvEmptyNotifications != null) tvEmptyNotifications.setVisibility(View.GONE);
                    rvNotifications.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(Exception e) {
                if (notificationList.isEmpty()) {
                    if (tvEmptyNotifications != null) tvEmptyNotifications.setVisibility(View.VISIBLE);
                    rvNotifications.setVisibility(View.GONE);
                }
            }
        });
    }

    private void markAllAsRead() {
        for (NotificationLogDto dto : notificationList) {
            dto.setRead(true);
        }
        adapter.notifyDataSetChanged();
        updateUnreadSummary();

        repository.markAllNotificationsAsRead(new TrackPointRepository.RepositoryCallback<GenericResponseDto>() {
            @Override
            public void onSuccess(GenericResponseDto result) {
                Toast.makeText(NotificationHistoryActivity.this, "All notifications marked as read", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(NotificationHistoryActivity.this, "Failed to mark all as read", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateUnreadSummary() {
        int unread = 0;
        for (NotificationLogDto dto : notificationList) {
            if (!dto.isRead()) unread++;
        }

        if (tvUnreadCount != null) {
            tvUnreadCount.setText(unread + " Unread Notifications");
        }
    }
}
