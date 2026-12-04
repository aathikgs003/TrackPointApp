package com.example.trackpoint;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackpoint.adapter.NotificationAdapter;
import com.example.trackpoint.network.dto.GenericResponseDto;
import com.example.trackpoint.network.dto.NotificationDto;
import com.example.trackpoint.repository.TrackPointRepository;

import java.util.ArrayList;
import java.util.List;

public class NotificationHistoryActivity extends AppCompatActivity implements NotificationAdapter.OnNotificationClickListener {

    ImageView btnBack;
    TextView btnMarkAllRead, tvEmptyNotifications;
    RecyclerView recyclerViewNotifications;
    ProgressBar progressBarLoading;

    NotificationAdapter adapter;
    List<NotificationDto> notificationList = new ArrayList<>();
    TrackPointRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.parseColor("#4935B8"));
        WindowCompat.getInsetsController(
                getWindow(),
                getWindow().getDecorView()
        ).setAppearanceLightStatusBars(false);

        setContentView(R.layout.activity_notification_history);

        repository = TrackPointRepository.getInstance(this);

        btnBack = findViewById(R.id.btnBack);
        btnMarkAllRead = findViewById(R.id.btnMarkAllRead);
        tvEmptyNotifications = findViewById(R.id.tvEmptyNotifications);
        recyclerViewNotifications = findViewById(R.id.recyclerViewNotifications);
        progressBarLoading = findViewById(R.id.progressBarLoading);

        btnBack.setOnClickListener(v -> finish());

        recyclerViewNotifications.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter(notificationList, this);
        recyclerViewNotifications.setAdapter(adapter);

        btnMarkAllRead.setOnClickListener(v -> markAllAsRead());

        loadNotifications();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotifications();
    }

    private void loadNotifications() {
        if (progressBarLoading != null) progressBarLoading.setVisibility(View.VISIBLE);

        repository.getNotificationHistory(new TrackPointRepository.RepositoryCallback<List<NotificationDto>>() {
            @Override
            public void onSuccess(List<NotificationDto> resultList) {
                if (progressBarLoading != null) progressBarLoading.setVisibility(View.GONE);
                notificationList.clear();
                if (resultList != null && !resultList.isEmpty()) {
                    notificationList.addAll(resultList);
                    if (tvEmptyNotifications != null) tvEmptyNotifications.setVisibility(View.GONE);
                } else {
                    if (tvEmptyNotifications != null) tvEmptyNotifications.setVisibility(View.VISIBLE);
                }
                if (adapter != null) adapter.notifyDataSetChanged();
            }

            @Override
            public void onError(Exception e) {
                if (progressBarLoading != null) progressBarLoading.setVisibility(View.GONE);
                notificationList.clear();
                if (tvEmptyNotifications != null) tvEmptyNotifications.setVisibility(View.VISIBLE);
                if (adapter != null) adapter.notifyDataSetChanged();
            }
        });
    }

    private void markAllAsRead() {
        repository.markAllNotificationsAsRead(new TrackPointRepository.RepositoryCallback<GenericResponseDto>() {
            @Override
            public void onSuccess(GenericResponseDto result) {
                Toast.makeText(NotificationHistoryActivity.this, "All notifications marked as read", Toast.LENGTH_SHORT).show();
                loadNotifications();
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(NotificationHistoryActivity.this, "Failed to mark all as read", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onNotificationClick(NotificationDto item) {
        if (item == null) return;
        if (!item.isRead()) {
            item.setRead(true);
            if (adapter != null) adapter.notifyDataSetChanged();

            repository.markNotificationAsRead(String.valueOf(item.getId()), new TrackPointRepository.RepositoryCallback<GenericResponseDto>() {
                @Override
                public void onSuccess(GenericResponseDto result) {}

                @Override
                public void onError(Exception e) {}
            });
        }
    }
}
