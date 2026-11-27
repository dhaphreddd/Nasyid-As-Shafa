package com.example.nasyidasshafa.adapters;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.nasyidasshafa.R;
import com.example.nasyidasshafa.activities.AddEditNasyidActivity;
import com.example.nasyidasshafa.activities.DetailNasyidActivity;
import com.example.nasyidasshafa.dialogs.ExportBottomSheetDialogFragment;
import com.example.nasyidasshafa.models.Nasyid;
import com.example.nasyidasshafa.utils.CloudinaryHelper;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

import jp.wasabeef.glide.transformations.CropTransformation;

public class NasyidAdapter extends RecyclerView.Adapter<NasyidAdapter.NasyidViewHolder> implements Filterable {

    private final Context context;
    private List<Nasyid> nasyidList; // List yang ditampilkan di layar
    private final List<Nasyid> listAsli; // Cadangan data asli untuk keperluan filter
    private boolean isAdmin = false;

    public NasyidAdapter(Context context, List<Nasyid> nasyidList) {
        this.context = context;
        this.nasyidList = nasyidList;
        this.listAsli = new ArrayList<>(nasyidList);
    }

    @NonNull
    @Override
    public NasyidViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_nasyid, parent, false);
        return new NasyidViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NasyidViewHolder holder, int position) {
        holder.bind(nasyidList.get(position));
    }

    @Override
    public int getItemCount() {
        return nasyidList.size();
    }

    // Dipanggil saat data dari Firestore berubah
    public void updateNasyidList(List<Nasyid> newList) {
        listAsli.clear();
        listAsli.addAll(newList);
        nasyidList = new ArrayList<>(listAsli);
        notifyDataSetChanged();
    }

    // Dipanggil dari MainActivity untuk mengatur hak akses tombol
    public void setAdmin(boolean admin) {
        isAdmin = admin;
        notifyDataSetChanged();
    }

    // --- FITUR SEARCH ---
    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                List<Nasyid> filtered = new ArrayList<>();
                String pattern = constraint != null ? constraint.toString().toLowerCase().trim() : "";

                if (pattern.isEmpty()) {
                    filtered.addAll(listAsli);
                } else {
                    for (Nasyid item : listAsli) {
                        if (item != null && item.getJudul() != null && item.getJudul().toLowerCase().contains(pattern)) {
                            filtered.add(item);
                        }
                    }
                }

                FilterResults res = new FilterResults();
                res.values = filtered;
                return res;
            }

            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                nasyidList = (List<Nasyid>) results.values;
                notifyDataSetChanged();
            }
        };
    }

    class NasyidViewHolder extends RecyclerView.ViewHolder {
        TextView judul;
        ImageView preview;
        View layoutPlaceholder;
        TextView badgePageCount;
        ImageView buttonQuickShareItem;
        Button btnUpdate;
        Button btnDelete;
        LinearLayout layoutActions;

        NasyidViewHolder(View v) {
            super(v);
            judul = v.findViewById(R.id.textViewJudulNasyid);
            preview = v.findViewById(R.id.imagePreview);
            layoutPlaceholder = v.findViewById(R.id.layoutImagePlaceholder);
            badgePageCount = v.findViewById(R.id.badgePageCount);
            buttonQuickShareItem = v.findViewById(R.id.buttonQuickShareItem);
            btnUpdate = v.findViewById(R.id.buttonUpdate);
            btnDelete = v.findViewById(R.id.buttonDelete);
            layoutActions = v.findViewById(R.id.layoutActions);
        }

        void bind(Nasyid n) {
            judul.setText(n.getJudul());

            List<String> images = n.getImages();
            int imageCount = images != null ? images.size() : 0;

            // --- TAMPILKAN GAMBAR PREVIEW & BADGE HALAMAN ---
            if (imageCount > 0) {
                preview.setVisibility(View.VISIBLE);
                layoutPlaceholder.setVisibility(View.GONE);
                badgePageCount.setVisibility(View.VISIBLE);
                badgePageCount.setText(imageCount + " Halaman");

                Glide.with(context)
                        .load(images.get(0))
                        .thumbnail(0.15f)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .transform(new CropTransformation(1000, 500, CropTransformation.CropType.TOP))
                        .placeholder(R.drawable.ic_image_placeholder)
                        .into(preview);
            } else {
                preview.setVisibility(View.GONE);
                layoutPlaceholder.setVisibility(View.VISIBLE);
                badgePageCount.setVisibility(View.GONE);
            }

            // Quick Share Button listener
            buttonQuickShareItem.setOnClickListener(v -> {
                if (imageCount > 0 && context instanceof AppCompatActivity) {
                    AppCompatActivity activity = (AppCompatActivity) context;
                    ExportBottomSheetDialogFragment sheet = ExportBottomSheetDialogFragment.newInstance(
                            n.getJudul(),
                            new ArrayList<>(images),
                            0
                    );
                    sheet.show(activity.getSupportFragmentManager(), ExportBottomSheetDialogFragment.TAG);
                } else {
                    Toast.makeText(context, "Tidak ada gambar nasyid untuk dibagikan", Toast.LENGTH_SHORT).show();
                }
            });

            // --- VISIBILITAS ADMIN ---
            layoutActions.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
            btnUpdate.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
            btnDelete.setVisibility(isAdmin ? View.VISIBLE : View.GONE);

            // --- LISTENER KLIK ---

            // Klik item (Ke Detail / Mode Baca)
            itemView.setOnClickListener(v -> {
                Intent i = new Intent(context, DetailNasyidActivity.class);
                i.putExtra("NASYID_JUDUL", n.getJudul());
                if (images != null) {
                    i.putStringArrayListExtra("NASYID_IMAGES", new ArrayList<>(images));
                }
                context.startActivity(i);
            });

            // Klik Edit (Ke AddEditActivity)
            btnUpdate.setOnClickListener(v -> {
                Intent i = new Intent(context, AddEditNasyidActivity.class);
                i.putExtra("NASYID_ID", n.getId());
                i.putExtra("NASYID_JUDUL", n.getJudul());
                context.startActivity(i);
            });

            // Klik Hapus (Firestore Delete)
            btnDelete.setOnClickListener(v -> {
                new AlertDialog.Builder(context)
                        .setTitle("Hapus Nasyid")
                        .setMessage("Apakah Anda yakin ingin menghapus '" + n.getJudul() + "'?")
                        .setPositiveButton("Hapus", (d, w) -> {
                            FirebaseFirestore.getInstance().collection("nasyid")
                                     .document(n.getId())
                                     .delete()
                                     .addOnSuccessListener(aVoid -> {
                                         CloudinaryHelper.deleteImagesAsync(n.getImages());
                                         Toast.makeText(context, "Berhasil dihapus", Toast.LENGTH_SHORT).show();
                                     })
                                     .addOnFailureListener(e -> Toast.makeText(context, "Gagal menghapus", Toast.LENGTH_SHORT).show());
                        })
                        .setNegativeButton("Batal", null)
                        .show();
            });
        }
    }
}
