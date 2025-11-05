package com.lsagwityi.campusscanner;

import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class AssetHistoryAdapter extends RecyclerView.Adapter<AssetHistoryAdapter.HVH> {

    private final Context ctx;
    private final ArrayList<AssetHistoryModel> items;

    public AssetHistoryAdapter(Context ctx, List<AssetHistoryModel> list) {
        this.ctx = ctx;
        this.items = list == null ? new ArrayList<>() : new ArrayList<>(list);
    }

    static class HVH extends RecyclerView.ViewHolder {
        TextView tvHeaderDate;
        ImageView ivPhoto;
        TextView tvCondition;
        TextView tvLocation;
        TextView tvStatusChip;

        HVH(View v) {
            super(v);
            tvHeaderDate = v.findViewById(R.id.tvHeaderDate);
            ivPhoto = v.findViewById(R.id.ivPhoto);
            tvCondition = v.findViewById(R.id.tvCondition);
            tvLocation = v.findViewById(R.id.tvLocation);
            tvStatusChip = v.findViewById(R.id.tvStatusChip);
        }
    }

    @NonNull
    @Override
    public HVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.item_asset_history, parent, false);
        return new HVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull HVH holder, int position) {
        AssetHistoryModel h = items.get(position);
        long ts = h == null ? 0L : h.getDateMillis();
        String date = ts > 0 ? DateFormat.getDateTimeInstance().format(new Date(ts)) : "Unknown";
        holder.tvHeaderDate.setText(date);

        holder.tvCondition.setText(
                h == null || h.getStatus() == null
                        ? "Condition: -"
                        : ("Condition: " + h.getStatus())
        );
        holder.tvLocation.setText(
                h == null || h.getLocation() == null
                        ? "Location: -"
                        : ("Location: " + h.getLocation())
        );

        String chip = (h == null || h.getNotes() == null)
                ? (h == null || h.getStatus() == null ? "-" : h.getStatus())
                : h.getNotes();
        holder.tvStatusChip.setText(chip);

        if (h != null && !TextUtils.isEmpty(h.getPhotoUri())) {
            holder.ivPhoto.setVisibility(View.VISIBLE);
            Glide.with(ctx)
                    .load(Uri.parse(h.getPhotoUri()))
                    .into(holder.ivPhoto);
        } else {
            holder.ivPhoto.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void updateList(List<AssetHistoryModel> newList) {
        items.clear();
        if (newList != null) items.addAll(newList);
        notifyDataSetChanged();
    }
}
