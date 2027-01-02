const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_UID = "student_alice";
const OTHER_UID = "student_bob";
const LIBRARIAN_UID = "librarian_1";
const ADMIN_UID = "admin_1";
const GOD_UID = "god_secret_1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

async function seedRoles() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("librarians").doc(LIBRARIAN_UID).set({ active: true });
    await db.collection("admins").doc(ADMIN_UID).set({ active: true });
    await db.collection("god_accounts").doc(GOD_UID).set({ active: true });
    await db.collection("users").doc(STUDENT_UID).set({ role: "STUDENT" });
    await db.collection("users").doc(OTHER_UID).set({ role: "STUDENT" });
    await db.collection("users").doc(LIBRARIAN_UID).set({ role: "LIBRARIAN" });
    await db.collection("users").doc(ADMIN_UID).set({ role: "ADMIN" });
    await db.collection("users").doc(GOD_UID).set({ role: "GOD" });
  });
}

test("Store access is Student/God only and store catalogue management is God-only", async () => {
  await seedRoles();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: "alice@college.edu", email_verified: true }).firestore();
  const librarianDb = testEnv.authenticatedContext(LIBRARIAN_UID, { email: "lib@college.edu", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "admin@college.edu", email_verified: true }).firestore();
  const godDb = testEnv.authenticatedContext(GOD_UID, { email: "hariprasath0615@gmail.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("store_items").doc("egg_common").set({
      name: "Meadow Egg", effectType: "EGG_COMMON", stock: 10, enabled: true
    });
    await ctx.firestore().collection("store_items").doc("food_normal").set({
      name: "Starberry Biscuits", effectType: "FOOD", stock: 10, enabled: true
    });
  });

  await assertSucceeds(studentDb.collection("store_items").get());
  await assertSucceeds(studentDb.collection("store_items").doc("egg_common").update({
    stock: 9, updatedAt: new Date(Date.now() - 500)
  }));
  await assertFails(studentDb.collection("store_items").doc("egg_common").update({ name: "Student Edited" }));
  await assertFails(studentDb.collection("store_items").doc("food_normal").update({
    stock: 9, updatedAt: new Date(Date.now() - 500)
  }));
  await assertFails(studentDb.collection("store_items").doc("student_created").set({ name: "No" }));
  await assertFails(studentDb.collection("store_items").doc("food_normal").delete());

  await assertFails(librarianDb.collection("store_items").get());
  await assertFails(adminDb.collection("store_items").get());
  await assertFails(librarianDb.collection("store_items").doc("egg_common").update({ stock: 8 }));
  await assertFails(adminDb.collection("store_items").doc("egg_common").delete());

  await assertSucceeds(godDb.collection("store_items").doc("egg_common").update({ name: "God Edited" }));
  await assertSucceeds(godDb.collection("store_items").doc("god_created").set({ name: "God Item" }));
  await assertSucceeds(godDb.collection("store_items").doc("god_created").delete());
});

test("Only Students and God can read or create pets", async () => {
  await seedRoles();
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: "alice@college.edu", email_verified: true }).firestore();
  const librarianDb = testEnv.authenticatedContext(LIBRARIAN_UID, { email: "lib@college.edu", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "admin@college.edu", email_verified: true }).firestore();
  const godDb = testEnv.authenticatedContext(GOD_UID, { email: "hariprasath0615@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);
  const starterPet = {
    userId: STUDENT_UID, creatureId: 1, speciesName: "Lumipuff", nickname: "Pip",
    rarity: "COMMON", stage: "BABY", stars: 1, hp: 100, power: 12, defence: 10,
    xp: 0, activeCompanion: true, createdAt: now, updatedAt: now
  };
  // Starter pets are created only by the trusted hatch callable (Admin SDK bypasses client rules).
  await assertFails(studentDb.collection("users").doc(STUDENT_UID).collection("pets").doc("starter_pet").set(starterPet));
  await assertFails(librarianDb.collection("users").doc(LIBRARIAN_UID).collection("pets").get());
  await assertFails(adminDb.collection("users").doc(ADMIN_UID).collection("pets").get());
  await assertFails(librarianDb.collection("users").doc(LIBRARIAN_UID).collection("pets").doc("starter_pet").set({
    ...starterPet, userId: LIBRARIAN_UID
  }));
  await assertFails(adminDb.collection("users").doc(ADMIN_UID).collection("pets").doc("starter_pet").set({
    ...starterPet, userId: ADMIN_UID
  }));
  await assertSucceeds(godDb.collection("users").doc(GOD_UID).collection("pets").doc("god_pet").set({
    ...starterPet, userId: GOD_UID
  }));
});

