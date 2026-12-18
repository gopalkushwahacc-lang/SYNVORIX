const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated user: denied across all SYNVORIX collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("agents").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("streams").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("logs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("vaultKeys").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("payouts").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("logs").doc("log_1").set({
      userId: ALICE_UID,
      agentName: "ManagerAI",
      actionTitle: "Unauthorized",
      detail: "Blocked",
      category: "EXECUTION",
      status: "COMPLETED",
      earnedDeltaInr: 0,
      apiCostInr: 0,
      activeTheme: "JARVIS",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("EmpireProfile: owner create/update succeeds; cross-user & ghost keys fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Commander Alice",
      activeTheme: "JARVIS",
      autoHourlyTheme: true,
      language: "HINGLISH",
      companionMode: "FRIENDLY",
      masterAutomationActive: true,
      engineVersion: "v3.0",
      totalEarningsInr: 12500.5,
      totalApiCostInr: 42.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update of theme & engineVersion
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeTheme: "HACKER",
      engineVersion: "v3.1",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject invalid theme enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeTheme: "UNKNOWN_THEME",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      activeTheme: "LOVE",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Agents & AI-Factory: owner create/update/list succeeds; extra id field & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("agents").doc("agent_video").set({
      userId: ALICE_UID,
      name: "VideoAI",
      emoji: "🎬",
      role: "YouTube videos, edit, upload, SEO",
      category: "Content",
      enabled: true,
      status: "ACTIVE",
      performanceScore: 96,
      tasksCompleted: 14,
      earningsInr: 4800,
      customFactory: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("agents").doc("agent_video").update({
      enabled: false,
      status: "STANDBY",
      tasksCompleted: 15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("agents").get()
  );

  // Reject @DocumentId 'id' inside write payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("agents").doc("agent_bad").set({
      id: "agent_bad",
      userId: ALICE_UID,
      name: "BadAI",
      emoji: "🤖",
      role: "Test",
      category: "Custom",
      enabled: true,
      status: "ACTIVE",
      performanceScore: 80,
      tasksCompleted: 0,
      earningsInr: 0,
      customFactory: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("agents").get());
});

test("EarnStreams, Logs, VaultKeys, Payouts: owner lifecycle & terminal payout lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Stream
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("streams").doc("stream_1").set({
      userId: ALICE_UID,
      streamNumber: 1,
      title: "YouTube Auto-Upload + SEO",
      category: "A: Content & Affiliate",
      platform: "YouTube",
      assignedAgent: "VideoAI",
      enabled: true,
      profitScore: 9,
      timeScore: 7,
      automationScore: 9,
      scopeScore: 10,
      earnedInr: 2500,
      discoveredByAi: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("logs").doc("log_1").set({
      userId: ALICE_UID,
      agentName: "ResearchAI",
      actionTitle: "Discovered Whop Digital Templates",
      detail: "Score 35/40 across Profit, Time, Automation, Scope",
      category: "RESEARCH",
      status: "COMPLETED",
      earnedDeltaInr: 0,
      apiCostInr: 1.2,
      activeTheme: "JARVIS",
      createdAt: created,
      updatedAt: created,
    })
  );

  // VaultKey
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vaultKeys").doc("key_1").set({
      userId: ALICE_UID,
      providerName: "Razorpay",
      keyAlias: "rzp_live_main",
      maskedPreview: "rzp_••••9A2F",
      encryptedCiphertext: "AESGCM_BASE64_CIPHERTEXT",
      ivBase64: "RANDOM_12B_IV",
      rotationVersion: 1,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Payout: pending -> settled succeeds, then settled -> pending fails (terminal state lock)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payouts").doc("pay_1").set({
      userId: ALICE_UID,
      platform: "YouTube AdSense",
      method: "UPI",
      amountInr: 5000,
      taxReserveInr: 500,
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payouts").doc("pay_1").update({
      status: "SETTLED",
      referenceNote: "UTR123456",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payouts").doc("pay_1").update({
      status: "PENDING",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob denied on Alice's vault
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vaultKeys").get());
});
