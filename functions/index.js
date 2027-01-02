const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { randomInt } = require("node:crypto");

initializeApp();
const db = getFirestore("ai-studio-android-biblioti-2446c06b-95e3-41c1-9831-5ba091a4a271");
const TOTAL_SPECIES = 1050;
const PREFIXES = ["Lumi","Vel","Astra","Bram","Cinder","Dew","Elv","Fae","Glim","Haze","Iris","Jasp","Kestrel","Lark","Moss","Nyx","Opal","Petal","Quill","Rune","Sable","Thorn","Umbra","Vesper","Wisp","Zephyr","Aether","Beryl","Clover","Dusk","Echo","Fern","Garnet","Hollow","Ivory","Juniper","Koi","Lichen","Mirth","Nectar","Onyx","Plume","Quartz","Ripple","Sol","Tinsel","Ursa","Verdant","Willow","Zinnia"];
const ROOTS = ["puff","whisk","drake","finch","kit","sprout","fin","glint","wisp","marrow","spark","claw","wing","tail","bloom","shell","moth","hound","lynx","newt","owl","hare","stag","sprite","shade","ember","frost","crest","orb","wyrm"];
const CATEGORIES = ["MYTHICAL","DRAGONS","CATS_DOGS","BIRDS","FOXES_RABBITS","FOREST","AQUATIC","FAIRIES","GHOSTS","FRIENDLY_UNDEAD","ELEMENTAL","HYBRID"];
const SIGNATURE_NAMES = {
  1031:"Puffalo",1032:"Emberkit",1033:"Bloopfin",1034:"Mossmunk",1035:"Starwhisk",
  1036:"Shellby",1037:"Twizzle",1038:"Cinnabun",1039:"Prismole",1040:"Petalyn",
  1041:"Noodlebug",1042:"Pebblit",1043:"Frostmew",1044:"Drizzlewing",1045:"Duskpaws",
  1046:"Bramblepup",1047:"Lullabell",1048:"Coraloo",1049:"Mallowisp",1050:"Tumblet"
};
function speciesMetadata(id) {
  if (SIGNATURE_NAMES[id]) return { name: SIGNATURE_NAMES[id], category: ({
    1031:"FOREST",1032:"CATS_DOGS",1033:"AQUATIC",1034:"FOREST",1035:"FAIRIES",
    1036:"AQUATIC",1037:"BIRDS",1038:"FOXES_RABBITS",1039:"ELEMENTAL",1040:"FAIRIES",
    1041:"HYBRID",1042:"ELEMENTAL",1043:"CATS_DOGS",1044:"BIRDS",1045:"GHOSTS",
    1046:"FOREST",1047:"FAIRIES",1048:"AQUATIC",1049:"GHOSTS",1050:"DRAGONS"
  })[id] };
  const idx = id - 1;
  const prefix = PREFIXES[(idx + Math.floor(idx / 50) * 7) % PREFIXES.length];
  const root = ROOTS[(Math.floor(idx / PREFIXES.length) + idx * 3) % ROOTS.length];
  const category = CATEGORIES[(idx * 5 + Math.floor(idx / 12)) % CATEGORIES.length];
  return { name: `${prefix}${root} ${String(id).padStart(4, "0")}`, category };
}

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
  const petsQuery = userRef.collection("pets");
  const profileRef = db.collection("academy_profiles").doc(uid);

  // The secure random roll is performed on the server, never accepted from the client.
  const rarity = chooseRarity();
  const creatureId = chooseSpecies(rarity);

  try {
    const pet = await db.runTransaction(async (tx) => {
      const [userSnap, petSnap, petsSnap, profileSnap, godMarker] = await Promise.all([
        tx.get(userRef), tx.get(petRef), tx.get(petsQuery), tx.get(profileRef),
        tx.get(db.collection("god_accounts").doc(uid))
      ]);
      if (!userSnap.exists) throw new HttpsError("not-found", "Your scholar account could not be found.");
      const role = String(userSnap.get("role") || "").toUpperCase();
      const isGod = role === "GOD" && godMarker.exists;
      if (role !== "STUDENT" && !isGod) throw new HttpsError("permission-denied", "Only Students and verified God can hatch pets.");
      if (userSnap.get("eggHatched") === true || petSnap.exists) {
        throw new HttpsError("already-exists", "Your starter egg has already been hatched.");
      }
      if (!isGod && petsSnap.size >= 1) {
        throw new HttpsError("failed-precondition", "Students can keep one companion. Additional companions must be gifted by God.");
      }
      const taps = Number(userSnap.get("eggTapCount") || 0);
      if (!isGod && taps < 140) throw new HttpsError("failed-precondition", "Your egg needs 140 taps before it can hatch.");
      const species = speciesMetadata(creatureId);
      const safeNickname = nickname || species.name;
      const petData = {
        userId: uid,
        creatureId,
        speciesName: species.name,
        nickname: safeNickname,
        category: species.category,
        rarity,
        stage: "BABY",
        stars: 1,
        hp: 100,
        energy: 100,
        power: creatureId >= 1031 ? 42 + (creatureId % 9) : 12 + ((creatureId - 1) % 9) + (["COMMON","UNCOMMON","RARE","EPIC","LEGENDARY"].indexOf(rarity) * 8),
        defence: creatureId >= 1031 ? 38 + (creatureId % 7) : 10 + (((creatureId - 1) * 2) % 8) + (["COMMON","UNCOMMON","RARE","EPIC","LEGENDARY"].indexOf(rarity) * 6),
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
      return { id: "starter_pet", creatureId, speciesName: species.name, nickname: safeNickname, category: species.category, rarity, stage: "BABY", stars: 1, hp: 100, energy: 100, power: petData.power, defence: petData.defence, xp: 0, activeCompanion: true };
    });
    return { pet };
  } catch (error) {
    if (error instanceof HttpsError) throw error;
    console.error("hatchStarterEgg failed", error);
    throw new HttpsError("internal", "The egg could not be hatched. Your progress has been preserved.");
  }
});

