const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_dario";
const ADMIN_EMAIL = "dario.guerrero@est.iudigital.edu.co";
const CLIENT_UID = "client_ana_01";
const CLIENT_EMAIL = "ana.gomez@example.com";
const DRIVER_UID = "driver_carlos_02";
const DRIVER_EMAIL = "carlos.ruiz@example.com";
const ROGUE_UID = "rogue_user_03";
const ROGUE_EMAIL = "rogue@example.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ctx(uid, email, verified = true) {
  return testEnv.authenticatedContext(uid, { email, email_verified: verified }).firestore();
}

function validCompanyPricing(uid = ADMIN_UID, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    botellonPrice: 6000,
    botellonCost: 4000,
    paca24Price: 6000,
    paca24Cost: 5000,
    bolsa6lPrice: 2000,
    bolsa6lCost: 1700,
    hielo3kgPrice: 5000,
    hielo3kgCost: 4500,
    botellonNuevoRefPrice: 28000,
    botellonNuevoCost: 18000,
    valvulaRefPrice: 15000,
    valvulaCost: 9000,
    baseRefPrice: 25000,
    baseCost: 15000,
    updatedBy: uid,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOrder(overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    customerId: CLIENT_UID,
    customerName: "Ana Gomez",
    deliveryAddress: "Calle 45 # 12-30",
    customerPhone: "3001234567",
    paymentMethod: "CASH",
    status: "PENDING",
    dayKey: "2026-12-24",
    botellonQty: 2,
    paca24Qty: 1,
    bolsa6lQty: 1,
    hielo3kgQty: 1,
    botellonNuevoQty: 0,
    valvulaQty: 0,
    baseQty: 0,
    totalItems: 5,
    totalAmount: 25000,
    estimatedCost: 19200,
    manualOrder: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Only admin can create authorized_drivers and spoofed unverified email fails", async () => {
  const adminDb = ctx(ADMIN_UID, ADMIN_EMAIL, true);
  const spoofAdminDb = ctx("fake_admin", ADMIN_EMAIL, false);
  const rogueDb = ctx(ROGUE_UID, ROGUE_EMAIL, true);
  const ts = new Date(Date.now() - 5000);

  const driverDoc = {
    email: DRIVER_EMAIL,
    displayName: "Carlos Ruiz",
    phone: "3009998877",
    vehicle: "Moto ABC-123",
    active: true,
    createdBy: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  };

  // Unverified spoofed admin & rogue denied
  await assertFails(spoofAdminDb.collection("authorized_drivers").doc(DRIVER_EMAIL).set(driverDoc));
  await assertFails(rogueDb.collection("authorized_drivers").doc(DRIVER_EMAIL).set(driverDoc));

  // Real admin creates authorized driver
  await assertSucceeds(adminDb.collection("authorized_drivers").doc(DRIVER_EMAIL).set(driverDoc));

  // Driver can read own auth doc, cannot list all drivers
  const driverDb = ctx(DRIVER_UID, DRIVER_EMAIL, true);
  await assertSucceeds(driverDb.collection("authorized_drivers").doc(DRIVER_EMAIL).get());
  await assertFails(driverDb.collection("authorized_drivers").get());
  await assertSucceeds(adminDb.collection("authorized_drivers").get());
});

