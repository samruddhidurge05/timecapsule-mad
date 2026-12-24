const crypto = require("crypto");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");
const { haversineDistanceMeters, isWithinUnlockRadius } = require("./geo");

admin.initializeApp();
const db = admin.firestore();

const MAX_GPS_ACCURACY_METERS = 150;
const QR_PREFIX = "TCQR:";
const QR_RATE_LIMIT_MAX_ATTEMPTS = 10;
const QR_RATE_LIMIT_WINDOW_MS = 60 * 1000;

function sha256(input) {
  return crypto.createHash("sha256").update(input).digest("hex");
}

function assertAuthenticated(request) {
  if (!request.auth || !request.auth.uid) {
    throw new HttpsError("unauthenticated", "Authentication is required.");
  }
  return request.auth.uid;
}

async function recordUnlockAndFetchContent(uid, memoryId, unlockMethod) {
  const unlockId = `${uid}_${memoryId}`;
  const unlockRef = db.collection("memoryUnlocks").doc(unlockId);
  const contentRef = db.collection("memoryContent").doc(memoryId);

  const [existingUnlock, contentSnap] = await Promise.all([
    unlockRef.get(),
    contentRef.get(),
  ]);

  let alreadyUnlocked = existingUnlock.exists;
  if (!alreadyUnlocked) {
    await unlockRef.set({
      unlockId,
      userId: uid,
      memoryId,
      unlockMethod,
      unlockedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
  }

  const contentData = contentSnap.exists ? contentSnap.data() : {};
  return {
    alreadyUnlocked,
    content: {
      message: contentData.message || "",
      imagePaths: Array.isArray(contentData.imagePaths) ? contentData.imagePaths : [],
      additionalContent: contentData.additionalContent || "",
    },
  };
}

/**
 * GPS-based proximity unlock.
 * Note: Standard GPS coordinates from a client device are prototype-level verification
 * and cannot fully prevent hardware/OS-level location spoofing.
 */
exports.unlockMemoryByGps = onCall(async (request) => {
  const uid = assertAuthenticated(request);
  const { memoryId, latitude, longitude, accuracyMeters } = request.data || {};

  if (!memoryId || typeof memoryId !== "string") {
    throw new HttpsError("invalid-argument", "Valid memoryId is required.");
  }
  if (
    typeof latitude !== "number" ||
    typeof longitude !== "number" ||
    latitude < -90 ||
    latitude > 90 ||
    longitude < -180 ||
    longitude > 180
  ) {
    throw new HttpsError("invalid-argument", "Valid latitude and longitude are required.");
  }

  const memorySnap = await db.collection("memories").doc(memoryId).get();
  if (!memorySnap.exists) {
    throw new HttpsError("not-found", "Memory not found.");
  }

  const memory = memorySnap.data();
  if (!memory.isActive) {
    throw new HttpsError("failed-precondition", "This memory is no longer active.");
  }
  if (memory.visibility === "PRIVATE" && memory.creatorId !== uid) {
    throw new HttpsError("permission-denied", "Private memories cannot be unlocked by other users.");
  }
  if (memory.unlockType !== "GPS") {
    throw new HttpsError("failed-precondition", "This memory requires QR code unlocking.");
  }

  const unlockRadius = typeof memory.unlockRadius === "number" ? memory.unlockRadius : 100;
  const distanceMeters = haversineDistanceMeters(
    latitude,
    longitude,
    memory.latitude,
    memory.longitude
  );

  const check = isWithinUnlockRadius(
    distanceMeters,
    unlockRadius,
    typeof accuracyMeters === "number" ? accuracyMeters : 999,
    MAX_GPS_ACCURACY_METERS
  );

  if (!check.allowed) {
    if (check.reason === "GPS_ACCURACY_TOO_LOW") {
      throw new HttpsError(
        "failed-precondition",
        `GPS accuracy (${Math.round(accuracyMeters || 0)}m) is too low. Move outdoors for a clearer signal.`
      );
    }
    throw new HttpsError(
      "failed-precondition",
      `You are ${Math.round(distanceMeters)}m away. Move within ${unlockRadius}m to unlock this capsule.`
    );
  }

  const result = await recordUnlockAndFetchContent(uid, memoryId, "GPS");
  return {
    unlocked: true,
    alreadyUnlocked: result.alreadyUnlocked,
    distanceMeters: Math.round(distanceMeters),
    content: result.content,
  };
});

/**
 * Generates an opaque, random QR token for a QR-locked memory owned by the caller.
 */
exports.generateQrToken = onCall(async (request) => {
  const uid = assertAuthenticated(request);
  const { memoryId } = request.data || {};

  if (!memoryId || typeof memoryId !== "string") {
    throw new HttpsError("invalid-argument", "Valid memoryId is required.");
  }

  const memorySnap = await db.collection("memories").doc(memoryId).get();
  if (!memorySnap.exists) {
    throw new HttpsError("not-found", "Memory not found.");
  }

  const memory = memorySnap.data();
  if (memory.creatorId !== uid) {
    throw new HttpsError("permission-denied", "Only the creator can generate a QR token.");
  }
  if (!memory.isActive) {
    throw new HttpsError("failed-precondition", "Cannot generate QR for an inactive memory.");
  }

  const rawToken = crypto.randomBytes(24).toString("hex");
  const tokenHash = sha256(rawToken);

  await db.collection("memoryQrTokens").doc(tokenHash).set({
    tokenHash,
    memoryId,
    creatorId: uid,
    isActive: true,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });

  return {
    memoryId,
    qrPayload: `${QR_PREFIX}${rawToken}`,
  };
});

/**
 * Validates an opaque QR token with rate limiting and unlocks the associated memory.
 */
exports.unlockMemoryByQr = onCall(async (request) => {
  const uid = assertAuthenticated(request);
  const { qrPayload } = request.data || {};

  // Rate limit check per user
  const rateRef = db.collection("qrRateLimits").doc(uid);
  const now = Date.now();
  await db.runTransaction(async (tx) => {
    const snap = await tx.get(rateRef);
    const data = snap.exists ? snap.data() : { count: 0, windowStart: now };
    if (now - data.windowStart > QR_RATE_LIMIT_WINDOW_MS) {
      tx.set(rateRef, { count: 1, windowStart: now });
    } else if (data.count >= QR_RATE_LIMIT_MAX_ATTEMPTS) {
      throw new HttpsError(
        "resource-exhausted",
        "Too many QR scan attempts. Please wait a minute and try again."
      );
    } else {
      tx.set(rateRef, { count: data.count + 1, windowStart: data.windowStart });
    }
  });

  if (!qrPayload || typeof qrPayload !== "string" || !qrPayload.startsWith(QR_PREFIX)) {
    throw new HttpsError("invalid-argument", "Invalid TimeCapsule QR code.");
  }

  const rawToken = qrPayload.slice(QR_PREFIX.length).trim();
  if (!rawToken || rawToken.length < 16) {
    throw new HttpsError("invalid-argument", "Malformed TimeCapsule QR token.");
  }

  const tokenHash = sha256(rawToken);
  const tokenSnap = await db.collection("memoryQrTokens").doc(tokenHash).get();
  if (!tokenSnap.exists || !tokenSnap.data().isActive) {
    throw new HttpsError("not-found", "This QR code is invalid or has been revoked.");
  }

  const { memoryId } = tokenSnap.data();
  const memorySnap = await db.collection("memories").doc(memoryId).get();
  if (!memorySnap.exists || !memorySnap.data().isActive) {
    throw new HttpsError("not-found", "Associated memory is unavailable.");
  }

  const memory = memorySnap.data();
  // Prevent QR scanning from bypassing private-memory restrictions
  if (memory.visibility === "PRIVATE" && memory.creatorId !== uid) {
    throw new HttpsError("permission-denied", "This memory is private to its creator.");
  }

  const result = await recordUnlockAndFetchContent(uid, memoryId, "QR");
  return {
    unlocked: true,
    alreadyUnlocked: result.alreadyUnlocked,
    memoryId,
    memoryTitle: memory.title,
    content: result.content,
  };
});
