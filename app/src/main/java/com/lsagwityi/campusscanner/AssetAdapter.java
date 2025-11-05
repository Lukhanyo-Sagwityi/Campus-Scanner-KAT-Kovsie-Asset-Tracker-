package com.lsagwityi.campusscanner;

import android.content.Context;
import android.content.Intent;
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

import java.util.ArrayList;

public class AssetAdapter extends RecyclerView.Adapter<AssetAdapter.VH> {

    public interface OnItemClickListener {
        void onItemClick(AssetModel asset);
        void onDeleteClick(AssetModel asset);
    }

    private final Context ctx;
    private final ArrayList<AssetModel> items;
    private final OnItemClickListener listener;

    public AssetAdapter(Context ctx, ArrayList<AssetModel> items, OnItemClickListener listener) {
        this.ctx = ctx;
        this.items = items == null ? new ArrayList<>() : items;
        this.listener = listener;
    }

    public AssetAdapter(Context ctx, ArrayList<AssetModel> items) {
        this(ctx, items, null);
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView image;
        TextView tvTag, tvName, tvLocation, tvStatus;
        TextView tvCondition, tvNotes, tvSubmissionDate, tvSubmittedBy;

        VH(View v) {
            super(v);
            image = v.findViewById(R.id.imageAsset);
            tvTag = v.findViewById(R.id.tvTag);
            tvName = v.findViewById(R.id.tvName);
            tvLocation = v.findViewById(R.id.tvLocation);
            tvStatus = v.findViewById(R.id.tvStatus);

            tvCondition = v.findViewById(R.id.tvCondition);
            tvNotes = v.findViewById(R.id.tvNotes);
            tvSubmissionDate = v.findViewById(R.id.tvSubmissionDate);
            tvSubmittedBy = v.findViewById(R.id.tvSubmittedBy);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(ctx).inflate(R.layout.asset_item, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        AssetModel m = items.get(position);
        if (m == null) return;
        h.tvTag.setText(TextUtils.isEmpty(m.getTag()) ?
                (m.getQrCode() == null ? "-" : m.getQrCode()) : m.getTag());
        h.tvName.setText(TextUtils.isEmpty(m.getName()) ? "Unknown" : m.getName());
        h.tvLocation.setText(TextUtils.isEmpty(m.getLocation()) ? "Unknown" : m.getLocation());
        h.tvStatus.setText(TextUtils.isEmpty(m.getStatus()) ? "Pending" : m.getStatus());
        h.tvCondition.setText("Condition: " +
                (TextUtils.isEmpty(m.getCondition()) ? "Unknown" : m.getCondition()));
        h.tvNotes.setText(TextUtils.isEmpty(m.getNotes()) ? "No notes" : m.getNotes());
        h.tvSubmissionDate.setText("Submitted on: " +
                (TextUtils.isEmpty(m.getSubmissionDate()) ? "-" : m.getSubmissionDate()));
        h.tvSubmittedBy.setText("Submitted by: " +
                (TextUtils.isEmpty(m.getVerifiedBy()) ? "Unknown" : m.getVerifiedBy()));
        if (!TextUtils.isEmpty(m.getPhotoUri())) {
            Glide.with(ctx).load(Uri.parse(m.getPhotoUri())).into(h.image);
        } else {
            h.image.setImageResource(R.mipmap.ic_launcher);
        }
        h.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(m);
            } else {
                Intent i = new Intent(ctx, AssetDetailsActivity.class);
                i.putExtra("assetId", m.getId());
                ctx.startActivity(i);
            }
        });
        h.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onDeleteClick(m);
                return true;
            }
            return false;
        });
    }

    public void updateList(ArrayList<AssetModel> newList) {
        items.clear();
        if (newList != null) {
            items.addAll(newList);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }
}