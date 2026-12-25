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

  // Authorized driver CAN claim (with driverPhone) & deliver (updating custom accessory totalAmount/estimatedCost)
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_1").update({
      driverId: DRIVER_UID,
      driverName: "Carlos Ruiz",
      driverPhone: "3009998877",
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

test("Driver can update own passwordHash and profile, but cannot alter active/username or other drivers", async () => {
  const adminDb = ctx(ADMIN_UID, ADMIN_EMAIL, true);
  const driverDb = ctx(DRIVER_UID, DRIVER_EMAIL, true);
  const clientDb = ctx(CLIENT_UID, CLIENT_EMAIL, true);
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    adminDb.collection("authorized_drivers").doc(DRIVER_EMAIL).set({
      email: DRIVER_EMAIL,
      displayName: "Carlos",
      username: "carlos.ruta",
      passwordHash: "a".repeat(64),
      passwordSalt: "b".repeat(32),
      mustChangePassword: true,
      profileCompleted: false,
      motoRentalCost: 15000,
      active: true,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin can update motoRentalCost
  await assertSucceeds(
    adminDb.collection("authorized_drivers").doc(DRIVER_EMAIL).update({
      motoRentalCost: 18000,
      updatedAt: new Date(Date.now() - 2500),
    })
  );

  // Driver can update own password hash & mustChangePassword
  await assertSucceeds(
    driverDb.collection("authorized_drivers").doc(DRIVER_EMAIL).update({
      passwordHash: "c".repeat(64),
      passwordSalt: "d".repeat(32),
      mustChangePassword: false,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Driver can complete own displayName, phone & profileCompleted
  await assertSucceeds(
    driverDb.collection("authorized_drivers").doc(DRIVER_EMAIL).update({
      displayName: "Carlos Andrés Ruiz",
      phone: "3005556677",
      profileCompleted: true,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Driver CANNOT change username, active flag, or fixed motoRentalCost
  await assertFails(
    driverDb.collection("authorized_drivers").doc(DRIVER_EMAIL).update({
      username: "admin.fake",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    driverDb.collection("authorized_drivers").doc(DRIVER_EMAIL).update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    driverDb.collection("authorized_drivers").doc(DRIVER_EMAIL).update({
      motoRentalCost: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Client CANNOT create PENDING order with forged driverPhone
  await assertFails(
    clientDb.collection("orders").doc("ord_forged").set(validOrder({ driverPhone: "3001112233" }))
  );

  // Client CANNOT modify driver's authorized_drivers doc
  await assertFails(
    clientDb.collection("authorized_drivers").doc(DRIVER_EMAIL).update({
      phone: "3110000000",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Server verifies client order totalAmount against official config/pricing", async () => {
  const adminDb = ctx(ADMIN_UID, ADMIN_EMAIL, true);
  const clientDb = ctx(CLIENT_UID, CLIENT_EMAIL, true);

  await assertSucceeds(adminDb.collection("config").doc("pricing").set(validCompanyPricing()));

  // Official sum for validOrder(): 2*6000 + 1*6000 + 1*2000 + 1*5000 = 25000
  // Tampered lower price MUST be rejected
  await assertFails(
    clientDb.collection("orders").doc("ord_tampered").set(validOrder({ totalAmount: 1000 }))
  );

  // Exact official total succeeds
  await assertSucceeds(
    clientDb.collection("orders").doc("ord_exact").set(validOrder({ totalAmount: 25000 }))
  );

  // Order with variable accessory must at least cover fixed products subtotal (25000)
  await assertFails(
    clientDb.collection("orders").doc("ord_acc_low").set(
      validOrder({ botellonNuevoQty: 1, totalItems: 6, totalAmount: 10000 })
    )
  );
  await assertSucceeds(
    clientDb.collection("orders").doc("ord_acc_ok").set(
      validOrder({ botellonNuevoQty: 1, totalItems: 6, totalAmount: 53000 })
    )
  );
});

test("Driver can claim pending orders with empty/null driverId or legacy missing accessory qty, and second driver cannot steal", async () => {
  const adminDb = ctx(ADMIN_UID, ADMIN_EMAIL, true);
  const driverDb = ctx(DRIVER_UID, DRIVER_EMAIL, true);
  const driver2Db = ctx("driver_pedro_04", "pedro.gomez@example.com", true);
  const ts = new Date(Date.now() - 5000);

  await adminDb.collection("authorized_drivers").doc(DRIVER_EMAIL).set({
    email: DRIVER_EMAIL,
    displayName: "Carlos Ruiz",
    active: true,
    createdBy: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  await adminDb.collection("authorized_drivers").doc("pedro.gomez@example.com").set({
    email: "pedro.gomez@example.com",
    displayName: "Pedro Gomez",
    active: true,
    createdBy: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });

  // Simulate a legacy/partial order seeded with driverId: "", customerLat: null, missing newer qty fields
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("orders").doc("ord_legacy").set({
      customerId: CLIENT_UID,
      customerName: "Cliente Antiguo",
      driverId: "",
      customerLat: null,
      customerLng: null,
      deliveryAddress: "Carrera 10 # 5-20",
      paymentMethod: "CASH",
      status: "PENDING",
      dayKey: "2026-12-24",
      botellonQty: 2,
      paca24Qty: 0,
      bolsa6lQty: 1,
      hielo3kgQty: 0,
      totalItems: 3,
      totalAmount: 14000,
      manualOrder: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // First authorized driver CAN claim it cleanly
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_legacy").update({
      driverId: DRIVER_UID,
      driverName: "Carlos Ruiz",
      driverPhone: "3009998877",
      status: "EN_ROUTE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Second authorized driver CANNOT steal the already-claimed order
  await assertFails(
    driver2Db.collection("orders").doc("ord_legacy").update({
      driverId: "driver_pedro_04",
      driverName: "Pedro Gomez",
      status: "EN_ROUTE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Boss can view office sales, orders, and drivers, but cannot write office_sales or escalate to ADMIN", async () => {
  const adminDb = ctx(ADMIN_UID, ADMIN_EMAIL, true);
  const bossEmail = "jefe.agua@example.com";
  const bossUid = "boss_jefe_01";
  const bossDb = ctx(bossUid, bossEmail, true);
  const rogueDb = ctx(ROGUE_UID, ROGUE_EMAIL, true);
  const ts = new Date(Date.now() - 5000);

  // Rogue cannot authorize a Boss
  await assertFails(
    rogueDb.collection("authorized_bosses").doc(bossEmail).set({
      email: bossEmail,
      displayName: "Jefe Falso",
      active: true,
      createdBy: ROGUE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin authorizes Boss
  await assertSucceeds(
    adminDb.collection("authorized_bosses").doc(bossEmail).set({
      email: bossEmail,
      displayName: "Jefe General",
      active: true,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin updates config/pricing with office counter prices
  await assertSucceeds(
    adminDb.collection("config").doc("pricing").set(
      validCompanyPricing(ADMIN_UID, {
        officeBotellonPrice: 5000,
        officePaca24Price: 6000,
        officeBolsa6lPrice: 2000,
        officeHielo3kgPrice: 5000,
      })
    )
  );

  // Admin records an office sale
  const officeSale = {
    sellerId: ADMIN_UID,
    sellerName: "Administrador",
    customerName: "Cliente Mostrador",
    dayKey: "2026-12-25",
    botellonQty: 2,
    paca24Qty: 1,
    bolsa6lQty: 1,
    hielo3kgQty: 1,
    botellonNuevoQty: 0,
    valvulaQty: 0,
    baseQty: 0,
    totalItems: 5,
    totalAmount: 23000,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertSucceeds(adminDb.collection("office_sales").doc("sale_1").set(officeSale));

  // Boss can read office_sales, orders, and list authorized_drivers
  await assertSucceeds(bossDb.collection("office_sales").get());
  await assertSucceeds(bossDb.collection("orders").get());
  await assertSucceeds(bossDb.collection("authorized_drivers").get());

  // Boss CANNOT write or delete office_sales
  await assertFails(bossDb.collection("office_sales").doc("sale_2").set({ ...officeSale, sellerId: bossUid }));
  await assertFails(bossDb.collection("office_sales").doc("sale_1").delete());

  // Boss can create BOSS profile, CANNOT escalate to ADMIN
  await assertSucceeds(
    bossDb.collection("users").doc(bossUid).set({
      userId: bossUid,
      email: bossEmail,
      displayName: "Jefe General",
      role: "BOSS",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bossDb.collection("users").doc(bossUid).update({ role: "ADMIN", updatedAt: new Date(Date.now() - 1000) })
  );

  // Rogue CANNOT read office_sales
  await assertFails(rogueDb.collection("office_sales").get());

  // Boss CAN create, update, and delete authorized_drivers
  const bossCreatedDriver = {
    email: "nuevo.dom@example.com",
    displayName: "Luis Domiciliario",
    phone: "3008887766",
    vehicle: "Moto XYZ-789",
    motoRentalCost: 15000,
    active: true,
    createdBy: bossUid,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertSucceeds(bossDb.collection("authorized_drivers").doc("nuevo.dom@example.com").set(bossCreatedDriver));
  await assertSucceeds(
    bossDb.collection("authorized_drivers").doc("nuevo.dom@example.com").update({
      motoRentalCost: 17000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(bossDb.collection("authorized_drivers").doc("nuevo.dom@example.com").delete());

  // Boss CAN create and price contract_companies
  await assertSucceeds(
    bossDb.collection("contract_companies").doc("corp_boss_1").set({
      name: "Colegio Central",
      address: "Calle 8 # 15-20",
      phone: "3002223344",
      deliveryFee: 2500,
      botellonContractPrice: 4800,
      active: true,
      createdBy: bossUid,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bossDb.collection("contract_companies").doc("corp_boss_1").update({
      deliveryFee: 3000,
      botellonContractPrice: 5200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Contract companies readable by drivers; only authorized drivers/admin can log CONTRACT deliveries", async () => {
  const adminDb = ctx(ADMIN_UID, ADMIN_EMAIL, true);
  const driverDb = ctx(DRIVER_UID, DRIVER_EMAIL, true);
  const clientDb = ctx(CLIENT_UID, CLIENT_EMAIL, true);
  const ts = new Date(Date.now() - 5000);

  await adminDb.collection("authorized_drivers").doc(DRIVER_EMAIL).set({
    email: DRIVER_EMAIL,
    displayName: "Carlos Ruiz",
    active: true,
    createdBy: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });

  // Admin creates contract company
  await assertSucceeds(
    adminDb.collection("contract_companies").doc("corp_1").set({
      name: "Hotel Mirador",
      address: "Av. Principal # 10-20",
      phone: "3004445566",
      deliveryFee: 2000,
      botellonContractPrice: 5000,
      active: true,
      createdBy: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Driver can read contract companies, client cannot
  await assertSucceeds(driverDb.collection("contract_companies").get());
  await assertFails(clientDb.collection("contract_companies").get());

  // Client CANNOT create a CONTRACT order
  await assertFails(
    clientDb.collection("orders").doc("ord_cli_contract").set(
      validOrder({
        paymentMethod: "CONTRACT",
        contractCompanyId: "corp_1",
        contractCompanyName: "Hotel Mirador",
        contractDeliveryFee: 2000,
      })
    )
  );

  // Authorized driver CAN create a delivered CONTRACT order (estimatedCost: 0)
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_drv_contract").set({
      customerId: DRIVER_UID,
      customerName: "Hotel Mirador",
      driverId: DRIVER_UID,
      driverName: "Carlos Ruiz",
      deliveryAddress: "Av. Principal # 10-20",
      paymentMethod: "CONTRACT",
      contractCompanyId: "corp_1",
      contractCompanyName: "Hotel Mirador",
      contractDeliveryFee: 2000,
      status: "DELIVERED",
      dayKey: "2026-12-25",
      botellonQty: 3,
      paca24Qty: 0,
      bolsa6lQty: 0,
      hielo3kgQty: 0,
      botellonNuevoQty: 0,
      valvulaQty: 0,
      baseQty: 0,
      totalItems: 3,
      totalAmount: 15000,
      estimatedCost: 0,
      manualOrder: true,
      createdAt: ts,
      updatedAt: ts,
      deliveredAt: ts,
    })
  );
});
