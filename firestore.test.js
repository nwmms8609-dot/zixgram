const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_UID = "admin_uid_99";
const ADMIN_EMAIL = "nlwy03421@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserCreatePayload(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    uid,
    telegramUserId: 123456789,
    displayName: "Alice Zix",
    username: "alicezix",
    appVersion: "1.1.0",
    versionCode: 2,
    pushToken: "fcm_token_sample_123",
    emailForUpdates: "alice@example.com",
    lastSeen: now,
    createdAt: now,
    updatedAt: now,
  };
}

function validAnnouncementPayload(isCreate = true) {
  const now = new Date(Date.now() - 2000);
  const base = {
    title: "עדכון חשוב",
    text: "ברוכים הבאים לגרסה החדשה של Zixgram",
    imageUrl: "https://example.com/banner.png",
    link: "https://t.me/zixgram",
    buttonLabel: "לערוץ",
    buttonLink: "https://t.me/zixgram",
    enabled: true,
    showChatBanner: true,
    showStartupPopup: false,
    showFirstLaunchIntro: false,
    showInAbout: true,
    startAtMs: 0,
    endAtMs: 0,
    targetAll: true,
    targetUserIds: [],
    updatedAt: now,
  };
  if (isCreate) {
    base.createdAt = now;
  }
  return base;
}

function validUpdatePayload() {
  const now = new Date(Date.now() - 2000);
  return {
    versionCode: 3,
    versionName: "1.2.0",
    releaseNotes: "שיפורי ביצועים ותרגום מהיר",
    apkUrl: "https://example.com/zixgram-1.2.0.apk",
    storagePath: "updates/zixgram-1.2.0.apk",
    fileSizeBytes: 52428800,
    mandatory: false,
    createdAt: now,
    updatedAt: now,
  };
}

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

test("Public collections: everyone can read announcements, app_config, updates, but unauthenticated writes fail", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("announcements").doc("ann_1").set(validAnnouncementPayload(true));
    await db.collection("app_config").doc("contact_links").set({
      links: [{ id: "tg", label: "Telegram", url: "https://t.me/zix", enabled: true }],
      updatedAt: new Date(Date.now() - 2000),
    });
    await db.collection("updates").doc("v_3").set(validUpdatePayload());
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("announcements").get());
  await assertSucceeds(unauthDb.collection("app_config").doc("contact_links").get());
  await assertSucceeds(unauthDb.collection("updates").get());

  await assertFails(unauthDb.collection("announcements").doc("ann_x").set(validAnnouncementPayload(true)));
  await assertFails(unauthDb.collection("app_config").doc("contact_links").set({ links: [], updatedAt: new Date() }));
  await assertFails(unauthDb.collection("updates").doc("v_99").set(validUpdatePayload()));
  await assertFails(unauthDb.collection("users").get());
});

test("User reporting: owner can create, update lastSeen, read own doc, and delete own doc; cannot list all users or touch others", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Owner create (mirrors reportUserOnline first write)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserCreatePayload(ALICE_UID))
  );

  // Owner partial update (mirrors reportUserOnline periodic lastSeen write)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastSeen: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
      emailForUpdates: "alice.new@example.com",
    })
  );

  // Immutable createdAt cannot be modified
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Shadow field or uid mismatch fails
  await assertFails(
    aliceDb.collection("users").doc("another_doc").set(validUserCreatePayload(ALICE_UID))
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({ isAdmin: true })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastSeen: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write & full list read fail for non-admin
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
  await assertFails(aliceDb.collection("users").get());

  // Owner can delete own report
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Non-admin cannot write announcements, app_config, updates, alerts, or escalate /admins", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: ADMIN_EMAIL,
    email_verified: false, // unverified spoofed email must be rejected
  }).firestore();

  await assertFails(aliceDb.collection("announcements").doc("a1").set(validAnnouncementPayload(true)));
  await assertFails(
    aliceDb.collection("app_config").doc("contact_links").set({
      links: [],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("updates").doc("v_2").set(validUpdatePayload()));
  await assertFails(
    aliceDb.collection("alerts").doc("al_1").set({
      title: "Fake",
      body: "Fake",
      targetAll: true,
      targetUids: [],
      sendEmail: false,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ role: "admin" }));
});

test("Verified admin (by /admins/{uid} or verified admin email) can write content, upload update docs, and list all users", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(ADMIN_UID).set({ role: "owner" });
    await db.collection("users").doc(ALICE_UID).set(validUserCreatePayload(ALICE_UID));
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();

  // Admin reads users list
  await assertSucceeds(adminDb.collection("users").get());

  // Admin creates and toggles announcement
  await assertSucceeds(
    adminDb.collection("announcements").doc("ann_1").set(validAnnouncementPayload(true))
  );
  await assertSucceeds(
    adminDb.collection("announcements").doc("ann_1").update({
      enabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin updates contact links config
  await assertSucceeds(
    adminDb.collection("app_config").doc("contact_links").set({
      links: [{ id: "1", label: "Zix Support", url: "https://t.me/zixsupport", enabled: true }],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin publishes update
  await assertSucceeds(
    adminDb.collection("updates").doc("v_3").set(validUpdatePayload())
  );

  // Email-verified admin account works as well
  const emailAdminDb = testEnv.authenticatedContext("admin_email_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(emailAdminDb.collection("users").get());
  await assertSucceeds(
    emailAdminDb.collection("alerts").doc("al_1").set({
      title: "התראה",
      body: "שלום למשתמשים",
      targetAll: false,
      targetUids: [ALICE_UID],
      sendEmail: false,
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Alerts: Kotlin queries (targetAll == true and array-contains targetUids) succeed for targeted users and reject unfiltered reads", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("alerts").doc("all_1").set({
      title: "לכולם",
      body: "עדכון זמין",
      targetAll: true,
      targetUids: [],
      sendEmail: false,
      createdAt: new Date(Date.now() - 2000),
    });
    await db.collection("alerts").doc("alice_only").set({
      title: "לאליס",
      body: "הודעה אישית",
      targetAll: false,
      targetUids: [ALICE_UID],
      sendEmail: false,
      createdAt: new Date(Date.now() - 2000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Matches ZixFirebaseRepository.observeAlertsForUser(uid)
  await assertSucceeds(aliceDb.collection("alerts").where("targetAll", "==", true).get());
  await assertSucceeds(
    aliceDb.collection("alerts").where("targetUids", "array-contains", ALICE_UID).get()
  );

  // Bob cannot query Alice's targeted alert or list all alerts
  await assertFails(bobDb.collection("alerts").doc("alice_only").get());
  await assertFails(bobDb.collection("alerts").get());
});
