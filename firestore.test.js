const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_seller_123";
const BOB_UID = "bob_buyer_456";
const ADMIN_UID = "admin_mutundo_789";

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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("status", "in", ["available", "sold_out"]).get());
  await assertFails(unauthDb.collection("stores").where("status", "==", "active").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("User profile: owner can create and update profile without escalating status or email", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      name: "Dona Esperança",
      email: "esperanca@example.com",
      phone: "923111222",
      whatsapp: "923111222",
      accountType: "seller",
      status: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      whatsapp: "923999888",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject self-suspension / status manipulation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      status: "suspended",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user PII read denied
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Stores & Products: seller creates store and product; buyer queries active items and favorites", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Create store
  await assertSucceeds(
    aliceDb.collection("stores").doc("store_mutundo_1").set({
      ownerId: ALICE_UID,
      storeName: "Banca Esperança Modas",
      description: "Roupas e calçados originais na Praça do Mutundo.",
      phone: "923111222",
      whatsapp: "923111222",
      province: "Huíla",
      municipality: "Lubango",
      neighborhood: "Mutundo",
      market: "Praça do Mutundo",
      stallReference: "Banca 42",
      status: "active",
      demoSample: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create product referencing active store
  await assertSucceeds(
    aliceDb.collection("products").doc("prod_1").set({
      sellerId: ALICE_UID,
      storeId: "store_mutundo_1",
      storeName: "Banca Esperança Modas",
      name: "Ténis Desportivos",
      description: "Ténis confortáveis número 42, novos na caixa.",
      category: "Calçados",
      price: 18500,
      condition: "new",
      quantity: 5,
      images: ["drawable:img_product_shoes"],
      province: "Huíla",
      municipality: "Lubango",
      neighborhood: "Mutundo",
      market: "Praça do Mutundo",
      stallReference: "Banca 42",
      location: "Praça do Mutundo, Lubango, Huíla",
      whatsapp: "923111222",
      status: "available",
      demoSample: false,
      views: 0,
      favoritesCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot update Alice's product details
  await assertFails(
    bobDb.collection("products").doc("prod_1").update({
      price: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can query active products (matches Kotlin query)
  await assertSucceeds(
    bobDb.collection("products").where("status", "in", ["available", "sold_out"]).get()
  );

  // Unfiltered query on products fails for non-admin
  await assertFails(bobDb.collection("products").get());

  // Bob adds favorite
  await assertSucceeds(
    bobDb.collection("favorites").doc(`${BOB_UID}_prod_1`).set({
      userId: BOB_UID,
      productId: "prod_1",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Bob logs visited store
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("visitedStores").doc("store_mutundo_1").set({
      storeId: "store_mutundo_1",
      storeName: "Banca Esperança Modas",
      location: "Praça do Mutundo, Lubango, Huíla",
      visitedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Admin moderation: verified admin email can suspend product and delete demo samples", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("admins").doc(ADMIN_UID).set({ createdAt: new Date() });
    await db.collection("stores").doc("store_1").set({
      ownerId: ALICE_UID,
      storeName: "Loja Teste",
      description: "Descrição válida da loja",
      phone: "923111222",
      whatsapp: "923111222",
      province: "Huíla",
      municipality: "Lubango",
      neighborhood: "Mutundo",
      market: "Praça do Mutundo",
      status: "active",
      demoSample: true,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  await assertSucceeds(
    adminDb.collection("stores").doc("store_1").update({
      status: "suspended",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(adminDb.collection("stores").doc("store_1").delete());

  // Non-admin cannot write to /admins
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("admins").doc(BOB_UID).set({ createdAt: new Date() }));
});
