package com.example.unieats;

import static org.junit.Assert.assertEquals;

import com.example.unieats.helpers.RatingMath;

import org.junit.Test;

public class RatingAndHoursTest {

    @Test
    public void addEditRemoveKeepAverageConsistent() {
        double avg = RatingMath.add(0, 0, 5);          // [5]
        assertEquals(5.0, avg, 1e-9);
        avg = RatingMath.add(avg, 1, 3);               // [5,3]
        assertEquals(4.0, avg, 1e-9);
        avg = RatingMath.edit(avg, 2, 3, 4);           // [5,4]
        assertEquals(4.5, avg, 1e-9);
        avg = RatingMath.remove(avg, 2, 5);            // [4]
        assertEquals(4.0, avg, 1e-9);
        assertEquals(0.0, RatingMath.remove(avg, 1, 4), 1e-9); // []
    }

    @Test
    public void averageRoundsToOneDecimal() {
        assertEquals(4.7, RatingMath.add(4.5, 2, 5), 1e-9); // 14/3 = 4.666..
    }
}
