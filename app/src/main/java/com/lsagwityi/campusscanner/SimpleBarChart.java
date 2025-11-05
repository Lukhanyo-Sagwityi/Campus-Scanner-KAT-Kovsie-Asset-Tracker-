package com.lsagwityi.campusscanner;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.util.Pair;

import java.util.ArrayList;

public class SimpleBarChart extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ArrayList<Pair<String, Integer>> data = new ArrayList<>();

    public SimpleBarChart(Context c) { super(c); }
    public SimpleBarChart(Context c, AttributeSet a) { super(c, a); }

    public void setData(ArrayList<Pair<String, Integer>> d) {
        data = (d == null) ? new ArrayList<>() : d;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (data.isEmpty()) return;

        float w = getWidth(), h = getHeight();
        float pad = 16f;
        float usableW = w - pad * 2;
        float usableH = h - pad * 2;

        int max = 0;
        for (Pair<String, Integer> p : data) max = Math.max(max, p.second);

        float barW = usableW / Math.max(1, data.size());
        int i = 0;
        for (Pair<String, Integer> p : data) {
            float frac = max == 0 ? 0 : (p.second / (float) max);
            float barH = usableH * frac;
            float left = pad + i * barW + barW * 0.1f;
            float right = pad + (i + 1) * barW - barW * 0.1f;
            float top = pad + (usableH - barH);
            float bottom = pad + usableH;

            paint.setColor(android.graphics.Color.HSVToColor(new float[]{(i * 63f) % 360f, 0.5f, 0.9f}));
            c.drawRect(left, top, right, bottom, paint);
            i++;
        }
    }
}
