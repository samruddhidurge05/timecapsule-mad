/**
 * Fictional Demonstration Data Seeder for TimeCapsule (Mumbai / Borivali / Mira Road / Uttan).
 *
 * IMPORTANT:
 * 1. All seeded stories and creators are clearly marked as fictional demonstration content.
 * 2. Before running, verify/confirm each location's pinned latitude & longitude in Google Maps
 *    and place your Firebase Admin SDK serviceAccountKey.json in firebase/ (gitignored).
 *
 * Usage:
 *   npm install firebase-admin ngeohash --prefix functions
 *   GOOGLE_APPLICATION_CREDENTIALS=./serviceAccountKey.json node firebase/seed-mumbai-data.js
 */

const admin = require("firebase-admin");
const crypto = require("crypto");

if (!admin.apps.length) {
  admin.initializeApp();
}
const db = admin.firestore();

// Simple base32 geohash encoder (matches GeoFireUtils 10-char precision)
const BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz";
function encodeGeohash(lat, lon, precision = 10) {
  let idx = 0;
  let bit = 0;
  let evenBit = true;
  let geohash = "";
  let latMin = -90, latMax = 90;
  let lonMin = -180, lonMax = 180;

  while (geohash.length < precision) {
    if (evenBit) {
      const lonMid = (lonMin + lonMax) / 2;
      if (lon >= lonMid) {
        idx = idx * 2 + 1;
        lonMin = lonMid;
      } else {
        idx = idx * 2;
        lonMax = lonMid;
      }
    } else {
      const latMid = (latMin + latMax) / 2;
      if (lat >= latMid) {
        idx = idx * 2 + 1;
        latMin = latMid;
      } else {
        idx = idx * 2;
        latMax = latMid;
      }
    }
    evenBit = !evenBit;
    if (++bit === 5) {
      geohash += BASE32.charAt(idx);
      bit = 0;
      idx = 0;
    }
  }
  return geohash;
}

const DEMO_MEMORIES = [
  {
    memoryId: "demo_gorai_sunset",
    title: "The Sunset I Will Never Forget",
    category: "Nostalgia",
    locationName: "Gorai Beach, Borivali West",
    latitude: 19.2421,
    longitude: 72.7850,
    unlockType: "GPS",
    unlockRadius: 150,
    creatorDisplayName: "Demo Archivist (Fictional)",
    message: "[Fictional Demo] We took the last ferry across Gorai Creek just as the Arabian Sea turned copper and gold. Nobody spoke for ten minutes—just the sound of waves and distant temple bells.",
  },
  {
    memoryId: "demo_kanheri_caves",
    title: "Stories Written in Stone",
    category: "Heritage",
    locationName: "Kanheri Caves, SGNP",
    latitude: 19.2089,
    longitude: 72.9062,
    unlockType: "GPS",
    unlockRadius: 120,
    creatorDisplayName: "Demo Archivist (Fictional)",
    message: "[Fictional Demo] Standing inside the Chaitya Hall, it is humbling to think how many monsoon seasons these basalt carvings have quietly witnessed over two millennia.",
  },
  {
    memoryId: "demo_sgnp_breath",
    title: "A Breath of Fresh Air",
    category: "Nature",
    locationName: "Sanjay Gandhi National Park",
    latitude: 19.2147,
    longitude: 72.9106,
    unlockType: "GPS",
    unlockRadius: 150,
    creatorDisplayName: "Demo Archivist (Fictional)",
    message: "[Fictional Demo] Early morning mist along the Shilonda trail—ten minutes away from the city traffic, yet it feels like another century altogether.",
  },
  {
    memoryId: "demo_veer_savarkar",
    title: "My Evening Escape",
    category: "Personal Reflections",
    locationName: "Swatantrya Veer Savarkar Udyan, Borivali",
    latitude: 19.2314,
    longitude: 72.8511,
    unlockType: "GPS",
    unlockRadius: 100,
    creatorDisplayName: "Anonymous Explorer (Demo)",
    message: "[Fictional Demo] Every exam season, this quiet bench near the rain trees was where I came to catch my breath and remind myself that everything passes.",
  },
  {
    memoryId: "demo_joggers_park_mira",
    title: "Morning Thoughts",
    category: "Inspiration",
    locationName: "Shaheed Major Kaustubh Rane Joggers Park, Mira Road",
    latitude: 19.2813,
    longitude: 72.8689,
    unlockType: "GPS",
    unlockRadius: 100,
    creatorDisplayName: "Demo Archivist (Fictional)",
    message: "[Fictional Demo] Six laps before sunrise, a cup of cutting chai outside the gate, and a notebook full of plans for the year ahead.",
  },
  {
    memoryId: "demo_iskcon_mira",
    title: "Evening Aarti Echoes",
    category: "Heritage",
    locationName: "ISKCON Mira Road",
    latitude: 19.2855,
    longitude: 72.8742,
    unlockType: "GPS",
    unlockRadius: 100,
    creatorDisplayName: "Demo Archivist (Fictional)",
    message: "[Fictional Demo] The courtyard lamps flickering against the dusk sky—a moment of stillness in the middle of a busy week.",
  },
  {
    memoryId: "demo_rambhau_mhalgi",
    title: "Post-Monsoon Walk",
    category: "Friendship",
    locationName: "Late Rambhau Mhalgi Udyan, Mira Road",
    latitude: 19.2792,
    longitude: 72.8615,
    unlockType: "GPS",
    unlockRadius: 100,
    creatorDisplayName: "Demo Archivist (Fictional)",
    message: "[Fictional Demo] Four friends, one shared umbrella, and an hour of terrible jokes after our last college viva.",
  },
  {
    memoryId: "demo_savitribai_udyan",
    title: "Quiet Afternoon Chapter",
    category: "College Life",
    locationName: "Dnyan Jyoti Savitribai Phule Udyan, Mira Road",
    latitude: 19.2830,
    longitude: 72.8598,
    unlockType: "GPS",
    unlockRadius: 100,
    creatorDisplayName: "Demo Archivist (Fictional)",
    message: "[Fictional Demo] Finished reading an entire novel on the shaded stone bench while the evening breeze picked up.",
  },
  {
    memoryId: "demo_beverly_park",
    title: "Lanterns at Beverly Park",
    category: "Nostalgia",
    locationName: "Reservation No. 299 Garden, Beverly Park",
    latitude: 19.2901,
    longitude: 72.8695,
    unlockType: "GPS",
    unlockRadius: 100,
    creatorDisplayName: "Demo Archivist (Fictional)",
    message: "[Fictional Demo] Diwali lanterns glowing from the surrounding balconies while children raced paper boats in the puddle.",
  },
  {
    memoryId: "demo_uttan_virgin",
    title: "Where Time Slows Down",
    category: "Travel",
    locationName: "Uttan Virgin Beach",
    latitude: 19.2825,
    longitude: 72.7852,
    unlockType: "GPS",
    unlockRadius: 150,
    creatorDisplayName: "Demo Archivist (Fictional)",
    message: "[Fictional Demo] Black volcanic rocks, salt air, and an unbroken horizon. No crowds—just the rhythm of the tide.",
  },
  {
    memoryId: "demo_uttan_beach",
    title: "Lighthouse Horizon",
    category: "Travel",
    locationName: "Uttan Beach",
    latitude: 19.2775,
    longitude: 72.7876,
    unlockType: "QR",
    unlockRadius: 100,
    creatorDisplayName: "Demo Archivist (Fictional)",
    message: "[Fictional Demo] Climbed up toward the lighthouse path before sunset. Leave a story here if you made it up the hill.",
  },
  {
    memoryId: "demo_chimaji_appa",
    title: "Echoes of Vasai Campaign",
    category: "Heritage",
    locationName: "Chimaji Appa Udyan, Bhayandar",
    latitude: 19.2994,
    longitude: 72.8519,
    unlockType: "GPS",
    unlockRadius: 120,
    creatorDisplayName: "Demo Archivist (Fictional)",
    message: "[Fictional Demo] A quiet tribute to Maratha heritage nestled right in the heart of Bhayandar.",
  },
];

