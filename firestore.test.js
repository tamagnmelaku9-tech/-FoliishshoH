const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "driver_alice_001";
const BOB_UID = "driver_bob_002";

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

function buildDriverProfile(uid, ts) {
  return {
    userId: uid,
    fullName: "Abebe Kebede",
    phoneNumber: "+251911223344",
    plateNumber: "ET-3-B45120",
    vehicleType: "SEDAN",
    dailyQuotaDateEat: "2026-12-07",
    dailyRefillUsed: false,
    coordinatorOverrideActive: false,
    onboardingCompleted: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildStation(uid, ts) {
  return {
    userId: uid,
    name: "TotalEnergies Awassa Menaheria Akabai Service Station",
    brand: "TOTAL_ENERGIES",
    area: "Menaheria",
    landmark: "Near A8 Road / Bus Terminal",
    latitude: 7.0562,
    longitude: 38.4815,
    fuelStatus: "AVAILABLE",
    stationStatus: "OPEN",
    carsInQueue: 12,
    estimatedWaitMinutes: 22,
    currentServingNumber: 30,
    nextTicketNumber: 42,
    twentyFourHours: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildTicket(uid, stationId, ts) {
  return {
    userId: uid,
    stationId,
    stationName: "TotalEnergies Awassa Menaheria Akabai Service Station",
    stationArea: "Menaheria",
    ticketCode: "#Q-042",
    queueNumber: 42,
    currentServingNumber: 30,
    arrivalWindow: "11:20 - 11:35 EAT",
    fuelType: "BENZINE",
    estimatedWaitMinutes: 22,
    status: "WAITING",
    quotaDateEat: "2026-12-07",
    plateNumber: "ET-3-B45120",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated driver cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(buildDriverProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("stations").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("queue_tickets").get());
});

test("Driver profile: valid create, profile update, quota update, and shadow-field denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildDriverProfile(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plateNumber: "ET-3-A99881",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyRefillUsed: true,
      lastRefillStationName: "OLA Energy Awassa Tikurwuha",
      lastRefillReceiptCode: "FSH-2026-042",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read or mutate Alice's profile, stations, or tickets", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(buildDriverProfile(ALICE_UID, created));
    await db.collection("users").doc(ALICE_UID).collection("stations").doc("total_menaheria")
      .set(buildStation(ALICE_UID, created));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stations").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("stations").doc("total_menaheria").update({
      stationStatus: "CLOSED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Queue ticket lifecycle: valid create, status advance, terminal lock, and missing station rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Creating a ticket without existing station must fail (Global Consistency Invariant)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("queue_tickets").doc("t1")
      .set(buildTicket(ALICE_UID, "missing_station", created))
  );

  // Seed station first
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stations").doc("total_menaheria")
      .set(buildStation(ALICE_UID, created))
  );

  // Create ticket in WAITING status
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("queue_tickets").doc("t1")
      .set(buildTicket(ALICE_UID, "total_menaheria", created))
  );

  // Advance to CHECKED_IN -> COMPLETED
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("queue_tickets").doc("t1").update({
      status: "CHECKED_IN",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("queue_tickets").doc("t1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal State Lock: cannot modify COMPLETED ticket
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("queue_tickets").doc("t1").update({
      status: "WAITING",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("queue_tickets").doc("t2")
      .set(buildTicket(ALICE_UID, "total_menaheria", new Date(Date.now() + 60000)))
  );
});

test("Refill logs and issue reports enforce immutability and valid schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stations").doc("ola_tikurwuha")
      .set(buildStation(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("refill_logs").doc("log_1").set({
      userId: ALICE_UID,
      stationId: "ola_tikurwuha",
      stationName: "OLA Energy Awassa Tikurwuha",
      fuelType: "BENZINE",
      ticketCode: "#Q-042",
      receiptCode: "FSH-2026-042",
      plateNumber: "ET-3-B45120",
      refillDateEat: "2026-12-07",
      litersEstimate: 35,
      createdAt: created,
    })
  );

  // Refill logs are immutable (update must fail)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("refill_logs").doc("log_1").update({
      litersEstimate: 50,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("issue_reports").doc("rep_1").set({
      userId: ALICE_UID,
      stationId: "ola_tikurwuha",
      stationName: "OLA Energy Awassa Tikurwuha",
      category: "ROAD_BLOCKED",
      notes: "Outer lane has spilled into Main Road; queue pause recommended.",
      status: "SUBMITTED",
      createdAt: created,
    })
  );
});
