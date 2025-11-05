package com.lsagwityi.campusscanner;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class AssetAdapterOverview extends RecyclerView.Adapter<AssetAdapterOverview.VH> {

    private final Context ctx;
    private final ArrayList<AssetModel> items;

    public AssetAdapterOverview(Context ctx, ArrayList<AssetModel> items) {
        this.ctx = ctx;
        this.items = items == null ? new ArrayList<>() : items;
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTag, tvName, tvLocation, tvStatus;

        VH(View v) {
            super(v);
            tvTag = v.findViewById(R.id.tvTagOverview);
            tvName = v.findViewById(R.id.tvNameOverview);
            tvLocation = v.findViewById(R.id.tvLocationOverview);
            tvStatus = v.findViewById(R.id.tvStatusOverview);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.asset_item_overview, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        AssetModel m = items.get(position);
        if (m == null) return;

        h.tvTag.setText(TextUtils.isEmpty(m.getTag()) ?
                (m.getQrCode() == null ? "-" : m.getQrCode()) : m.getTag());
        h.tvName.setText(TextUtils.isEmpty(m.getName()) ? "Unnamed" : m.getName());
        h.tvLocation.setText(TextUtils.isEmpty(m.getLocation()) ? "No location" : m.getLocation());
        String status = TextUtils.isEmpty(m.getStatus()) ? "Pending" : m.getStatus();
        h.tvStatus.setText(status);

        if ("approved".equalsIgnoreCase(status)) {
            h.tvStatus.setTextColor(ctx.getResources().getColor(android.R.color.holo_green_dark));
        } else if ("rejected".equalsIgnoreCase(status)) {
            h.tvStatus.setTextColor(ctx.getResources().getColor(android.R.color.holo_red_dark));
        } else {
            h.tvStatus.setTextColor(ctx.getResources().getColor(android.R.color.holo_orange_dark));
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void updateList(ArrayList<AssetModel> newList) {
        items.clear();
        if (newList != null) items.addAll(newList);
        notifyDataSetChanged();
    }
}
