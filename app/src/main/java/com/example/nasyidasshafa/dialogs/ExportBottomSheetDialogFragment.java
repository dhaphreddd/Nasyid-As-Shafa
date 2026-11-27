package com.example.nasyidasshafa.dialogs;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nasyidasshafa.R;
import com.example.nasyidasshafa.adapters.PageSelectAdapter;
import com.example.nasyidasshafa.utils.ExportHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;
import java.util.List;

public class ExportBottomSheetDialogFragment extends BottomSheetDialogFragment {

    public static final String TAG = "ExportBottomSheet";

    private static final String ARG_TITLE = "arg_title";
    private static final String ARG_IMAGES = "arg_images";
    private static final String ARG_CURRENT_PAGE = "arg_current_page";

    private String nasyidTitle = "";
    private ArrayList<String> imageUrls = new ArrayList<>();
    private int currentPageIndex = 0;

    private PageSelectAdapter pageSelectAdapter;
    private TextView textSelectedPagesCount;
    private MaterialButton buttonToggleSelectAll;
    private ChipGroup chipGroupFormat;
    private Chip chipFormatImage, chipFormatPdf;
    private MaterialButton buttonShareWhatsApp, buttonShareGeneral, buttonSaveLocal;
    private LinearLayout layoutProgress;
    private LinearProgressIndicator progressIndicator;
    private TextView textProgressStatus;

    public static ExportBottomSheetDialogFragment newInstance(String title, ArrayList<String> imageUrls, int currentPageIndex) {
        ExportBottomSheetDialogFragment fragment = new ExportBottomSheetDialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        args.putStringArrayList(ARG_IMAGES, imageUrls);
        args.putInt(ARG_CURRENT_PAGE, currentPageIndex);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            nasyidTitle = getArguments().getString(ARG_TITLE, "Nasyid");
            imageUrls = getArguments().getStringArrayList(ARG_IMAGES);
            currentPageIndex = getArguments().getInt(ARG_CURRENT_PAGE, 0);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_export, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        setupRecyclerView(view);
        setupListeners();
    }

    private void initViews(View view) {
        TextView textTitle = view.findViewById(R.id.textExportTitle);
        if (nasyidTitle != null && !nasyidTitle.isEmpty()) {
            textTitle.setText("Bagikan & Simpan: " + nasyidTitle);
        }

        ImageView buttonClose = view.findViewById(R.id.buttonCloseExport);
        buttonClose.setOnClickListener(v -> dismiss());

        textSelectedPagesCount = view.findViewById(R.id.textSelectedPagesCount);
        buttonToggleSelectAll = view.findViewById(R.id.buttonToggleSelectAll);

        chipGroupFormat = view.findViewById(R.id.chipGroupFormat);
        chipFormatImage = view.findViewById(R.id.chipFormatImage);
        chipFormatPdf = view.findViewById(R.id.chipFormatPdf);

        buttonShareWhatsApp = view.findViewById(R.id.buttonShareWhatsApp);
        buttonShareGeneral = view.findViewById(R.id.buttonShareGeneral);
        buttonSaveLocal = view.findViewById(R.id.buttonSaveLocal);

        layoutProgress = view.findViewById(R.id.layoutExportProgress);
        progressIndicator = view.findViewById(R.id.progressIndicatorExport);
        textProgressStatus = view.findViewById(R.id.textExportProgressStatus);
    }

    private void setupRecyclerView(View view) {
        RecyclerView recyclerPages = view.findViewById(R.id.recyclerPagesSelect);
        recyclerPages.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));

        if (imageUrls == null) {
            imageUrls = new ArrayList<>();
        }

        pageSelectAdapter = new PageSelectAdapter(getContext(), imageUrls, currentPageIndex, (selectedCount, totalCount) -> {
            updateSelectionHeader(selectedCount, totalCount);
        });

        recyclerPages.setAdapter(pageSelectAdapter);
        updateSelectionHeader(imageUrls.size(), imageUrls.size());

        if (currentPageIndex > 0 && currentPageIndex < imageUrls.size()) {
            recyclerPages.scrollToPosition(currentPageIndex);
        }
    }

    private void updateSelectionHeader(int selectedCount, int totalCount) {
        if (selectedCount == totalCount) {
            textSelectedPagesCount.setText("Pilih Halaman (Semua " + totalCount + ")");
            buttonToggleSelectAll.setText("Batal Semua");
        } else if (selectedCount == 0) {
            textSelectedPagesCount.setText("Pilih Halaman (0 dipilih)");
            buttonToggleSelectAll.setText("Pilih Semua");
        } else {
            textSelectedPagesCount.setText("Pilih Halaman (" + selectedCount + " dari " + totalCount + ")");
            buttonToggleSelectAll.setText("Pilih Semua");
        }
    }

    private void setupListeners() {
        buttonToggleSelectAll.setOnClickListener(v -> {
            boolean shouldSelectAll = !pageSelectAdapter.isAllSelected();
            pageSelectAdapter.selectAll(shouldSelectAll);
        });

        buttonShareWhatsApp.setOnClickListener(v -> executeExport(ExportHelper.ExportTarget.SHARE_WHATSAPP));
        buttonShareGeneral.setOnClickListener(v -> executeExport(ExportHelper.ExportTarget.SHARE_GENERAL));
        buttonSaveLocal.setOnClickListener(v -> executeExport(ExportHelper.ExportTarget.SAVE_LOCAL));
    }

    private void executeExport(ExportHelper.ExportTarget target) {
        List<Integer> selectedIndices = pageSelectAdapter.getSelectedIndices();
        if (selectedIndices.isEmpty()) {
            Toast.makeText(getContext(), "Silakan pilih minimal 1 halaman terlebih dahulu", Toast.LENGTH_SHORT).show();
            return;
        }

        ExportHelper.ExportFormat format = chipFormatPdf.isChecked()
                ? ExportHelper.ExportFormat.PDF
                : ExportHelper.ExportFormat.IMAGE;

        setLoading(true);

        ExportHelper.processExport(getContext(), nasyidTitle, imageUrls, selectedIndices, format, target, new ExportHelper.ExportCallback() {
            @Override
            public void onProgress(int current, int total, String statusMessage) {
                if (isAdded() && progressIndicator != null) {
                    int percent = Math.round(((float) current / total) * 100);
                    progressIndicator.setProgressCompat(percent, true);
                    textProgressStatus.setText(statusMessage);
                }
            }

            @Override
            public void onSuccess(String message, Uri uri) {
                if (isAdded()) {
                    setLoading(false);
                    Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
                    dismiss();
                }
            }

            @Override
            public void onError(String errorMessage) {
                if (isAdded()) {
                    setLoading(false);
                    Toast.makeText(getContext(), errorMessage, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void setLoading(boolean loading) {
        if (!isAdded()) return;
        layoutProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        buttonShareWhatsApp.setEnabled(!loading);
        buttonShareGeneral.setEnabled(!loading);
        buttonSaveLocal.setEnabled(!loading);
        buttonToggleSelectAll.setEnabled(!loading);
        setCancelable(!loading);
    }
}