function rarityTier(rarity) {
  return ["COMMON","UNCOMMON","RARE","EPIC","LEGENDARY"].indexOf(rarity);
}

function rollEggOutcome(eggRarity, pityCount) {
  const tier = Math.max(0, rarityTier(eggRarity));
  if (tier >= 4) return "LEGENDARY";
  if (pityCount >= 9) return ["UNCOMMON","RARE","EPIC","LEGENDARY"][tier];
  const roll = randomInt(100);
  if (tier === 0) return roll < 80 ? "COMMON" : roll < 96 ? "UNCOMMON" : "RARE";
  if (tier === 1) return roll < 80 ? "UNCOMMON" : roll < 97 ? "RARE" : "EPIC";
  if (tier === 2) return roll < 80 ? "RARE" : roll < 98 ? "EPIC" : "LEGENDARY";
  return roll < 85 ? "EPIC" : "LEGENDARY";
}

exports.hatchPurchasedEgg = onCall({ region: "us-central1", enforceAppCheck: false }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in before opening an egg.");
  const uid = request.auth.uid;
  const itemId = String(request.data?.itemId || "");
  if (!/^egg_(common|uncommon|rare|epic|legendary)$/.test(itemId)) {
    throw new HttpsError("invalid-argument", "Only rarity-based eggs can be hatched.");
  }
  const userRef = db.collection("users").doc(uid);
  const productRef = db.collection("store_items").doc(itemId);
  const petsQuery = userRef.collection("pets");
  const newPetRef = petsQuery.doc();
  const profileRef = db.collection("academy_profiles").doc(uid);
  try {
    const pet = await db.runTransaction(async (tx) => {
      const [userSnap, productSnap, petsSnap, profileSnap, godMarker] = await Promise.all([
        tx.get(userRef), tx.get(productRef), tx.get(petsQuery), tx.get(profileRef),
        tx.get(db.collection("god_accounts").doc(uid))
      ]);
      if (!userSnap.exists) throw new HttpsError("not-found", "Your scholar account could not be found.");
      const role = String(userSnap.get("role") || "").toUpperCase();
      const isGod = role === "GOD" && godMarker.exists;
      if (role !== "STUDENT" && !isGod) throw new HttpsError("permission-denied", "Only Students and verified God can hatch eggs.");
      if (!productSnap.exists || productSnap.get("effectType") !== itemId.toUpperCase()) {
        throw new HttpsError("failed-precondition", "This egg is not a valid market product.");
      }
      const inventory = userSnap.get("inventory") || {};
      const ownedCount = Number(inventory[itemId] || 0);
      if (!isGod && ownedCount < 1) throw new HttpsError("failed-precondition", "You do not have this egg in your vault.");
      if (petsSnap.size >= 500) throw new HttpsError("resource-exhausted", "Your creature collection has reached its 500 companion limit.");
      if (!isGod && petsSnap.size >= 1) {
        throw new HttpsError("failed-precondition", "Students can keep one companion. Additional companions must be gifted by God.");
      }
      const ownedIds = new Set(petsSnap.docs.map((doc) => Number(doc.get("creatureId"))));
      const eggRarity = itemId.slice(4).toUpperCase();
      const pity = userSnap.get("eggPity") || {};
      const pityCount = Number(pity[eggRarity] || 0);
      const resultRarity = rollEggOutcome(eggRarity, pityCount);
      const candidates = [];
      for (let id = 1; id <= TOTAL_SPECIES; id++) {
        if (rarityForId(id) === resultRarity && !ownedIds.has(id)) candidates.push(id);
      }
      if (!candidates.length) throw new HttpsError("failed-precondition", "You already own every available creature in this hatch tier. Try another egg tier.");
      const creatureId = candidates[randomInt(candidates.length)];
      const species = speciesMetadata(creatureId);
      const rarityOrdinal = rarityTier(resultRarity);
      const petData = {
        userId: uid, creatureId, speciesName: species.name,
        nickname: species.name, category: species.category, rarity: resultRarity,
        stage: "BABY", stars: 1, hp: 100, energy: 100,
        power: creatureId >= 1031 ? 42 + (creatureId % 9) : 12 + ((creatureId - 1) % 9) + rarityOrdinal * 8,
        defence: creatureId >= 1031 ? 38 + (creatureId % 7) : 10 + (((creatureId - 1) * 2) % 8) + rarityOrdinal * 6,
        xp: 0, activeCompanion: petsSnap.empty, giftOrigin: "", namingAllowed: true,
        abilityName: "Friendship Spark", lastHpCalcAt: FieldValue.serverTimestamp(),
        createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp()
      };
      const nextInventory = { ...inventory };
      if (!isGod) {
        if (ownedCount === 1) delete nextInventory[itemId];
        else nextInventory[itemId] = ownedCount - 1;
      }
      const nextPity = { ...pity, [eggRarity]: resultRarity === "LEGENDARY" ? 0 : pityCount + 1 };
      tx.create(newPetRef, petData);
      tx.update(userRef, { inventory: nextInventory, eggPity: nextPity, updatedAt: FieldValue.serverTimestamp() });
      if (petsSnap.empty) {
        const profileData = {
          activePetName: species.name, activeCreatureId: creatureId, activePetStage: "BABY",
          activePetStars: 1, activePetPower: petData.power, activePetDefence: petData.defence,
          updatedAt: FieldValue.serverTimestamp()
        };
        if (profileSnap.exists) tx.update(profileRef, profileData);
      }
      return { id: newPetRef.id, creatureId, speciesName: species.name, nickname: petData.nickname, category: species.category, rarity: resultRarity, stage: "BABY", stars: 1, hp: 100, energy: 100, power: petData.power, defence: petData.defence, xp: 0, activeCompanion: petData.activeCompanion, pityTriggered: pityCount >= 9 };
    });
    return { pet };
  } catch (error) {
    if (error instanceof HttpsError) throw error;
    console.error("hatchPurchasedEgg failed", error);
    throw new HttpsError("internal", "The egg could not be opened. Your egg and collection were preserved.");
  }
});


