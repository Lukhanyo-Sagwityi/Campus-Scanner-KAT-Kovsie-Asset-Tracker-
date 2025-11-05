package com.lsagwityi.campusscanner;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.util.List;

public class DashboardActivity extends AppCompatActivity {
    LinearLayout btnScanAsset, btnUserAssetOverview, btnAssetHistory,
            btnUserRoleManagement, btnAssetList, btnReports;

    private static final String CHANNEL_ID = "campus_scanner_alerts";
    private static final String PREFS_NAME = "campus_scanner_prefs";
    private static final String PREF_LAST_CHECK = "dashboard_last_check";

    private static final long SLA_MS = 3L * 24L * 60L * 60L * 1000L;

    private DatabaseHelper db;
    private ExecutorService executor;

    private final SimpleDateFormat isoFmt =
            new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

    interface ApiService {
        @retrofit2.http.GET("assets")
        retrofit2.Call<List<AssetModel>> getAssetsSince(@retrofit2.http.Query("since") String isoTimestamp);
    }

    private static final String MOCK_BASE_URL = "https://run.mocky.io/v3/";

    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.dashboard);

        db = new DatabaseHelper(this);
        executor = Executors.newSingleThreadExecutor();

        btnScanAsset = findViewById(R.id.btnScanAsset);
        btnAssetList = findViewById(R.id.btnAssetList);
        btnReports = findViewById(R.id.btnReports);
        btnUserAssetOverview = findViewById(R.id.btnUserAssetOverview);
        btnAssetHistory = findViewById(R.id.btnAssetHistory);
        btnUserRoleManagement = findViewById(R.id.btnUserRoleManagement);

        btnScanAsset.setOnClickListener(v ->
                startActivity(new Intent(this, ScanAssetActivity.class)));

        btnAssetList.setOnClickListener(v ->
                startActivity(new Intent(this, AssetListActivity.class)));

        btnUserAssetOverview.setOnClickListener(v ->
                startActivity(new Intent(this, AssetOverviewActivity.class)));

        btnAssetHistory.setOnClickListener(v ->
                startActivity(new Intent(this, AssetHistoryActivity.class)));

        btnReports.setOnClickListener(v ->
                startActivity(new Intent(this, ReportsActivity.class)));

        String role = getSharedPreferences("session", MODE_PRIVATE)
                .getString("role", "user");

        if ("admin".equalsIgnoreCase(role)) {
            if (btnUserRoleManagement != null) {
                btnUserRoleManagement.setVisibility(View.VISIBLE);
                btnUserRoleManagement.setOnClickListener(v ->
                        startActivity(new Intent(this, UserRoleManagementActivity.class)));
            }
        } else {
            if (btnUserRoleManagement != null) btnUserRoleManagement.setVisibility(View.GONE);
        }

        createNotificationChannel();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(MOCK_BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        apiService = retrofit.create(ApiService.class);
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkForNotifications();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executor != null) executor.shutdownNow();
        if (db != null) db.close();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Campus Scanner Alerts";
            String description = "Notifications about new submissions, SLA breaches and flagged assets";
            int importance = NotificationManager.IMPORTANCE_DEFAULT;
            NotificationChannel channel =
                    new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }

    private void checkForNotifications() {
        final SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        final long lastCheck = prefs.getLong(PREF_LAST_CHECK, 0L);
        final long nowMillis = System.currentTimeMillis();

        executor.execute(() -> {
            try {
                ArrayList<AssetModel> all = db.getAllAssets();
                int newCount = 0;
                int slaCount = 0;
                int flaggedCount = 0;

                if (all != null) {
                    for (AssetModel a : all) {
                        String subStr = a.getSubmissionDate();
                        long subMillis = 0L;
                        if (subStr != null && !subStr.isEmpty()) {
                            try {
                                Date d = isoFmt.parse(subStr);
                                if (d != null) subMillis = d.getTime();
                            } catch (ParseException e) {
                                subMillis = 0L;
                            }
                        }

                        if (lastCheck > 0 && subMillis > lastCheck) {
                            newCount++;
                        }

                        String status = a.getStatus();
                        if (status != null && "Pending".equalsIgnoreCase(status)) {
                            if (subMillis > 0 && (nowMillis - subMillis) > SLA_MS) {
                                slaCount++;
                            }
                        }

                        String cond = a.getCondition();
                        boolean flagged =
                                (status != null && ("Needs Repair".equalsIgnoreCase(status) || "Missing".equalsIgnoreCase(status)))
                                        || (cond != null && ("Needs Repair".equalsIgnoreCase(cond) || "Missing".equalsIgnoreCase(cond)));

                        if (flagged) flaggedCount++;
                    }
                }

                try {
                    String sinceIso = isoFmt.format(new Date(lastCheck > 0 ? lastCheck : 0));
                    retrofit2.Response<List<AssetModel>> resp = apiService.getAssetsSince(sinceIso).execute();
                    if (resp.isSuccessful() && resp.body() != null) {
                        for (AssetModel remote : resp.body()) {
                            if (remote == null || remote.getQrCode() == null) continue;
                            boolean exists = false;
                            for (AssetModel local : all) {
                                if (local != null && remote.getQrCode().equals(local.getQrCode())) {
                                    exists = true;
                                    break;
                                }
                            }
                            if (!exists) {
                                db.insertAsset(
                                        remote.getName(),
                                        remote.getQrCode(),
                                        remote.getPhotoUri(),
                                        remote.getCondition(),
                                        remote.getLocation(),
                                        remote.getLat(),
                                        remote.getLng(),
                                        remote.getNotes(),
                                        remote.getStatus()
                                );
                                newCount++;
                            }
                        }
                    }
                } catch (Exception apiEx) {
                    apiEx.printStackTrace();
                }

                if (newCount > 0) {
                    sendNotification(
                            1001,
                            "New asset submissions",
                            newCount + " new asset submission" + (newCount > 1 ? "s" : "") + " received",
                            UserRoleManagementActivity.class
                    );
                }

                if (slaCount > 0) {
                    sendNotification(
                            1002,
                            "Pending assets past SLA",
                            slaCount + " asset" + (slaCount > 1 ? "s" : "") + " pending past SLA",
                            UserRoleManagementActivity.class
                    );
                }

                if (flaggedCount > 0) {
                    sendNotification(
                            1003,
                            "Flagged assets",
                            flaggedCount + " asset" + (flaggedCount > 1 ? "s" : "") + " flagged (Needs Repair / Missing)",
                            AssetOverviewActivity.class
                    );
                }

                final int fNew = newCount, fSla = slaCount, fFlag = flaggedCount;
                runOnUiThread(() -> {
                    if (fNew > 0 || fSla > 0 || fFlag > 0) {
                        String summary = (fNew > 0 ? fNew + " new, " : "") +
                                (fSla > 0 ? fSla + " SLA, " : "") +
                                (fFlag > 0 ? fFlag + " flagged" : "");
                        summary = summary.replaceAll(", $", "");
                        Toast.makeText(DashboardActivity.this,
                                "Alerts: " + summary,
                                Toast.LENGTH_LONG).show();
                    }
                });

                prefs.edit().putLong(PREF_LAST_CHECK, nowMillis).apply();

            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });
    }

    private void sendNotification(int notifId, String title, String text, Class<?> targetActivity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 2001);
                return;
            }
        }

        Intent intent = new Intent(this, targetActivity);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }

        PendingIntent pendingIntent = PendingIntent.getActivity(this, notifId, intent, flags);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        NotificationManagerCompat nm = NotificationManagerCompat.from(this);
        nm.notify(notifId, builder.build());
    }
}
