package com.lsagwityi.campusscanner;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.util.Pair;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

public class ReportsActivity extends AppCompatActivity {

    private SimplePieChart pieChart;
    private SimpleBarChart barChart;
    private Button btnExportPdf, btnExportCsv;
    private RecyclerView rvPreview;

    private DatabaseHelper db;
    private ReportPreviewAdapter previewAdapter;
    private ArrayList<String> previewList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);

        db = new DatabaseHelper(this);

        pieChart = findViewById(R.id.pieChart);
        barChart = findViewById(R.id.barChart);
        btnExportPdf = findViewById(R.id.btnExportPdf);
        btnExportCsv = findViewById(R.id.btnExportCsv);
        rvPreview = findViewById(R.id.rvPreview);

        rvPreview.setLayoutManager(new LinearLayoutManager(this));
        previewAdapter = new ReportPreviewAdapter(previewList);
        rvPreview.setAdapter(previewAdapter);

        btnExportPdf.setOnClickListener(v -> {
            try {
                File pdf = generatePdf();
                Toast.makeText(this, "PDF saved: " + pdf.getAbsolutePath(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "PDF failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        btnExportCsv.setOnClickListener(v -> {
            try {
                File csv = exportCsv();
                Toast.makeText(this, "CSV saved: " + csv.getAbsolutePath(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "CSV failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void refreshCharts() {
        Executors.newSingleThreadExecutor().execute(() -> {
            int approved = safeInt(db.getVerifiedCount());
            int pending  = safeInt(db.getPendingCount());
            int rejected = safeInt(db.getRejectedCount());

            HashMap<String, Integer> pieData = new HashMap<>();
            pieData.put("Approved", approved);
            pieData.put("Pending", pending);
            pieData.put("Rejected", rejected);

            Map<String, Integer> deptMapRaw = db.getAssetsPerDepartment();
            Map<String, Integer> deptMap = new HashMap<>();
            if (deptMapRaw != null) {
                for (Map.Entry<String,Integer> e : deptMapRaw.entrySet()) {
                    String k = (e.getKey() == null || e.getKey().isEmpty()) ? "Unknown" : e.getKey();
                    deptMap.put(k, e.getValue() == null ? 0 : e.getValue());
                }
            }

            ArrayList<Pair<String,Integer>> barData = new ArrayList<>();
            for (Map.Entry<String,Integer> e : deptMap.entrySet()) {
                barData.add(new Pair<>(e.getKey(), e.getValue()));
            }

            runOnUiThread(() -> {
                try { if (pieChart != null) pieChart.setData(pieData); } catch (Exception ignored) {}
                try { if (barChart != null) barChart.setData(barData); } catch (Exception ignored) {}
                previewList.clear();
                previewList.add("Approved: " + approved);
                previewList.add("Pending: " + pending);
                previewList.add("Rejected: " + rejected);
                previewAdapter.notifyDataSetChanged();
            });
        });
    }

    private int safeInt(Integer val) {
        return val == null ? 0 : val;
    }

    private File generatePdf() throws Exception {
        PdfDocument doc = new PdfDocument();
        PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(595, 842, 1).create(); // A4
        PdfDocument.Page page = doc.startPage(info);
        Canvas canvas = page.getCanvas();
        Paint paint = new Paint();
        paint.setTextSize(16f);

        int y = 40;
        canvas.drawText("Assets Report", 20, y, paint);
        y += 30;
        for (String line : previewList) {
            canvas.drawText(line, 20, y, paint);
            y += 24;
        }

        doc.finishPage(page);

        File outDir = getExternalFilesDir("reports");
        if (outDir != null && !outDir.exists()) outDir.mkdirs();
        File outFile = new File(outDir, "report.pdf");
        FileOutputStream fos = new FileOutputStream(outFile);
        doc.writeTo(fos);
        doc.close();
        fos.close();
        return outFile;
    }

    private File exportCsv() throws Exception {
        File outDir = getExternalFilesDir("reports");
        if (outDir != null && !outDir.exists()) outDir.mkdirs();
        File outFile = new File(outDir, "report.csv");
        StringBuilder sb = new StringBuilder();
        for (String line : previewList) {
            sb.append(line).append("\n");
        }
        FileOutputStream fos = new FileOutputStream(outFile);
        fos.write(sb.toString().getBytes());
        fos.close();
        return outFile;
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshCharts();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (db != null) db.close();
    }
}
