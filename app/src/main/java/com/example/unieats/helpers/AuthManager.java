package com.example.unieats.helpers;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import com.example.unieats.activities.auth.SigninActivity;

/** Session state comes from Firebase Authentication (persisted by the SDK across restarts). */
public class AuthManager {

    public static boolean isLoggedIn(Context context) {
        return FirebaseManager.getInstance().isLoggedIn();
    }

    public static void logout(Activity activity) {
        DataRepository.signOut();
        goToSignin(activity);
    }

    public static void goToSignin(Activity activity) {
        Intent intent = new Intent(activity, SigninActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
