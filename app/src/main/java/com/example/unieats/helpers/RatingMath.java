package com.example.unieats.helpers;

/**
 * Incremental update of a restaurant's average rating when a review is added, edited or removed.
 * Never round here: the result is stored and fed back in, so rounding would freeze the average. Round on display.
 */
public final class RatingMath {

    private RatingMath() {
    }

    public static double add(double avg, int count, int rating) {
        return (avg * count + rating) / (count + 1);
    }

    public static double edit(double avg, int count, int oldRating, int newRating) {
        if (count <= 0) return newRating;
        return (avg * count - oldRating + newRating) / count;
    }

    public static double remove(double avg, int count, int rating) {
        if (count <= 1) return 0;
        return Math.max(0, (avg * count - rating) / (count - 1));
    }
}
