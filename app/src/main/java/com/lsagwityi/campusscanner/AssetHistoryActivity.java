package com.lsagwityi.campusscanner;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.concurrent.Executors;

public class AssetHistoryActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private RecyclerView rvHistory;
    private AssetHistoryAdapter adapter;
    private ArrayList<AssetHistoryModel> historyList = new ArrayList<>();
    private String qr;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.asset_history);

        db = new DatabaseHelper(this);
        rvHistory = findViewById(R.id.recyclerHistory);
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AssetHistoryAdapter(this, historyList);
        rvHistory.setAdapter(adapter);

        qr = getIntent().getStringExtra("qrCode");
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadHistory();
    }

    private void loadHistory() {
        Executors.newSingleThreadExecutor().execute(() -> {
            ArrayList<AssetHistoryModel> list;
            if (qr != null && !qr.isEmpty()) {
                list = db.getAssetHistoryByQr(qr);
            } else {
                try {
                    list = db.getAllAssetHistory();
                } catch (NoSuchMethodError | AbstractMethodError e) {

                    list = db.getAssetHistoryByQr("");
                }
            }
            if (list == null) list = new ArrayList<>();
            final ArrayList<AssetHistoryModel> finalList = list;
            runOnUiThread(() -> adapter.updateList(finalList));
        });
    }
}
