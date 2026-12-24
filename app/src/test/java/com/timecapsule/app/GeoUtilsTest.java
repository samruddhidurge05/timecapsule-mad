package com.timecapsule.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.timecapsule.app.utils.GeoUtils;
import org.junit.Test;

public class GeoUtilsTest {

    @Test
    public void haversineDistance_samePoint_isZero() {
        double d = GeoUtils.haversineDistanceMeters(19.2288, 72.8541, 19.2288, 72.8541);
        assertEquals(0.0, d, 0.001);
    }

    @Test
    public void haversineDistance_knownPoints_withinExpectedRange() {
        double d = GeoUtils.haversineDistanceMeters(19.2421, 72.7850, 19.2775, 72.7876);
        assertTrue("Expected distance ~3.9km, got " + d, d > 3500 && d < 4500);
    }

    @Test
    public void formatDistance_metersAndKilometers() {
        assertEquals("Distance unknown", GeoUtils.formatDistance(-1));
        assertEquals("85 m away", GeoUtils.formatDistance(85.2));
        assertEquals("2.5 km away", GeoUtils.formatDistance(2500.0));
    }
}
