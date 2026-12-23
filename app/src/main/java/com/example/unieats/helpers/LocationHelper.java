package com.example.unieats.helpers;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;

import androidx.core.content.ContextCompat;

import com.example.unieats.entities.Restaurant;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Device location (platform LocationManager, no Play Services) and address geocoding. */
public final class LocationHelper {

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private LocationHelper() {
    }

    public static boolean hasPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /** Freshest last-known fix from any provider, or null when unavailable / not permitted. */
    @SuppressWarnings("MissingPermission")
    public static Location lastKnownLocation(Context context) {
        if (!hasPermission(context)) return null;
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return null;
        Location best = null;
        for (String provider : lm.getProviders(true)) {
            try {
                Location l = lm.getLastKnownLocation(provider);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            } catch (SecurityException ignored) {
                // permission revoked between check and call
            }
        }
        return best;
    }

    /** Fills distance fields of restaurants that have coordinates. */
    public static void applyDistances(Context context, List<Restaurant> restaurants) {
        Location me = lastKnownLocation(context);
        if (me == null) return;
        float[] out = new float[1];
        for (Restaurant r : restaurants) {
            if (r.getLatitude() == null || r.getLongitude() == null) continue;
            Location.distanceBetween(me.getLatitude(), me.getLongitude(), r.getLatitude(), r.getLongitude(), out);
            r.setDistanceMeters(out[0]);
            r.setDistance(formatDistance(out[0]));
        }
    }

    public static String formatDistance(float meters) {
        if (meters < 1000) return String.format(Locale.getDefault(), "%d m", Math.round(meters / 10f) * 10);
        return String.format(Locale.getDefault(), "%.1f km", meters / 1000f);
    }

    public interface GeocodeCallback {
        /** address == null when the address could not be resolved. */
        void onResult(Address address);
    }

    /** Resolves a free-text address off the main thread; result delivered on the main thread. */
    public static void geocode(Context context, String query, GeocodeCallback callback) {
        Context app = context.getApplicationContext();
        android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
        IO.execute(() -> {
            Address result = null;
            try {
                if (Geocoder.isPresent()) {
                    @SuppressWarnings("deprecation")
                    List<Address> list = new Geocoder(app, new Locale("vi", "VN")).getFromLocationName(query, 1);
                    if (list != null && !list.isEmpty()) result = list.get(0);
                }
            } catch (Exception ignored) {
                // network/geocoder failure: restaurant is saved without coordinates
            }
            Address finalResult = result;
            main.post(() -> callback.onResult(finalResult));
        });
    }
}