// --- RARITY CHESTS AND TAP-TO-HATCH PURCHASED EGGS ---
exports.recordEggTap = onCall({ region: "us-central1", enforceAppCheck: false }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in before warming your egg.");
  const uid = request.auth.uid;
  const userRef = db.collection("users").doc(uid);
  // Bibliotica's academy is operated on India Standard Time (UTC+05:30).
  const today = new Date(Date.now() + 330 * 60 * 1000).toISOString().slice(0, 10);
  try {
    return await db.runTransaction(async (tx) => {
      const [userSnap, godMarker] = await Promise.all([
        tx.get(userRef),
        tx.get(db.collection("god_accounts").doc(uid))
      ]);
      if (!userSnap.exists) throw new HttpsError("not-found", "Your academy account could not be found.");
      const role = String(userSnap.get("role") || "").toUpperCase();
      const isGod = role === "GOD" && godMarker.exists;
      if (role !== "STUDENT" && !isGod) {
        throw new HttpsError("permission-denied", "Only Students and verified God can warm a companion egg.");
      }

      const activeEggId = String(userSnap.get("activeHatchEggId") || "");
      if (activeEggId) {
        if (!/^egg_(common|uncommon|rare|epic|legendary)$/.test(activeEggId)) {
          throw new HttpsError("failed-precondition", "The egg in your nest is not valid. Re-open it from your Vault.");
        }
        const total = Math.max(0, Number(userSnap.get("activeHatchTapCount") || 0));
        const previousDay = String(userSnap.get("activeHatchTapDay") || "");
        const previousDaily = Math.max(0, Number(userSnap.get("activeHatchDailyTapCount") || 0));
        const boosters = Math.min(4, Math.max(0, Number(userSnap.get("activeHatchBoosters") || 0)));
        const required = Math.max(60, 140 - boosters * 20);
        if (total >= required) throw new HttpsError("failed-precondition", "Your egg is ready to hatch!");
        const todayCount = previousDay === today ? previousDaily : 0;
        if (todayCount >= 20 && !isGod) {
          throw new HttpsError("resource-exhausted", "Daily tap limit reached (20 / 20 today). Come back tomorrow!");
        }
        const newTotal = total + 1;
        const newDaily = todayCount + 1;
        tx.update(userRef, {
          activeHatchTapCount: newTotal,
          activeHatchDailyTapCount: newDaily,
          activeHatchTapDay: today,
          updatedAt: FieldValue.serverTimestamp()
        });
        return {
          message: `Nest tap ${newTotal} / ${required} recorded! (${newDaily} / 20 today)`,
          tapCount: newTotal,
          dailyTapCount: newDaily,
          requiredTaps: required
        };
      }

      const eggHatched = userSnap.get("eggHatched") === true;
      const total = Math.max(0, Number(userSnap.get("eggTapCount") || 0));
      const previousDay = String(userSnap.get("lastEggTapDay") || "");
      const previousDaily = Math.max(0, Number(userSnap.get("dailyEggTapCount") || 0));
      const days = Math.max(0, Number(userSnap.get("eggTapDays") || 0));
      if (eggHatched) {
        throw new HttpsError("failed-precondition", "Place a purchased egg in the nest from your Vault before tapping.");
      }
      if (total >= 140 && !isGod) {
        throw new HttpsError("failed-precondition", "Your initial egg is ready to hatch!");
      }
      const todayCount = previousDay === today ? previousDaily : 0;
      if (todayCount >= 20 && !isGod) {
        throw new HttpsError("resource-exhausted", "Daily tap limit reached (20 / 20 today). Come back tomorrow!");
      }
      const newTotal = total + 1;
      const newDaily = todayCount + 1;
      const newDays = previousDay === today ? days : days + 1;
      tx.update(userRef, {
        eggTapCount: newTotal,
        dailyEggTapCount: newDaily,
        eggTapDays: newDays,
        lastEggTapDay: today,
        updatedAt: FieldValue.serverTimestamp()
      });
      return {
        message: `Tap ${newTotal} / 140 recorded! (${newDaily} / 20 today)`,
        tapCount: newTotal,
        dailyTapCount: newDaily,
        requiredTaps: 140
      };
    });
  } catch (error) {
    if (error instanceof HttpsError) throw error;
    console.error("recordEggTap failed", error);
    throw new HttpsError("internal", "The egg could not be warmed. Your hatch progress has been preserved.");
  }
});

