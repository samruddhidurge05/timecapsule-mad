const test = require("node:test");
const assert = require("node:assert/strict");
const { haversineDistanceMeters, isWithinUnlockRadius } = require("../src/geo");

test("haversineDistanceMeters returns 0 for identical coordinates", () => {
  const d = haversineDistanceMeters(19.2288, 72.8541, 19.2288, 72.8541);
  assert.equal(d, 0);
});

test("haversineDistanceMeters computes accurate distance between Gorai Beach and Uttan Beach", () => {
  // Gorai Beach (~19.2421, 72.7850) to Uttan Beach (~19.2775, 72.7876) ~ 3.9 km
  const d = haversineDistanceMeters(19.2421, 72.7850, 19.2775, 72.7876);
  assert.ok(d > 3500 && d < 4500, `Expected ~3940m, got ${d}`);
});

test("isWithinUnlockRadius allows valid reading inside radius", () => {
  const res = isWithinUnlockRadius(42, 100, 18);
  assert.equal(res.allowed, true);
  assert.equal(res.reason, "OK");
});

test("isWithinUnlockRadius rejects reading outside radius", () => {
  const res = isWithinUnlockRadius(145, 100, 12);
  assert.equal(res.allowed, false);
  assert.equal(res.reason, "OUTSIDE_UNLOCK_RADIUS");
});

test("isWithinUnlockRadius rejects low-accuracy GPS reading", () => {
  const res = isWithinUnlockRadius(25, 100, 220);
  assert.equal(res.allowed, false);
  assert.equal(res.reason, "GPS_ACCURACY_TOO_LOW");
});
