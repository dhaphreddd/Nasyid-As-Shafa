package com.example.nasyidasshafa.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.nasyidasshafa.R;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PageSelectAdapter extends RecyclerView.Adapter<PageSelectAdapter.PageViewHolder> {

    public interface OnSelectionChangeListener {
        void onSelectionChanged(int selectedCount, int totalCount);
    }

    private final Context context;
    private final List<String> imageUrls;
    private final Set<Integer> selectedIndices = new HashSet<>();
    private final OnSelectionChangeListener listener;

    public PageSelectAdapter(Context context, List<String> imageUrls, int initialSelectedIndex, OnSelectionChangeListener listener) {
        this.context = context;
        this.imageUrls = imageUrls;
        this.listener = listener;

        // Default: semua halaman dipilih, atau jika ada preferensi awal
        for (int i = 0; i < imageUrls.size(); i++) {
            selectedIndices.add(i);
        }
    }

    @NonNull
    @Override
    public PageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_page_select, parent, false);
        return new PageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PageViewHolder holder, int position) {
        String url = imageUrls.get(position);
        boolean isSelected = selectedIndices.contains(position);

        holder.textPageNumber.setText("Hal " + (position + 1));

        Glide.with(context)
                .load(url)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .centerCrop()
                .placeholder(R.drawable.ic_image_placeholder)
                .into(holder.imageThumbnail);

        if (isSelected) {
            holder.viewDim.setVisibility(View.GONE);
            holder.imageCheckmark.setVisibility(View.VISIBLE);
            holder.card.setStrokeColor(ContextCompat.getColor(context, R.color.gold_secondary));
            holder.card.setStrokeWidth(4);
        } else {
            holder.viewDim.setVisibility(View.VISIBLE);
            holder.imageCheckmark.setVisibility(View.GONE);
            holder.card.setStrokeColor(Color.parseColor("#44888888"));
            holder.card.setStrokeWidth(2);
        }

        holder.card.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;

            if (selectedIndices.contains(pos)) {
                selectedIndices.remove(pos);
            } else {
                selectedIndices.add(pos);
            }
            notifyItemChanged(pos);

            if (listener != null) {
                listener.onSelectionChanged(selectedIndices.size(), imageUrls.size());
            }
        });
    }

    @Override
    public int getItemCount() {
        return imageUrls != null ? imageUrls.size() : 0;
    }

    public void selectAll(boolean selectAll) {
        selectedIndices.clear();
        if (selectAll) {
            for (int i = 0; i < imageUrls.size(); i++) {
                selectedIndices.add(i);
            }
        }
        notifyDataSetChanged();
        if (listener != null) {
            listener.onSelectionChanged(selectedIndices.size(), imageUrls.size());
        }
    }

    public List<Integer> getSelectedIndices() {
        List<Integer> list = new ArrayList<>(selectedIndices);
        java.util.Collections.sort(list);
        return list;
    }

    public boolean isAllSelected() {
        return imageUrls != null && selectedIndices.size() == imageUrls.size();
    }

    static class PageViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView card;
        ImageView imageThumbnail;
        View viewDim;
        ImageView imageCheckmark;
        TextView textPageNumber;

        PageViewHolder(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.cardPageSelect);
            imageThumbnail = itemView.findViewById(R.id.imagePageThumbnail);
            viewDim = itemView.findViewById(R.id.viewUnselectedDim);
            imageCheckmark = itemView.findViewById(R.id.imageCheckmark);
            textPageNumber = itemView.findViewById(R.id.textPageNumber);
        }
    }
}