exports.openRarityChest = onCall({ region: "us-central1", enforceAppCheck: false }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in before opening a creature chest.");
  const uid = request.auth.uid;
  const chestId = String(request.data?.chestId || "");
  if (!/^chest_(common|uncommon|rare|epic|legendary)$/.test(chestId)) {
    throw new HttpsError("invalid-argument", "Choose a valid rarity chest.");
  }
  const tier = chestId.slice("chest_".length).toUpperCase();
  const eggId = `egg_${tier.toLowerCase()}`;
  const userRef = db.collection("users").doc(uid);
  const chestRef = db.collection("store_items").doc(chestId);
  try {
    const result = await db.runTransaction(async (tx) => {
      const [userSnap, chestSnap, godMarker] = await Promise.all([
        tx.get(userRef), tx.get(chestRef), tx.get(db.collection("god_accounts").doc(uid))
      ]);
      if (!userSnap.exists) throw new HttpsError("not-found", "Your academy account could not be found.");
      const role = String(userSnap.get("role") || "").toUpperCase();
      const isGod = role === "GOD" && godMarker.exists;
      if (role !== "STUDENT" && !isGod) throw new HttpsError("permission-denied", "Only Students and verified God can open creature chests.");
      if (!chestSnap.exists || chestSnap.get("effectType") !== `CHEST_${tier}`) {
        throw new HttpsError("failed-precondition", "This chest is not available in the creature market.");
      }
      const inventory = { ...(userSnap.get("inventory") || {}) };
      const owned = Number(inventory[chestId] || 0);
      if (!isGod && owned < 1) throw new HttpsError("failed-precondition", "You do not have this chest in your vault.");
      if (!isGod) {
        if (owned === 1) delete inventory[chestId];
        else inventory[chestId] = owned - 1;
      }
      if (isGod) {
        // God already has an inexhaustible egg supply. Do not coerce Long.MAX_VALUE
        // through JavaScript Number arithmetic, which can lose integer precision.
        if (!inventory[eggId]) inventory[eggId] = Number.MAX_SAFE_INTEGER;
      } else {
        inventory[eggId] = Number(inventory[eggId] || 0) + 1;
      }
      if (!isGod) tx.update(userRef, { inventory, updatedAt: FieldValue.serverTimestamp() });
      return { eggId, rarity: tier, name: chestSnap.get("name") || "Creature Chest" };
    });
    return result;
  } catch (error) {
    if (error instanceof HttpsError) throw error;
    console.error("openRarityChest failed", error);
    throw new HttpsError("internal", "The chest could not be opened. Your vault has been preserved.");
  }
});

