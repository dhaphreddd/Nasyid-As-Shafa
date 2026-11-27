package com.example.nasyidasshafa.utils;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.pdf.PdfDocument;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Log;

import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ExportHelper {

    private static final String TAG = "ExportHelper";
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    public interface ExportCallback {
        void onProgress(int current, int total, String statusMessage);
        void onSuccess(String message, Uri uri);
        void onError(String errorMessage);
    }

    public enum ExportFormat {
        IMAGE,
        PDF
    }

    public enum ExportTarget {
        SHARE_WHATSAPP,
        SHARE_GENERAL,
        SAVE_LOCAL
    }

    /**
     * Memproses ekspor gambar sesuai format, target, dan halaman yang dipilih.
     */
    public static void processExport(Context context,
                                     String nasyidTitle,
                                     List<String> allImageUrls,
                                     List<Integer> selectedIndices,
                                     ExportFormat format,
                                     ExportTarget target,
                                     ExportCallback callback) {

        if (selectedIndices == null || selectedIndices.isEmpty()) {
            callback.onError("Pilih minimal satu halaman.");
            return;
        }

        String safeTitle = nasyidTitle != null && !nasyidTitle.trim().isEmpty()
                ? nasyidTitle.replaceAll("[^a-zA-Z0-9_-]", "_")
                : "Nasyid";

        EXECUTOR.execute(() -> {
            try {
                if (format == ExportFormat.PDF) {
                    File pdfFile = createPdfStream(context, safeTitle, allImageUrls, selectedIndices, callback);

                    if (pdfFile == null || !pdfFile.exists()) {
                        postError(callback, "Gagal menyusun dokumen PDF.");
                        return;
                    }

                    if (target == ExportTarget.SAVE_LOCAL) {
                        Uri savedUri = savePdfToPublicStorage(context, safeTitle, pdfFile);
                        if (savedUri != null) {
                            postSuccess(callback, "PDF berhasil disimpan ke folder Dokumen/Download", savedUri);
                        } else {
                            postError(callback, "Gagal menyimpan file PDF ke penyimpanan lokal.");
                        }
                    } else {
                        // Share (WhatsApp or Chooser)
                        Uri contentUri = FileProvider.getUriForFile(context,
                                context.getPackageName() + ".fileprovider", pdfFile);
                        boolean isWhatsApp = (target == ExportTarget.SHARE_WHATSAPP);
                        sharePdf(context, contentUri, safeTitle, isWhatsApp);
                        postSuccess(callback, "Membuka menu bagikan PDF...", contentUri);
                    }

                } else { // ExportFormat.IMAGE
                    if (target == ExportTarget.SAVE_LOCAL) {
                        int savedCount = saveImagesStreamToGallery(context, safeTitle, allImageUrls, selectedIndices, callback);
                        postSuccess(callback, savedCount + " gambar berhasil disimpan ke Galeri!", null);
                    } else {
                        List<Uri> contentUris = saveImagesStreamToCache(context, safeTitle, allImageUrls, selectedIndices, callback);
                        boolean isWhatsApp = (target == ExportTarget.SHARE_WHATSAPP);
                        shareImages(context, contentUris, safeTitle, isWhatsApp);
                        postSuccess(callback, "Membuka menu bagikan gambar...", null);
                    }
                }

            } catch (Exception e) {
                Log.e(TAG, "Error in processExport", e);
                postError(callback, "Terjadi kesalahan: " + e.getLocalizedMessage());
            }
        });
    }

    /**
     * Membuat dokumen PDF dari list bitmap secara streaming (recycle per halaman) agar hemat RAM.
     */
    private static File createPdfStream(Context context, String title, List<String> allUrls, List<Integer> indices, ExportCallback callback) {
        PdfDocument document = new PdfDocument();
        int total = indices.size();
        float maxDimension = 1600f;
        boolean hasPages = false;

        try {
            for (int i = 0; i < total; i++) {
                int index = indices.get(i);
                String url = allUrls.get(index);
                final int currentProgress = i + 1;
                postProgress(callback, currentProgress, total, "Memproses PDF halaman " + currentProgress + " dari " + total + "...");

                Bitmap bmp = Glide.with(context.getApplicationContext())
                        .asBitmap()
                        .load(url)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .submit()
                        .get();

                if (bmp != null) {
                    try {
                        int originalWidth = bmp.getWidth();
                        int originalHeight = bmp.getHeight();
                        float scale = 1.0f;
                        if (originalWidth > maxDimension || originalHeight > maxDimension) {
                            scale = Math.min(maxDimension / originalWidth, maxDimension / originalHeight);
                        }

                        int scaledWidth = Math.max(1, Math.round(originalWidth * scale));
                        int scaledHeight = Math.max(1, Math.round(originalHeight * scale));

                        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(scaledWidth, scaledHeight, currentProgress).create();
                        PdfDocument.Page page = document.startPage(pageInfo);
                        Canvas canvas = page.getCanvas();

                        Rect destRect = new Rect(0, 0, scaledWidth, scaledHeight);
                        canvas.drawBitmap(bmp, null, destRect, null);
                        document.finishPage(page);
                        hasPages = true;
                    } finally {
                        bmp.recycle();
                    }
                }
            }

            if (!hasPages) return null;

            File cacheDir = new File(context.getCacheDir(), "shared_pdfs");
            if (!cacheDir.exists()) cacheDir.mkdirs();

            File outFile = new File(cacheDir, title + "_" + System.currentTimeMillis() + ".pdf");
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                document.writeTo(fos);
            }
            return outFile;

        } catch (Exception e) {
            Log.e(TAG, "createPdfStream error", e);
            return null;
        } finally {
            document.close();
        }
    }

    /**
     * Simpan file PDF ke Public Storage (Downloads / Documents) via MediaStore (Android 10+) atau File langsung.
     */
    private static Uri savePdfToPublicStorage(Context context, String title, File sourcePdfFile) {
        String fileName = title + "_" + System.currentTimeMillis() + ".pdf";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver resolver = context.getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
            values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
            values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/NasyidAsShafa");

            Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri != null) {
                try (OutputStream os = resolver.openOutputStream(uri);
                     InputStream is = new java.io.FileInputStream(sourcePdfFile)) {
                    byte[] buffer = new byte[8192];
                    int len;
                    while ((len = is.read(buffer)) > 0) {
                        os.write(buffer, 0, len);
                    }
                    return uri;
                } catch (Exception e) {
                    Log.e(TAG, "Error writing PDF to MediaStore", e);
                }
            }
        } else {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "NasyidAsShafa");
            if (!dir.exists()) dir.mkdirs();
            File dest = new File(dir, fileName);
            try (OutputStream os = new FileOutputStream(dest);
                 InputStream is = new java.io.FileInputStream(sourcePdfFile)) {
                byte[] buffer = new byte[8192];
                int len;
                while ((len = is.read(buffer)) > 0) {
                    os.write(buffer, 0, len);
                }
                MediaScannerConnection.scanFile(context, new String[]{dest.getAbsolutePath()}, new String[]{"application/pdf"}, null);
                return Uri.fromFile(dest);
            } catch (Exception e) {
                Log.e(TAG, "Error saving PDF on legacy Android", e);
            }
        }
        return null;
    }

    /**
     * Menyimpan banyak bitmap ke galeri lokal (Pictures/NasyidAsShafa) secara streaming.
     */
    private static int saveImagesStreamToGallery(Context context, String title, List<String> allUrls, List<Integer> indices, ExportCallback callback) {
        int saved = 0;
        int total = indices.size();
        ContentResolver resolver = context.getContentResolver();

        for (int i = 0; i < total; i++) {
            int pageNum = indices.get(i) + 1;
            String url = allUrls.get(indices.get(i));
            final int currentProgress = i + 1;
            postProgress(callback, currentProgress, total, "Menyimpan ke Galeri (" + currentProgress + "/" + total + ")...");

            try {
                Bitmap bmp = Glide.with(context.getApplicationContext())
                        .asBitmap()
                        .load(url)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .submit()
                        .get();

                if (bmp != null) {
                    try {
                        String fileName = title + "_hal_" + pageNum + "_" + System.currentTimeMillis() + ".jpg";
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            ContentValues values = new ContentValues();
                            values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                            values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/NasyidAsShafa");

                            Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                            if (uri != null) {
                                try (OutputStream os = resolver.openOutputStream(uri)) {
                                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, os);
                                    saved++;
                                }
                            }
                        } else {
                            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "NasyidAsShafa");
                            if (!dir.exists()) dir.mkdirs();
                            File dest = new File(dir, fileName);
                            try (OutputStream os = new FileOutputStream(dest)) {
                                bmp.compress(Bitmap.CompressFormat.JPEG, 92, os);
                                saved++;
                                MediaScannerConnection.scanFile(context, new String[]{dest.getAbsolutePath()}, new String[]{"image/jpeg"}, null);
                            }
                        }
                    } finally {
                        bmp.recycle();
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error saving image stream to gallery", e);
            }
        }
        return saved;
    }

    /**
     * Simpan bitmap ke direktori cache sementara untuk dibagikan via FileProvider secara streaming.
     */
    private static List<Uri> saveImagesStreamToCache(Context context, String title, List<String> allUrls, List<Integer> indices, ExportCallback callback) {
        List<Uri> uris = new ArrayList<>();
        int total = indices.size();
        File cacheDir = new File(context.getCacheDir(), "shared_images");
        if (!cacheDir.exists()) cacheDir.mkdirs();

        for (int i = 0; i < total; i++) {
            int pageNum = indices.get(i) + 1;
            String url = allUrls.get(indices.get(i));
            final int currentProgress = i + 1;
            postProgress(callback, currentProgress, total, "Menyiapkan gambar (" + currentProgress + "/" + total + ")...");

            try {
                Bitmap bmp = Glide.with(context.getApplicationContext())
                        .asBitmap()
                        .load(url)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .submit()
                        .get();

                if (bmp != null) {
                    try {
                        String fileName = title + "_hal_" + pageNum + ".jpg";
                        File file = new File(cacheDir, fileName);
                        try (FileOutputStream fos = new FileOutputStream(file)) {
                            bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos);
                            Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".fileprovider", file);
                            uris.add(uri);
                        }
                    } finally {
                        bmp.recycle();
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "Error writing share stream cache image", e);
            }
        }
        return uris;
    }

    /**
     * Membuka share intent untuk PDF.
     */
    private static void sharePdf(Context context, Uri contentUri, String title, boolean isWhatsApp) {
        MAIN_HANDLER.post(() -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM, contentUri);
            intent.putExtra(Intent.EXTRA_SUBJECT, title);
            intent.putExtra(Intent.EXTRA_TEXT, "Nasyid As-Shafa: " + title);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            if (isWhatsApp) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if (isPackageInstalled(context, "com.whatsapp")) {
                    intent.setPackage("com.whatsapp");
                    context.startActivity(intent);
                    return;
                } else if (isPackageInstalled(context, "com.whatsapp.w4b")) {
                    intent.setPackage("com.whatsapp.w4b");
                    context.startActivity(intent);
                    return;
                }
            }

            Intent chooser = Intent.createChooser(intent, "Bagikan PDF: " + title);
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(chooser);
        });
    }

    /**
     * Membuka share intent untuk gambar (single atau multiple).
     */
    private static void shareImages(Context context, List<Uri> contentUris, String title, boolean isWhatsApp) {
        MAIN_HANDLER.post(() -> {
            if (contentUris == null || contentUris.isEmpty()) return;

            Intent intent;
            if (contentUris.size() == 1) {
                intent = new Intent(Intent.ACTION_SEND);
                intent.setType("image/*");
                intent.putExtra(Intent.EXTRA_STREAM, contentUris.get(0));
            } else {
                intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
                intent.setType("image/*");
                intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, new ArrayList<>(contentUris));
            }

            intent.putExtra(Intent.EXTRA_SUBJECT, title);
            intent.putExtra(Intent.EXTRA_TEXT, "Nasyid As-Shafa: " + title);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            if (isWhatsApp) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if (isPackageInstalled(context, "com.whatsapp")) {
                    intent.setPackage("com.whatsapp");
                    context.startActivity(intent);
                    return;
                } else if (isPackageInstalled(context, "com.whatsapp.w4b")) {
                    intent.setPackage("com.whatsapp.w4b");
                    context.startActivity(intent);
                    return;
                }
            }

            Intent chooser = Intent.createChooser(intent, "Bagikan Gambar: " + title);
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(chooser);
        });
    }

    private static boolean isPackageInstalled(Context context, String packageName) {
        try {
            context.getPackageManager().getPackageInfo(packageName, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private static void postProgress(ExportCallback callback, int current, int total, String status) {
        if (callback != null) {
            MAIN_HANDLER.post(() -> callback.onProgress(current, total, status));
        }
    }

    private static void postSuccess(ExportCallback callback, String message, Uri uri) {
        if (callback != null) {
            MAIN_HANDLER.post(() -> callback.onSuccess(message, uri));
        }
    }

    private static void postError(ExportCallback callback, String errorMessage) {
        if (callback != null) {
            MAIN_HANDLER.post(() -> callback.onError(errorMessage));
        }
    }
}