test("Unauthenticated users are denied across collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(STUDENT_UID).get());
  await assertFails(db.collection("books").get());
  await assertFails(db.collection("god_gifts").get());
  await assertFails(db.collection("god_audit_logs").get());
});

test("Student registration enforces PENDING status, zero starting coins, and blocks role self-assignment", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID, { email: "alice@college.edu", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_UID).set({
      authUid: STUDENT_UID,
      appUid: "BIB-100201",
      email: "alice@college.edu",
      displayName: "Alice Starling",
      department: "Arcane Literature",
      collegeId: "COL-2026-01",
      role: "STUDENT",
      approvalStatus: "PENDING",
      houseId: "",
      goldCoins: 0,
      silverCoins: 0,
      eggHatched: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot self-assign ADMIN or GOD or APPROVED
  await assertFails(
    aliceDb.collection("users").doc(OTHER_UID).set({
      authUid: OTHER_UID,
      appUid: "BIB-999999",
      email: "hacker@college.edu",
      displayName: "Hacker",
      role: "GOD",
      approvalStatus: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot self-approve or change houseId or appUid
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_UID).update({
      appUid: "BIB-000001",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Admin cannot view God audit logs, assign God role, or create God gifts", async () => {
  await seedRoles();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "admin@college.edu", email_verified: true }).firestore();
  const godDb = testEnv.authenticatedContext(GOD_UID, { email: "hariprasath0615@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    godDb.collection("god_audit_logs").doc("glog_1").set({
      action: "GIFT_PET",
      targetUid: "BIB-100201",
      createdAt: now,
    })
  );

  // Admin blocked from god_audit_logs and god_accounts
  await assertFails(adminDb.collection("god_audit_logs").get());
  await assertFails(adminDb.collection("god_accounts").doc(GOD_UID).get());

  // Admin blocked from creating god_gifts
  await assertFails(
    adminDb.collection("god_gifts").doc("gift_admin_attempt").set({
      recipientUserId: STUDENT_UID,
      recipientAppUid: "BIB-100201",
      giftType: "PET",
      itemName: "Solaris Wyrm",
      rarity: "LEGENDARY",
      quantity: 1,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Normal users can create only starter_pet and cannot forge extra pets without a valid God gift", async () => {
  await seedRoles();
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID, { email: "alice@college.edu", email_verified: true }).firestore();
  const godDb = testEnv.authenticatedContext(GOD_UID, { email: "hariprasath0615@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Create starter_pet once
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_UID).collection("pets").doc("starter_pet").set({
      userId: STUDENT_UID,
      creatureId: 1,
      speciesName: "Lumipuff",
      nickname: "Pip",
      rarity: "COMMON",
      stage: "BABY",
      stars: 1,
      hp: 100,
      power: 12,
      defence: 10,
      xp: 0,
      activeCompanion: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot create a second pet directly
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_UID).collection("pets").doc("second_pet").set({
      userId: STUDENT_UID,
      creatureId: 999,
      speciesName: "Astral Dragon",
      nickname: "Forged",
      rarity: "LEGENDARY",
      stage: "ADULT",
      stars: 5,
      hp: 100,
      power: 500,
      defence: 400,
      xp: 9999,
      activeCompanion: false,
      giftOrigin: "GOD",
      giftId: "fake_gift",
      createdAt: now,
      updatedAt: now,
    })
  );

  // God sends real gift, then Alice can claim it once
  await assertSucceeds(
    godDb.collection("god_gifts").doc("gift_real_1").set({
      recipientUserId: STUDENT_UID,
      recipientAppUid: "BIB-100201",
      giftType: "PET",
      itemName: "Astral Dragon",
      rarity: "LEGENDARY",
      quantity: 1,
      petCreatureId: 999,
      petStage: "ADULT",
      petStars: 5,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_UID).collection("pets").doc("gift_real_1").set({
      userId: STUDENT_UID,
      creatureId: 999,
      speciesName: "Astral Dragon",
      nickname: "Astral Dragon",
      rarity: "LEGENDARY",
      stage: "ADULT",
      stars: 5,
      hp: 100,
      power: 240,
      defence: 190,
      xp: 5000,
      activeCompanion: false,
      giftOrigin: "GOD",
      giftId: "gift_real_1",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Borrow records isolate student queries and prevent unfiltered scraping", async () => {
  await seedRoles();
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("borrow_records").doc("br_1").set({
      userId: STUDENT_UID,
      bookId: "book_1",
      bookTitle: "Grimoire of Stars",
      status: "REQUESTED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Scoped query succeeds
  await assertSucceeds(
    aliceDb.collection("borrow_records").where("userId", "==", STUDENT_UID).get()
  );

  // Unfiltered list or cross-user query fails
  await assertFails(aliceDb.collection("borrow_records").get());
  await assertFails(bobDb.collection("borrow_records").doc("br_1").get());
});

test("Batched God gift claim, sparring match, and dungeon room enforce ownership & constraints", async () => {
  await seedRoles();
  const aliceDb = testEnv.authenticatedContext(STUDENT_UID, { email: "alice@college.edu", email_verified: true }).firestore();
  const godDb = testEnv.authenticatedContext(GOD_UID, { email: "hariprasath0615@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    godDb.collection("god_gifts").doc("gift_batch_1").set({
      recipientUserId: STUDENT_UID,
      recipientAppUid: "BIB-100201",
      giftType: "PET",
      itemName: "Celestial Phoenix",
      rarity: "LEGENDARY",
      quantity: 1,
      petCreatureId: 1040,
      petStage: "ADULT",
      petStars: 5,
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("users").doc(STUDENT_UID).collection("pets").doc("gift_gift_batch_1"), {
    userId: STUDENT_UID,
    creatureId: 1040,
    speciesName: "Celestial Phoenix",
    nickname: "Celestial Phoenix",
    rarity: "LEGENDARY",
    stage: "ADULT",
    stars: 5,
    hp: 100,
    power: 220,
    defence: 180,
    xp: 400,
    activeCompanion: false,
    giftOrigin: "GOD",
    giftId: "gift_batch_1",
    createdAt: now,
    updatedAt: now,
  });
  batch.update(aliceDb.collection("god_gifts").doc("gift_batch_1"), {
    status: "CLAIMED",
    claimedAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Sparring & Dungeon room creation
  await assertSucceeds(
    aliceDb.collection("sparring_matches").doc("spar_1").set({
      challengerUid: STUDENT_UID,
      opponentUid: OTHER_UID,
      memberUids: [STUDENT_UID, OTHER_UID],
      status: "INVITED",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("dungeon_rooms").doc("dng_1").set({
      hostUid: STUDENT_UID,
      dungeonId: "ENCHANTED_FOREST",
      dungeonName: "Enchanted Forest",
      difficulty: "Normal",
      monsterName: "Shadow Goblin",
      monsterHp: 120,
      monsterMaxHp: 120,
      memberUids: [STUDENT_UID],
      status: "WAITING",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("All non-God users register as PENDING STUDENT; Librarians verify and assign houses, Admins manage basic roles, and God manages privileged roles", async () => {
  await seedRoles();
  const now = new Date(Date.now() - 2000);
  const godDb = testEnv.authenticatedContext(GOD_UID, { email: "hariprasath0615@gmail.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "admin@college.edu", email_verified: true }).firestore();
  const libDb = testEnv.authenticatedContext(LIBRARIAN_UID, { email: "lib@college.edu", email_verified: true }).firestore();

  // Seed God user document
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(GOD_UID).set({
      authUid: GOD_UID,
      appUid: "BIB-000001",
      email: "hariprasath0615@gmail.com",
      displayName: "Academy Guardian",
      role: "ADMIN",
      approvalStatus: "APPROVED",
      houseId: "embercrest",
      createdAt: now,
      updatedAt: now,
    });
  });

  // 1. New non-God users register strictly as PENDING STUDENT
  const studentUid = "test_student_crazycrack";
  const studentDb = testEnv.authenticatedContext(studentUid, { email: "crazycrack0615@gmail.com", email_verified: true }).firestore();
  await assertSucceeds(
    studentDb.collection("users").doc(studentUid).set({
      authUid: studentUid,
      appUid: "BIB-061501",
      email: "crazycrack0615@gmail.com",
      displayName: "Crazycrack Scholar",
      role: "STUDENT",
      approvalStatus: "PENDING",
      houseId: "",
      goldCoins: 0,
      silverCoins: 0,
      hasInitialEgg: false,
      eggHatched: false,
      eggTapCount: 0,
      dailyEggTapCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student can tap up to 20 times/day, blocked at 21
  await assertSucceeds(
    studentDb.collection("users").doc(studentUid).update({
      eggTapCount: 20,
      dailyEggTapCount: 20,
      lastEggTapDay: "2026-12-16",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    studentDb.collection("users").doc(studentUid).update({
      eggTapCount: 21,
      dailyEggTapCount: 21,
      lastEggTapDay: "2026-12-16",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-God cannot register as STAFF, LIBRARIAN, or ADMIN
  for (const [uid, email, role] of [
    ["test_staff_try", "staff@college.edu", "STAFF"],
    ["test_lib_mhari", "mhariprasath26@rgce.edu.in", "LIBRARIAN"],
    ["test_admin_zebra", "zebraa0627@gmail.com", "ADMIN"],
  ]) {
    const uDb = testEnv.authenticatedContext(uid, { email, email_verified: true }).firestore();
    await assertFails(
      uDb.collection("users").doc(uid).set({
        authUid: uid,
        appUid: "BIB-900001",
        email,
        displayName: "Role Attempt",
        role,
        approvalStatus: "PENDING",
        houseId: "",
        goldCoins: 0,
        silverCoins: 0,
        createdAt: now,
        updatedAt: now,
      })
    );
  }

  // Students cannot self-write /librarians or /admins or change roles
  await assertFails(studentDb.collection("librarians").doc(studentUid).set({ active: true }));
  await assertFails(studentDb.collection("admins").doc(studentUid).set({ active: true }));
  await assertSucceeds(
    studentDb.collection("academy_profiles").doc(studentUid).set({
      authUid: studentUid,
      appUid: "BIB-061501",
      displayName: "Crazycrack Scholar",
      role: "STUDENT",
      approvalStatus: "PENDING",
      updatedAt: now,
    })
  );
  await assertFails(
    studentDb.collection("academy_profiles").doc(studentUid).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Librarian can approve and assign a house to a Student, but cannot change roles.
  await assertSucceeds(
    libDb.collection("users").doc(studentUid).update({
      houseId: "thornvale",
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    libDb.collection("academy_profiles").doc(studentUid).update({
      houseId: "thornvale",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    libDb.collection("users").doc(studentUid).update({
      role: "STAFF",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(libDb.collection("librarians").doc(studentUid).set({ active: true }));
  await assertFails(libDb.collection("admins").doc(studentUid).set({ active: true }));

  // Admin can assign only basic roles; privileged role markers remain God-only.
  await assertSucceeds(
    adminDb.collection("users").doc(studentUid).update({
      role: "STAFF",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(adminDb.collection("admins").doc(studentUid).set({ active: true }));
  await assertFails(adminDb.collection("librarians").doc(studentUid).set({ active: true }));
  await assertFails(
    adminDb.collection("users").doc(studentUid).update({
      role: "LIBRARIAN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Neither Librarian nor Admin can modify the God account or its role marker
  await assertFails(
    adminDb.collection("users").doc(GOD_UID).update({
      role: "STUDENT",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    libDb.collection("users").doc(GOD_UID).update({
      role: "STUDENT",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(adminDb.collection("admins").doc(GOD_UID).set({ active: true }));
  await assertFails(libDb.collection("librarians").doc(GOD_UID).set({ active: true }));

  // God retains full control over all roles and markers
  await assertSucceeds(
    godDb.collection("users").doc(studentUid).update({
      role: "LIBRARIAN",
      houseId: "aetherwing",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(godDb.collection("admins").doc(studentUid).delete());
});