test("Clients cannot self-register or escalate to DRIVER or ADMIN", async () => {
  const ts = new Date(Date.now() - 5000);
  const clientDb = ctx(CLIENT_UID, CLIENT_EMAIL, true);
  const rogueDb = ctx(ROGUE_UID, ROGUE_EMAIL, true);

  // Client can create CLIENT profile
  await assertSucceeds(
    clientDb.collection("users").doc(CLIENT_UID).set({
      userId: CLIENT_UID,
      email: CLIENT_EMAIL,
      displayName: "Ana Gomez",
      role: "CLIENT",
      phone: "3001234567",
      defaultAddress: "Calle 45 # 12-30",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Client CANNOT escalate to DRIVER or ADMIN
  await assertFails(
    clientDb.collection("users").doc(CLIENT_UID).update({ role: "DRIVER", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    clientDb.collection("users").doc(CLIENT_UID).update({ role: "ADMIN", updatedAt: new Date(Date.now() - 1000) })
  );

  // Unauthorized user CANNOT create a DRIVER profile
  await assertFails(
    rogueDb.collection("users").doc(ROGUE_UID).set({
      userId: ROGUE_UID,
      email: ROGUE_EMAIL,
      displayName: "Intruso",
      role: "DRIVER",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Company pricing editable ONLY by admin; readable by signed-in users", async () => {
  const adminDb = ctx(ADMIN_UID, ADMIN_EMAIL, true);
  const clientDb = ctx(CLIENT_UID, CLIENT_EMAIL, true);

  await assertFails(clientDb.collection("config").doc("pricing").set(validCompanyPricing(CLIENT_UID)));
  await assertSucceeds(adminDb.collection("config").doc("pricing").set(validCompanyPricing()));
  await assertSucceeds(clientDb.collection("config").doc("pricing").get());

  await assertFails(
    clientDb.collection("config").doc("pricing").update({
      botellonPrice: 100,
      updatedBy: CLIENT_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Only authorized driver can claim/deliver orders; cash-only enforced", async () => {
  const adminDb = ctx(ADMIN_UID, ADMIN_EMAIL, true);
  const clientDb = ctx(CLIENT_UID, CLIENT_EMAIL, true);
  const driverDb = ctx(DRIVER_UID, DRIVER_EMAIL, true);
  const rogueDb = ctx(ROGUE_UID, ROGUE_EMAIL, true);
  const ts = new Date(Date.now() - 5000);

  await adminDb.collection("authorized_drivers").doc(DRIVER_EMAIL).set({
    email: DRIVER_EMAIL,
    displayName: "Carlos Ruiz",
    active: true,
    createdBy: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });

  // TRANSFER rejected (free-tier anti-fraud cash only)
  await assertFails(clientDb.collection("orders").doc("ord_tr").set(validOrder({ paymentMethod: "TRANSFER" })));

  // Valid client CASH order
  await assertSucceeds(clientDb.collection("orders").doc("ord_1").set(validOrder()));

  // Rogue non-driver CANNOT claim or read pending order
  await assertFails(rogueDb.collection("orders").doc("ord_1").get());
  await assertFails(
    rogueDb.collection("orders").doc("ord_1").update({
      driverId: ROGUE_UID,
      driverName: "Intruso",
      status: "EN_ROUTE",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Authorized driver CAN claim & deliver (updating custom accessory totalAmount/estimatedCost)
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_1").update({
      driverId: DRIVER_UID,
      driverName: "Carlos Ruiz",
      status: "EN_ROUTE",
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_1").update({
      status: "DELIVERED",
      totalAmount: 27000,
      estimatedCost: 19200,
      deliveredAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal lock prevents edits after delivery
  await assertFails(
    driverDb.collection("orders").doc("ord_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authorized driver custom accessory pricing settings work; rogue user blocked", async () => {
  const adminDb = ctx(ADMIN_UID, ADMIN_EMAIL, true);
  const driverDb = ctx(DRIVER_UID, DRIVER_EMAIL, true);
  const rogueDb = ctx(ROGUE_UID, ROGUE_EMAIL, true);
  const ts = new Date(Date.now() - 5000);

  await adminDb.collection("authorized_drivers").doc(DRIVER_EMAIL).set({
    email: DRIVER_EMAIL,
    displayName: "Carlos Ruiz",
    active: true,
    createdBy: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });

  const accPayload = {
    userId: DRIVER_UID,
    botellonNuevoPrice: 30000,
    botellonNuevoCost: 18000,
    valvulaPrice: 16000,
    valvulaCost: 9000,
    basePrice: 28000,
    baseCost: 15000,
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(
    driverDb.collection("users").doc(DRIVER_UID).collection("settings").doc("accessories").set(accPayload)
  );
  await assertFails(
    rogueDb.collection("users").doc(ROGUE_UID).collection("settings").doc("accessories").set({
      ...accPayload,
      userId: ROGUE_UID,
    })
  );
});
