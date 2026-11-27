package com.example.nasyidasshafa.activities;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.nasyidasshafa.R;
import com.example.nasyidasshafa.dialogs.ExportBottomSheetDialogFragment;
import com.example.nasyidasshafa.views.ContinuousPdfView;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.MaterialToolbar;

import java.util.ArrayList;

public class DetailNasyidActivity extends AppCompatActivity {

    private ContinuousPdfView continuousPdfView;
    private View layoutNoImage;
    private AppBarLayout appBarLayout;
    private MaterialToolbar toolbar;
    private View viewTopScrim, viewBottomScrim;
    private View layoutBottomControls;
    private TextView textBottomPageIndicator;
    private ImageView btnQuickWhatsApp, btnQuickShare, btnQuickSave, btnQuickMode;

    private String judul = "";
    private ArrayList<String> imageUrls = new ArrayList<>();
    private boolean areControlsVisible = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail_nasyid);

        initViews();
        setupInsets();
        extractIntentData();
        setupPdfViewer();
        setupListeners();
    }

    private void initViews() {
        appBarLayout = findViewById(R.id.appBarDetail);
        toolbar = findViewById(R.id.toolbarDetail);
        continuousPdfView = findViewById(R.id.continuousPdfView);
        layoutNoImage = findViewById(R.id.textNoImage);
        viewTopScrim = findViewById(R.id.viewTopScrim);
        viewBottomScrim = findViewById(R.id.viewBottomScrim);
        layoutBottomControls = findViewById(R.id.layoutBottomControls);
        textBottomPageIndicator = findViewById(R.id.textBottomPageIndicator);

        btnQuickWhatsApp = findViewById(R.id.btnQuickWhatsApp);
        btnQuickShare = findViewById(R.id.btnQuickShare);
        btnQuickSave = findViewById(R.id.btnQuickSave);
        btnQuickMode = findViewById(R.id.btnQuickMode);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(appBarLayout, (v, insets) -> {
            int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(0, statusBarHeight, 0, 0);
            return insets;
        });

        ViewCompat.setOnApplyWindowInsetsListener(layoutBottomControls, (v, insets) -> {
            int navBarHeight = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            lp.bottomMargin = navBarHeight + (int) (16 * getResources().getDisplayMetrics().density);
            v.setLayoutParams(lp);
            return insets;
        });
    }

    private void extractIntentData() {
        judul = getIntent().getStringExtra("NASYID_JUDUL");
        imageUrls = getIntent().getStringArrayListExtra("NASYID_IMAGES");

        if (judul != null && !judul.isEmpty()) {
            toolbar.setTitle(judul);
        } else {
            toolbar.setTitle("Detail Nasyid");
        }
    }

    private void setupPdfViewer() {
        if (imageUrls != null && !imageUrls.isEmpty()) {
            layoutNoImage.setVisibility(View.GONE);
            continuousPdfView.setVisibility(View.VISIBLE);
            layoutBottomControls.setVisibility(View.VISIBLE);

            continuousPdfView.setImages(imageUrls);
            int totalImages = imageUrls.size();
            updatePageIndicator(0, totalImages);

            continuousPdfView.setOnPageChangeListener((currentPage, totalPages) -> {
                updatePageIndicator(currentPage, totalPages);
            });

            continuousPdfView.setOnTapListener(this::toggleControlsVisibility);
        } else {
            layoutNoImage.setVisibility(View.VISIBLE);
            continuousPdfView.setVisibility(View.GONE);
            layoutBottomControls.setVisibility(View.GONE);
            toolbar.setSubtitle("0 Halaman");
        }
    }

    private void updatePageIndicator(int position, int totalImages) {
        String pageInfo = (position + 1) + " / " + totalImages;
        toolbar.setSubtitle("Mode PDF • " + pageInfo);
        textBottomPageIndicator.setText(pageInfo);
    }

    private void setupListeners() {
        btnQuickWhatsApp.setOnClickListener(v -> openExportDialog());
        btnQuickShare.setOnClickListener(v -> openExportDialog());
        btnQuickSave.setOnClickListener(v -> openExportDialog());

        btnQuickMode.setOnClickListener(v -> toggleZoom());

        textBottomPageIndicator.setOnClickListener(v -> openExportDialog());
    }

    private void toggleZoom() {
        if (continuousPdfView.isZoomed()) {
            continuousPdfView.resetZoom();
            btnQuickMode.setImageResource(R.drawable.ic_swap_vert);
            Toast.makeText(this, "Fit to Page", Toast.LENGTH_SHORT).show();
        } else {
            continuousPdfView.zoomTo(2.0f);
            btnQuickMode.setImageResource(R.drawable.ic_image);
            Toast.makeText(this, "Zoom In (2x)", Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleControlsVisibility() {
        toggleControlsVisibility(!areControlsVisible);
    }

    private void toggleControlsVisibility(boolean show) {
        areControlsVisible = show;

        if (show) {
            appBarLayout.setVisibility(View.VISIBLE);
            appBarLayout.animate().alpha(1f).translationY(0).setDuration(220).start();
            viewTopScrim.animate().alpha(1f).setDuration(220).start();

            layoutBottomControls.setVisibility(View.VISIBLE);
            layoutBottomControls.animate().alpha(1f).translationY(0).setDuration(220).start();
            viewBottomScrim.animate().alpha(1f).setDuration(220).start();
        } else {
            appBarLayout.animate()
                    .alpha(0f)
                    .translationY(-appBarLayout.getHeight())
                    .setDuration(220)
                    .withEndAction(() -> appBarLayout.setVisibility(View.GONE))
                    .start();
            viewTopScrim.animate().alpha(0f).setDuration(220).start();

            layoutBottomControls.animate()
                    .alpha(0f)
                    .translationY(layoutBottomControls.getHeight() + 80)
                    .setDuration(220)
                    .withEndAction(() -> layoutBottomControls.setVisibility(View.GONE))
                    .start();
            viewBottomScrim.animate().alpha(0f).setDuration(220).start();
        }
    }

    private void openExportDialog() {
        if (imageUrls == null || imageUrls.isEmpty()) {
            Toast.makeText(this, "Tidak ada gambar untuk dibagikan", Toast.LENGTH_SHORT).show();
            return;
        }

        int currentPage = continuousPdfView != null ? continuousPdfView.getCurrentPage() : 0;
        ExportBottomSheetDialogFragment sheet = ExportBottomSheetDialogFragment.newInstance(judul, imageUrls, currentPage);
        sheet.show(getSupportFragmentManager(), ExportBottomSheetDialogFragment.TAG);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.detail_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_toggle_orientation) {
            toggleZoom();
            return true;
        } else if (id == R.id.action_detail_whatsapp || id == R.id.action_detail_share || id == R.id.action_detail_save) {
            openExportDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
