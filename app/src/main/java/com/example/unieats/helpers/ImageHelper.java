package com.example.unieats.helpers;

import android.content.Context;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;

import com.bumptech.glide.Glide;
import com.example.unieats.R;

/** Loads remote (Cloudinary) image URLs with Glide; plain names resolve to bundled drawables (e.g. category icons). */
public final class ImageHelper {

    private ImageHelper() {
    }

    public static void loadDrawable(ImageView imageView, String image) {
        loadDrawable(imageView, image, R.mipmap.ic_launcher);
    }

    public static void loadDrawable(ImageView imageView, String image, @DrawableRes int fallbackResId) {
        if (imageView == null) {
            return;
        }
        if (image == null || image.trim().isEmpty()) {
            Glide.with(imageView).clear(imageView);
            imageView.setImageResource(fallbackResId);
            return;
        }

        String value = image.trim();
        if (value.startsWith("http://") || value.startsWith("https://") || value.startsWith("content://")) {
            Glide.with(imageView)
                    .load(value)
                    .placeholder(fallbackResId)
                    .error(fallbackResId)
                    .centerCrop()
                    .into(imageView);
            return;
        }

        Context context = imageView.getContext();
        int resId = context.getResources().getIdentifier(value, "drawable", context.getPackageName());
        imageView.setImageResource(resId != 0 ? resId : fallbackResId);
    }
}
