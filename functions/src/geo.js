const EARTH_RADIUS_METERS = 6371000;

/**
 * Computes the great-circle distance in meters between two WGS84 coordinates
 * using the Haversine formula.
 */
function haversineDistanceMeters(lat1, lon1, lat2, lon2) {
  if (
    typeof lat1 !== "number" ||
    typeof lon1 !== "number" ||
    typeof lat2 !== "number" ||
    typeof lon2 !== "number" ||
    Number.isNaN(lat1) ||
    Number.isNaN(lon1) ||
    Number.isNaN(lat2) ||
    Number.isNaN(lon2)
  ) {
    throw new Error("Invalid coordinates");
  }

  const toRad = (deg) => (deg * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(toRad(lat1)) *
      Math.cos(toRad(lat2)) *
      Math.sin(dLon / 2) *
      Math.sin(dLon / 2);
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  return EARTH_RADIUS_METERS * c;
}

/**
 * Validates whether a GPS reading is accurate enough and within the unlock radius.
 */
function isWithinUnlockRadius(distanceMeters, unlockRadiusMeters, accuracyMeters, maxAccuracyMeters = 150) {
  if (typeof accuracyMeters !== "number" || accuracyMeters < 0 || accuracyMeters > maxAccuracyMeters) {
    return { allowed: false, reason: "GPS_ACCURACY_TOO_LOW" };
  }
  if (distanceMeters > unlockRadiusMeters) {
    return { allowed: false, reason: "OUTSIDE_UNLOCK_RADIUS" };
  }
  return { allowed: true, reason: "OK" };
}

module.exports = {
  haversineDistanceMeters,
  isWithinUnlockRadius,
};
