package com.example.nasyidasshafa.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.nasyidasshafa.R;
import com.github.chrisbanes.photoview.PhotoView;

import java.util.List;

public class ImageSliderAdapter extends RecyclerView.Adapter<ImageSliderAdapter.SliderViewHolder> {

    public interface OnZoomListener {
        void onZoomChanged(boolean isZoomed);
    }

    public interface OnTapListener {
        void onTap();
    }

    private final Context context;
    private final List<String> imageUrls;
    private final OnZoomListener zoomListener;
    private final OnTapListener tapListener;

    public ImageSliderAdapter(Context context, List<String> imageUrls, OnZoomListener zoomListener, OnTapListener tapListener) {
        this.context = context;
        this.imageUrls = imageUrls;
        this.zoomListener = zoomListener;
        this.tapListener = tapListener;
    }

    @NonNull
    @Override
    public SliderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_image_slider, parent, false);
        return new SliderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SliderViewHolder holder, int position) {
        String imageUrl = imageUrls.get(position);

        // Optimalisasi Glide: thumbnail progressive load & disk caching agar ringan & cepat
        Glide.with(context)
                .load(imageUrl)
                .thumbnail(0.15f)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(R.drawable.ic_image_placeholder)
                .into(holder.photoView);

        // Atur level zoom
        holder.photoView.setMaximumScale(8.0f);
        holder.photoView.setMediumScale(3.0f);

        // Deteksi perubahan zoom
        holder.photoView.setOnScaleChangeListener((scaleFactor, focusX, focusY) -> {
            if (zoomListener != null) {
                zoomListener.onZoomChanged(holder.photoView.getScale() > 1.05f);
            }
        });

        // Deteksi single tap pada gambar untuk toggle fullscreen / toolbar
        holder.photoView.setOnViewTapListener((view, x, y) -> {
            if (tapListener != null) {
                tapListener.onTap();
            }
        });
    }

    @Override
    public int getItemCount() {
        return imageUrls != null ? imageUrls.size() : 0;
    }

    static class SliderViewHolder extends RecyclerView.ViewHolder {
        PhotoView photoView;

        SliderViewHolder(@NonNull View itemView) {
            super(itemView);
            photoView = itemView.findViewById(R.id.photoView);
        }
    }
}