const DEMO_TRAILS = [
  {
    trailId: "trail_mumbai_sunset",
    title: "Mumbai Sunset Trail",
    description: "Coastal capsules from Gorai Creek to the quiet shores of Uttan.",
    memoryIds: ["demo_gorai_sunset", "demo_uttan_virgin", "demo_uttan_beach"],
  },
  {
    trailId: "trail_borivali_nature",
    title: "Borivali Nature Trail",
    description: "Forest paths, ancient caves, and neighborhood greens in Borivali.",
    memoryIds: ["demo_sgnp_breath", "demo_kanheri_caves", "demo_veer_savarkar"],
  },
  {
    trailId: "trail_mira_road",
    title: "Mira Road Memories",
    description: "Everyday stories from parks and courtyards across Mira Road.",
    memoryIds: ["demo_joggers_park_mira", "demo_rambhau_mhalgi", "demo_savitribai_udyan", "demo_beverly_park"],
  },
  {
    trailId: "trail_heritage",
    title: "Heritage Discovery Trail",
    description: "Stone caves, temples, and historic landmarks across North Mumbai.",
    memoryIds: ["demo_kanheri_caves", "demo_iskcon_mira", "demo_chimaji_appa"],
  },
];

async function seed() {
  const now = admin.firestore.FieldValue.serverTimestamp();
  const batch = db.batch();

  for (const m of DEMO_MEMORIES) {
    const memRef = db.collection("memories").doc(m.memoryId);
    batch.set(memRef, {
      memoryId: m.memoryId,
      creatorId: "demo_seed_admin",
      creatorDisplayName: m.creatorDisplayName,
      title: m.title,
      category: m.category,
      locationName: m.locationName,
      latitude: m.latitude,
      longitude: m.longitude,
      geohash: encodeGeohash(m.latitude, m.longitude),
      visibility: "PUBLIC",
      unlockType: m.unlockType,
      unlockRadius: m.unlockRadius,
      coverImagePath: "",
      createdAt: now,
      updatedAt: now,
      isActive: true,
      isDemoData: true,
    });

    const contentRef = db.collection("memoryContent").doc(m.memoryId);
    batch.set(contentRef, {
      message: m.message,
      imagePaths: [],
      additionalContent: "Fictional demonstration capsule.",
      createdAt: now,
    });
  }

  for (const t of DEMO_TRAILS) {
    const trailRef = db.collection("memoryTrails").doc(t.trailId);
    batch.set(trailRef, {
      trailId: t.trailId,
      title: t.title,
      description: t.description,
      creatorId: "demo_seed_admin",
      coverImagePath: "",
      memoryIds: t.memoryIds,
      createdAt: now,
      isActive: true,
    });
  }

  await batch.commit();
  console.log(`Seeded ${DEMO_MEMORIES.length} demo memories and ${DEMO_TRAILS.length} trails.`);
}

seed().catch((err) => {
  console.error("Seed failed:", err);
  process.exit(1);
});
