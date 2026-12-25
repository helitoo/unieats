package com.example.unieats;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.unieats.entities.Restaurant;
import com.example.unieats.helpers.RatingMath;
import com.example.unieats.helpers.TextHelper;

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
    public void manySmallChangesStillMoveTheAverage() {
        double avg = 4.5;
        for (int count = 10; count < 110; count++) avg = RatingMath.add(avg, count, 5);
        assertEquals(545.0 / 110, avg, 1e-9); // stuck at 4.5 if intermediate results are rounded
        for (int count = 110; count > 10; count--) avg = RatingMath.remove(avg, count, 5);
        assertEquals(4.5, avg, 1e-9);
    }

    @Test
    public void openingHours() {
        int h = 60;
        assertTrue(Restaurant.isOpenAt(7 * h, 22 * h, 7 * h));
        assertFalse(Restaurant.isOpenAt(7 * h, 22 * h, 22 * h));
        assertTrue(Restaurant.isOpenAt(18 * h, 2 * h, h));       // overnight
        assertFalse(Restaurant.isOpenAt(18 * h, 2 * h, 12 * h));
        assertTrue(Restaurant.isOpenAt(0, 0, 12 * h));           // 00:00-00:00 = 24 hours
    }

    @Test
    public void searchIgnoresVietnameseAccents() {
        assertEquals("com tam ba ghien", TextHelper.removeAccents("Cơm Tấm Ba Ghiền"));
        assertEquals("duong dang van bi", TextHelper.removeAccents("Đường Đặng Văn Bi"));
        assertEquals("", TextHelper.removeAccents(null));
    }
}