exports.beginPurchasedEggHatch = onCall({ region: "us-central1", enforceAppCheck: false }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in before placing an egg in the nest.");
  const uid = request.auth.uid;
  const eggId = String(request.data?.eggId || "");
  if (!/^egg_(common|uncommon|rare|epic|legendary)$/.test(eggId)) {
    throw new HttpsError("invalid-argument", "Only rarity eggs can be incubated.");
  }
  const userRef = db.collection("users").doc(uid);
  const petsQuery = userRef.collection("pets");
  const profileRef = db.collection("academy_profiles").doc(uid);
  try {
    const result = await db.runTransaction(async (tx) => {
      const [userSnap, petsSnap, profileSnap, godMarker] = await Promise.all([
        tx.get(userRef), tx.get(petsQuery), tx.get(profileRef), tx.get(db.collection("god_accounts").doc(uid))
      ]);
      if (!userSnap.exists) throw new HttpsError("not-found", "Your academy account could not be found.");
      const role = String(userSnap.get("role") || "").toUpperCase();
      const isGod = role === "GOD" && godMarker.exists;
      if (role !== "STUDENT" && !isGod) throw new HttpsError("permission-denied", "Only Students and verified God can incubate eggs.");
      if (String(userSnap.get("activeHatchEggId") || "").length > 0) {
        throw new HttpsError("failed-precondition", "Finish the egg already in your nest before starting another.");
      }
      if (!isGod && petsSnap.size >= 1) {
        throw new HttpsError("failed-precondition", "Students may keep one companion. Additional companions must be gifted by God.");
      }
      if (isGod && petsSnap.size >= 500) throw new HttpsError("resource-exhausted", "The God collection has reached its safety limit.");
      const inventory = { ...(userSnap.get("inventory") || {}) };
      const owned = Number(inventory[eggId] || 0);
      if (!isGod && owned < 1) throw new HttpsError("failed-precondition", "This egg is not in your vault.");
      const pity = userSnap.get("eggPity") || {};
      const chestTier = eggId.slice(4).toUpperCase();
      const pityCount = Number(pity[chestTier] || 0);
      const resultRarity = rollEggOutcome(chestTier, pityCount);
      const ownedIds = new Set(petsSnap.docs.map((doc) => Number(doc.get("creatureId"))));
      const available = [];
      for (let id = 1; id <= TOTAL_SPECIES; id++) {
        if (rarityForId(id) === resultRarity && !ownedIds.has(id)) available.push(id);
      }
      if (!available.length) throw new HttpsError("failed-precondition", "No undiscovered creature is available in this hatch tier.");
      const creatureId = available[randomInt(available.length)];
      if (!isGod) {
        if (owned === 1) delete inventory[eggId];
        else inventory[eggId] = owned - 1;
      }
      const hatchUpdate = {
        activeHatchEggId: eggId,
        activeHatchRarity: resultRarity,
        activeHatchCreatureId: creatureId,
        activeHatchTapCount: 0,
        activeHatchDailyTapCount: 0,
        activeHatchTapDay: "",
        activeHatchBoosters: 0,
        updatedAt: FieldValue.serverTimestamp()
      };
      // Do not round-trip God Long.MAX_VALUE inventory through JavaScript Number.
      if (!isGod) hatchUpdate.inventory = inventory;
      tx.update(userRef, hatchUpdate);
      const species = speciesMetadata(creatureId);
      return {
        eggId, rarity: resultRarity, creatureId, speciesHint: species.category,
        targetTaps: 140, dailyTapLimit: 20
      };
    });
    return result;
  } catch (error) {
    if (error instanceof HttpsError) throw error;
    console.error("beginPurchasedEggHatch failed", error);
    throw new HttpsError("internal", "The egg could not be placed in the nest. Your vault has been preserved.");
  }
});

