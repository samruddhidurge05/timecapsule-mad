package com.timecapsule.app.utils;

import com.firebase.geofire.GeoFireUtils;
import com.firebase.geofire.GeoLocation;
import java.util.Locale;

public final class GeoUtils {
    private static final double EARTH_RADIUS_METERS = 6371000.0;

    private GeoUtils() {
    }

    public static double haversineDistanceMeters(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_METERS * c;
    }

    public static String formatDistance(double distanceMeters) {
        if (distanceMeters < 0) {
            return "Distance unknown";
        }
        if (distanceMeters < 1000) {
            return String.format(Locale.getDefault(), "%d m away", Math.round(distanceMeters));
        }
        return String.format(Locale.getDefault(), "%.1f km away", distanceMeters / 1000.0);
    }

    public static String encodeGeohash(double latitude, double longitude) {
        return GeoFireUtils.getGeoHashForLocation(new GeoLocation(latitude, longitude));
    }
}
