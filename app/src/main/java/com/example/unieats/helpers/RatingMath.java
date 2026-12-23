package com.example.unieats.helpers;

/** Incremental update of a restaurant's average rating when a review is added, edited or removed. */
public final class RatingMath {

    private RatingMath() {
    }

    public static double add(double avg, int count, int rating) {
        return round1((avg * count + rating) / (count + 1));
    }

    public static double edit(double avg, int count, int oldRating, int newRating) {
        if (count <= 0) return round1(newRating);
        return round1((avg * count - oldRating + newRating) / count);
    }

    public static double remove(double avg, int count, int rating) {
        if (count <= 1) return 0;
        return round1(Math.max(0, (avg * count - rating) / (count - 1)));
    }

    static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