exports.useHatchingBooster = onCall({ region: "us-central1", enforceAppCheck: false }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in before using a hatching booster.");
  const uid = request.auth.uid;
  const userRef = db.collection("users").doc(uid);
  try {
    return await db.runTransaction(async (tx) => {
      const [userSnap, godMarker] = await Promise.all([
        tx.get(userRef), tx.get(db.collection("god_accounts").doc(uid))
      ]);
      if (!userSnap.exists) throw new HttpsError("not-found", "Your academy account could not be found.");
      const role = String(userSnap.get("role") || "").toUpperCase();
      const isGod = role === "GOD" && godMarker.exists;
      if (role !== "STUDENT" && !isGod) throw new HttpsError("permission-denied", "Only Students and verified God can use hatching boosters.");
      if (!String(userSnap.get("activeHatchEggId") || "")) {
        throw new HttpsError("failed-precondition", "Place an egg in the nest before using a booster.");
      }
      const boosts = Number(userSnap.get("activeHatchBoosters") || 0);
      if (boosts >= 4) throw new HttpsError("failed-precondition", "This egg already has the maximum four hatching boosters.");
      const inventory = { ...(userSnap.get("inventory") || {}) };
      const owned = Number(inventory.hatching_booster || 0);
      if (!isGod && owned < 1) throw new HttpsError("failed-precondition", "You do not have a hatching booster in your vault.");
      if (!isGod) {
        if (owned === 1) delete inventory.hatching_booster;
        else inventory.hatching_booster = owned - 1;
      }
      const next = boosts + 1;
      const boosterUpdate = {
        activeHatchBoosters: next,
        updatedAt: FieldValue.serverTimestamp()
      };
      // God keeps every booster forever; do not rewrite its saturated inventory map.
      if (!isGod) boosterUpdate.inventory = inventory;
      tx.update(userRef, boosterUpdate);
      return { boosters: next, requiredTaps: Math.max(60, 140 - next * 20) };
    });
  } catch (error) {
    if (error instanceof HttpsError) throw error;
    console.error("useHatchingBooster failed", error);
    throw new HttpsError("internal", "The booster could not be applied. Your inventory has been preserved.");
  }
});

