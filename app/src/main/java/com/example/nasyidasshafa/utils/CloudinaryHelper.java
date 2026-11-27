package com.example.nasyidasshafa.utils;

import android.content.Context;
import android.util.Log;
import com.cloudinary.android.MediaManager;
import com.example.nasyidasshafa.BuildConfig;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CloudinaryHelper {

    private static final String TAG = "CloudinaryHelper";
    private static boolean initialized = false;

    public static void init(Context context) {
        if (initialized) return;

        Map<String, Object> config = new HashMap<>();
        config.put("cloud_name", BuildConfig.CLOUDINARY_CLOUD_NAME);
        config.put("api_key", BuildConfig.CLOUDINARY_API_KEY);
        // shortcut: api_secret bundled in client for direct delete without backend, upgrade to Firebase Cloud Function when backend server is available
        config.put("api_secret", BuildConfig.CLOUDINARY_API_SECRET);

        // Validate that credentials are set
        if (BuildConfig.CLOUDINARY_CLOUD_NAME.isEmpty() ||
            BuildConfig.CLOUDINARY_API_KEY.isEmpty() ||
            BuildConfig.CLOUDINARY_API_SECRET.isEmpty()) {
            Log.e(TAG, "Cloudinary credentials not set. Please configure them in local.properties");
            return;
        }

        MediaManager.init(context, config);
        initialized = true;
    }

    public static void deleteImagesAsync(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) return;
        new Thread(() -> {
            for (String url : imageUrls) {
                String publicId = extractPublicId(url);
                if (publicId != null && !publicId.isEmpty()) {
                    try {
                        MediaManager.get().getCloudinary().uploader().destroy(publicId, Collections.emptyMap());
                        Log.d(TAG, "Cloudinary asset deleted: " + publicId);
                    } catch (Exception e) {
                        Log.e(TAG, "Failed to delete Cloudinary asset: " + publicId, e);
                    }
                }
            }
        }).start();
    }

    public static String extractPublicId(String url) {
        if (url == null || !url.contains("/upload/")) return null;
        try {
            String path = url.substring(url.indexOf("/upload/") + 8);
            if (path.matches("^v[0-9]+/.+")) {
                path = path.substring(path.indexOf('/') + 1);
            }
            int dotIndex = path.lastIndexOf('.');
            return dotIndex > 0 ? path.substring(0, dotIndex) : path;
        } catch (Exception e) {
            return null;
        }
    }
}
