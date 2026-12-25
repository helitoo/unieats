package com.example.unieats.helpers;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CloudinaryManager {

    private static boolean isInitialized = false;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static final String CLOUD_NAME = "yugz9lo6";
    // Unsigned preset (images only, folder unieats/): the API secret never ships in the APK.
    public static final String UPLOAD_PRESET = "unieats_unsigned";

    public interface CloudinaryUploadListener {
        void onSuccess(String imageUrl);
        void onError(String error);
    }

    public interface MultiUploadListener {
        void onSuccess(List<String> imageUrls);
        void onError(String error);
    }

    public static synchronized void init(Context context) {
        if (isInitialized) return;
        Map<String, String> config = new HashMap<>();
        config.put("cloud_name", CLOUD_NAME);
        config.put("secure", "true");
        try {
            MediaManager.init(context.getApplicationContext(), config);
        } catch (IllegalStateException alreadyInitialized) {
            // MediaManager is a process-wide singleton; a second init is harmless.
        }
        isInitialized = true;
    }

    /** Upload one local image Uri to Cloudinary folder unieats/{folder}. */
    public static void uploadImage(Context context, Uri imageUri, String folder, CloudinaryUploadListener listener) {
        init(context);
        MediaManager.get().upload(imageUri)
                .unsigned(UPLOAD_PRESET)
                .option("folder", "unieats/" + (folder != null ? folder : "general"))
                .callback(new UploadCallback() {
                    // The SDK may re-run a failed upload later; reporting it again would post the review/restaurant twice.
                    private boolean reported = false;

                    private void reportOnce(Runnable outcome) {
                        MAIN.post(() -> {
                            if (reported) return;
                            reported = true;
                            outcome.run();
                        });
                    }

                    @Override public void onStart(String requestId) {}
                    @Override public void onProgress(String requestId, long bytes, long totalBytes) {}

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        String url = (String) resultData.get("secure_url");
                        reportOnce(() -> listener.onSuccess(url));
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        reportOnce(() -> listener.onError(error.getDescription()));
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {
                        reportOnce(() -> listener.onError(FirebaseManager.OFFLINE_MESSAGE));
                    }
                })
                .dispatch(context.getApplicationContext());
    }

    /** Upload several images sequentially; result URLs keep the input order. Empty input succeeds immediately. */
    public static void uploadImages(Context context, List<Uri> uris, String folder, MultiUploadListener listener) {
        if (!uris.isEmpty() && FirebaseManager.isOffline()) {
            listener.onError(FirebaseManager.OFFLINE_MESSAGE);
            return;
        }
        uploadNext(context, new ArrayList<>(uris), 0, folder, new ArrayList<>(), listener);
    }

    private static void uploadNext(Context context, List<Uri> uris, int index, String folder,
                                   List<String> done, MultiUploadListener listener) {
        if (index >= uris.size()) {
            listener.onSuccess(done);
            return;
        }
        uploadImage(context, uris.get(index), folder, new CloudinaryUploadListener() {
            @Override
            public void onSuccess(String imageUrl) {
                done.add(imageUrl);
                uploadNext(context, uris, index + 1, folder, done, listener);
            }

            @Override
            public void onError(String error) {
                listener.onError(error);
            }
        });
    }
}