exports.completePurchasedEggHatch = onCall({ region: "us-central1", enforceAppCheck: false }, async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in before hatching your companion.");
  const uid = request.auth.uid;
  const nickname = String(request.data?.nickname || "").trim().slice(0, 40);
  const userRef = db.collection("users").doc(uid);
  const petsQuery = userRef.collection("pets");
  const petRef = petsQuery.doc();
  const profileRef = db.collection("academy_profiles").doc(uid);
  try {
    const pet = await db.runTransaction(async (tx) => {
      const [userSnap, petsSnap, profileSnap, godMarker] = await Promise.all([
        tx.get(userRef), tx.get(petsQuery), tx.get(profileRef), tx.get(db.collection("god_accounts").doc(uid))
      ]);
      if (!userSnap.exists) throw new HttpsError("not-found", "Your academy account could not be found.");
      const role = String(userSnap.get("role") || "").toUpperCase();
      const isGod = role === "GOD" && godMarker.exists;
      if (role !== "STUDENT" && !isGod) throw new HttpsError("permission-denied", "Only Students and verified God can hatch companions.");
      const eggId = String(userSnap.get("activeHatchEggId") || "");
      const resultRarity = String(userSnap.get("activeHatchRarity") || "");
      const creatureId = Number(userSnap.get("activeHatchCreatureId") || 0);
      const taps = Number(userSnap.get("activeHatchTapCount") || 0);
      const boosters = Number(userSnap.get("activeHatchBoosters") || 0);
      const requiredTaps = Math.max(60, 140 - boosters * 20);
      if (!/^egg_(common|uncommon|rare|epic|legendary)$/.test(eggId) ||
          !["COMMON","UNCOMMON","RARE","EPIC","LEGENDARY"].includes(resultRarity) ||
          creatureId < 1 || creatureId > TOTAL_SPECIES) {
        throw new HttpsError("failed-precondition", "No valid egg is incubating in your nest.");
      }
      if (taps < requiredTaps) {
        throw new HttpsError("failed-precondition", `Your egg needs ${requiredTaps - taps} more taps before it can hatch.`);
      }
      if (!isGod && petsSnap.size >= 1) {
        throw new HttpsError("failed-precondition", "Students may keep one companion. Additional companions must be gifted by God.");
      }
      if (isGod && petsSnap.size >= 500) throw new HttpsError("resource-exhausted", "The God collection has reached its safety limit.");
      const species = speciesMetadata(creatureId);
      const safeNickname = nickname || species.name;
      const rarityOrdinal = rarityTier(resultRarity);
      const petData = {
        userId: uid, creatureId, speciesName: species.name, nickname: safeNickname,
        category: species.category, rarity: resultRarity, stage: "BABY", stars: 1,
        hp: 100, energy: 100,
        power: creatureId >= 1031 ? 42 + (creatureId % 9) : 12 + ((creatureId - 1) % 9) + rarityOrdinal * 8,
        defence: creatureId >= 1031 ? 38 + (creatureId % 7) : 10 + (((creatureId - 1) * 2) % 8) + rarityOrdinal * 6,
        xp: 0, activeCompanion: petsSnap.empty, giftOrigin: "", namingAllowed: true,
        abilityName: "Friendship Spark", lastHpCalcAt: FieldValue.serverTimestamp(),
        createdAt: FieldValue.serverTimestamp(), updatedAt: FieldValue.serverTimestamp()
      };
      const pity = { ...(userSnap.get("eggPity") || {}) };
      const pityTier = eggId.slice(4).toUpperCase();
      const oldPity = Number(pity[pityTier] || 0);
      pity[pityTier] = resultRarity === "LEGENDARY" ? 0 : oldPity + 1;
      tx.create(petRef, petData);
      tx.update(userRef, {
        eggHatched: true,
        eggPity: pity,
        activeHatchEggId: "",
        activeHatchRarity: "",
        activeHatchCreatureId: 0,
        activeHatchTapCount: 0,
        activeHatchDailyTapCount: 0,
        activeHatchTapDay: "",
        activeHatchBoosters: 0,
        updatedAt: FieldValue.serverTimestamp()
      });
      if (petsSnap.empty) {
        const profileData = {
          activePetName: safeNickname, activeCreatureId: creatureId, activePetStage: "BABY",
          activePetStars: 1, activePetPower: petData.power, activePetDefence: petData.defence,
          updatedAt: FieldValue.serverTimestamp()
        };
        if (profileSnap.exists) tx.update(profileRef, profileData);
      }
      return {
        id: petRef.id, creatureId, speciesName: species.name, nickname: safeNickname,
        category: species.category, rarity: resultRarity, stage: "BABY", stars: 1,
        hp: 100, energy: 100, power: petData.power, defence: petData.defence,
        xp: 0, activeCompanion: petData.activeCompanion
      };
    });
    return { pet };
  } catch (error) {
    if (error instanceof HttpsError) throw error;
    console.error("completePurchasedEggHatch failed", error);
    throw new HttpsError("internal", "The egg could not hatch. Your progress has been preserved.");
  }
});
