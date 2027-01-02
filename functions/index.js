const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { randomInt } = require("node:crypto");

initializeApp();
const db = getFirestore();
const TOTAL_SPECIES = 1050;

function rarityForId(id) {
  // Mirrors CreatureCatalog's deterministic rarity schedule exactly.
  const idx = id - 1;
  const rarityIndex = (idx * 37 + 13) % TOTAL_SPECIES;
  if (id >= 1031) return "LEGENDARY"; // curated signature companions
  if (rarityIndex < 525) return "COMMON";
  if (rarityIndex < 788) return "UNCOMMON";
  if (rarityIndex < 945) return "RARE";
  if (rarityIndex < 1029) return "EPIC";
  return "LEGENDARY";
}

function chooseRarity() {
  // 50 / 25 / 15 / 8 / 2 percent, aligned with the in-app catalogue.
  const roll = randomInt(100);
  if (roll < 50) return "COMMON";
  if (roll < 75) return "UNCOMMON";
  if (roll < 90) return "RARE";
  if (roll < 98) return "EPIC";
  return "LEGENDARY";
}

function chooseSpecies(rarity) {
  const candidates = [];
  for (let id = 1; id <= TOTAL_SPECIES; id++) {
    if (rarityForId(id) === rarity) candidates.push(id);
  }
  if (!candidates.length) throw new HttpsError("internal", "No creatures are available for this rarity.");
  return candidates[randomInt(candidates.length)];
}

exports.hatchStarterEgg = onCall({ region: "us-central1", enforceAppCheck: false }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in before hatching your egg.");
  const uid = request.auth.uid;
  const nickname = String(request.data?.nickname || "").trim().slice(0, 40);
  const userRef = db.collection("users").doc(uid);
  const petRef = userRef.collection("pets").doc("starter_pet");
  const profileRef = db.collection("academy_profiles").doc(uid);

  // The secure random roll is performed on the server, never accepted from the client.
  const rarity = chooseRarity();
  const creatureId = chooseSpecies(rarity);

  try {
    const pet = await db.runTransaction(async (tx) => {
      const [userSnap, petSnap, profileSnap, godMarker] = await Promise.all([
        tx.get(userRef), tx.get(petRef), tx.get(profileRef),
        tx.get(db.collection("god_accounts").doc(uid))
      ]);
      if (!userSnap.exists) throw new HttpsError("not-found", "Your scholar account could not be found.");
      const role = String(userSnap.get("role") || "").toUpperCase();
      const isGod = role === "GOD" && godMarker.exists;
      if (role !== "STUDENT" && !isGod) throw new HttpsError("permission-denied", "Only Students and verified God can hatch pets.");
      if (userSnap.get("eggHatched") === true || petSnap.exists) {
        throw new HttpsError("already-exists", "Your starter egg has already been hatched.");
      }
      const taps = Number(userSnap.get("eggTapCount") || 0);
      if (!isGod && taps < 140) throw new HttpsError("failed-precondition", "Your egg needs 140 taps before it can hatch.");
      const speciesName = String(request.data?.speciesName || "").trim().slice(0, 40);
      const safeNickname = nickname || speciesName || "New Companion";
      const petData = {
        userId: uid,
        creatureId,
        speciesName: speciesName || `Companion #${creatureId}`,
        nickname: safeNickname,
        category: String(request.data?.category || "HYBRID"),
        rarity,
        stage: "BABY",
        stars: 1,
        hp: 100,
        energy: 100,
        power: 18,
        defence: 14,
        xp: 0,
        activeCompanion: true,
        giftOrigin: "",
        namingAllowed: true,
        abilityName: "Friendship Spark",
        lastHpCalcAt: FieldValue.serverTimestamp(),
        createdAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp()
      };
      tx.create(petRef, petData);
      tx.update(userRef, { eggHatched: true, updatedAt: FieldValue.serverTimestamp() });
      const profileData = {
        activePetName: safeNickname,
        activeCreatureId: creatureId,
        activePetStage: "BABY",
        activePetStars: 1,
        activePetPower: petData.power,
        activePetDefence: petData.defence,
        updatedAt: FieldValue.serverTimestamp()
      };
      if (profileSnap.exists) tx.update(profileRef, profileData);
      else tx.set(profileRef, { ...profileData, authUid: uid, role, approvalStatus: userSnap.get("approvalStatus") || "APPROVED" });
      return { id: "starter_pet", ...petData };
    });
    return { pet };
  } catch (error) {
    if (error instanceof HttpsError) throw error;
    console.error("hatchStarterEgg failed", error);
    throw new HttpsError("internal", "The egg could not be hatched. Your progress has been preserved.");
  }
});
