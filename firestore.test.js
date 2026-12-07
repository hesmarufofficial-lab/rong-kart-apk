const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_EMAIL = "hesmarufofficial@gmail.com";
const OWNER_UID = "owner_admin_1";
const SUB_ADMIN_UID = "sub_admin_2";
const ALICE_UID = "alice_customer_1";
const BOB_UID = "bob_customer_2";
const DRIVER_UID = "driver_staff_1";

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

function validOrderPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    orderNumber: "RK-100245",
    status: "PENDING",
    paymentMethod: "COD",
    orderChannel: "IN_APP",
    subtotal: 149.99,
    deliveryFee: 0.0,
    discount: 15.0,
    totalAmount: 134.99,
    itemCount: 1,
    items: [
      {
        productId: "prod_headphones",
        title: "Aura Wireless Studio Headphones",
        imageUrl: "https://example.com/headphones.jpg",
        variant: "Royal Blue",
        unitPrice: 149.99,
        quantity: 1,
      },
    ],
    shippingName: "Alice Rahman",
    shippingPhone: "+15551234567",
    shippingAddress: "42 Market Street, Apt 8B",
    shippingCity: "San Francisco",
    trackingCode: "RKT-998811",
    estimatedDeliveryText: "Arriving in 2 business days",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("admins").doc(OWNER_UID).get());
  await assertFails(unauthDb.collection("supportTickets").get());
});

test("Email spoofing test: unverified owner email cannot act as admin", async () => {
  const spoofedDb = testEnv.authenticatedContext("spoof_1", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    spoofedDb.collection("products").doc("prod_1").set({
      title: "Spoofed Item",
      brand: "Fake",
      category: "electronics",
      description: "Test",
      price: 10.0,
      stockCount: 5,
      imageUrl: "https://example.com/p.jpg",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Customers cannot self-escalate, can manage addresses/recentlyViewed/stockAlerts/tickets", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Customer profile must have role CUSTOMER
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Customer",
      email: "alice@example.com",
      role: "CUSTOMER",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Multi-address book CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("addresses").doc("addr_home").set({
      userId: ALICE_UID,
      label: "Home",
      recipientName: "Alice Customer",
      phone: "+15551234567",
      streetAddress: "42 Market St, Apt 8B",
      city: "San Francisco",
      postalCode: "94105",
      isDefault: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("addresses").doc("addr_home").get()
  );

  // Recently viewed & stock alerts
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recentlyViewed").doc("prod_headphones").set({
      userId: ALICE_UID,
      productId: "prod_headphones",
      title: "Aura Headphones",
      price: 149.99,
      imageUrl: "https://example.com/h.jpg",
      category: "electronics",
      viewedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("stockAlerts").doc("alert_1").set({
      userId: ALICE_UID,
      productId: "prod_headphones",
      productTitle: "Aura Headphones",
      email: "alice@example.com",
      notified: false,
      createdAt: now,
    })
  );

  // Support ticket creation & admin response
  await assertSucceeds(
    aliceDb.collection("supportTickets").doc("tkt_1").set({
      userId: ALICE_UID,
      customerName: "Alice Customer",
      customerEmail: "alice@example.com",
      category: "ORDER_HELP",
      subject: "Delivery timing question",
      message: "Can courier call me 10 minutes before arrival?",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("supportTickets").doc("tkt_1").get());
  await assertSucceeds(
    ownerDb.collection("supportTickets").doc("tkt_1").update({
      status: "RESOLVED",
      adminResponse: "Added delivery call note for your courier.",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Customer cannot grant admin access or create brands/products
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "ADMIN",
      active: true,
      grantedByUid: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("brands").doc("brand_x").set({
      slug: "brand_x",
      name: "Brand X",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner Admin can authorize sub-admin, manage brands/products, and revoke sessions", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const subAdminDb = testEnv.authenticatedContext(SUB_ADMIN_UID, {
    email: "subadmin@rongkart.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    ownerDb.collection("admins").doc(SUB_ADMIN_UID).set({
      userId: SUB_ADMIN_UID,
      email: "subadmin@rongkart.com",
      displayName: "Operations Manager",
      role: "ADMIN",
      active: true,
      grantedByUid: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    subAdminDb.collection("brands").doc("aura_sound").set({
      slug: "aura_sound",
      name: "Aura Sound",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    subAdminDb.collection("products").doc("prod_headset").set({
      sku: "RK-HEADSET-01",
      title: "Rong Studio Headset",
      brand: "Aura Sound",
      category: "electronics",
      subcategory: "Audio",
      description: "Premium sound",
      price: 129.0,
      stockCount: 20,
      available: true,
      imageUrl: "https://example.com/h.jpg",
      isBestSeller: true,
      isFlashSale: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Sub-admin CANNOT authorize another admin (Owner Admin exclusive!)
  await assertFails(
    subAdminDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      role: "ADMIN",
      active: true,
      grantedByUid: SUB_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner Admin can create & revoke device sessions
  await assertSucceeds(
    ownerDb.collection("adminSessions").doc("sess_1").set({
      userId: OWNER_UID,
      email: OWNER_EMAIL,
      deviceName: "Pixel 9 Pro",
      platform: "Android",
      revoked: false,
      createdAt: now,
      lastActiveAt: now,
    })
  );
  await assertSucceeds(
    ownerDb.collection("adminSessions").doc("sess_1").update({
      revoked: true,
      lastActiveAt: new Date(Date.now() - 500),
    })
  );
});

test("WhatsApp orders require pending confirmation, returns/refunds flow, and delivery earnings/problem rules", async () => {
  const now = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("deliveryStaff").doc(DRIVER_UID).set({
      userId: DRIVER_UID,
      email: "driver@rongkart.com",
      displayName: "Rohan Das",
      phone: "+15557778888",
      vehicleType: "Scooter",
      active: true,
      available: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();

  // Customer cannot create a pre-confirmed WhatsApp order (must be PENDING_WHATSAPP_CONFIRMATION)
  await assertFails(
    aliceDb.collection("orders").doc("ord_wa_bad").set(
      validOrderPayload(ALICE_UID, {
        status: "ACCEPTED",
        orderChannel: "WHATSAPP",
      })
    )
  );

  // Customer creates valid WhatsApp order in PENDING_WHATSAPP_CONFIRMATION
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_wa_1").set(
      validOrderPayload(ALICE_UID, {
        status: "PENDING_WHATSAPP_CONFIRMATION",
        orderChannel: "WHATSAPP",
        whatsappMessage: "Hello RONG KART, I want to order 1x Aura Headphones...",
      })
    )
  );

  // Owner Admin confirms WhatsApp order -> ACCEPTED -> PACKED -> assigns courier
  await assertSucceeds(
    ownerDb.collection("orders").doc("ord_wa_1").update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 600),
    })
  );
  await assertSucceeds(
    ownerDb.collection("orders").doc("ord_wa_1").update({
      status: "SHIPPED",
      deliveryStaffId: DRIVER_UID,
      deliveryStaffName: "Rohan Das",
      staffAssignmentStatus: "ASSIGNED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delivery staff CANNOT access admin collections
  await assertFails(driverDb.collection("admins").doc(OWNER_UID).get());

  // Delivery staff accepts, updates GPS, logs problem note & delivery earnings, marks DELIVERED
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_wa_1").update({
      status: "OUT_FOR_DELIVERY",
      staffAssignmentStatus: "ACCEPTED",
      deliveryLat: 37.7749,
      deliveryLng: -122.4194,
      locationSharingEnabled: true,
      deliveryProblemNote: "Gate intercom busy, called customer.",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_wa_1").update({
      status: "DELIVERED",
      locationSharingEnabled: false,
      deliveryEarnings: 4.5,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Customer requests return on delivered order; Admin approves refund
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_wa_1").update({
      status: "RETURN_REQUESTED",
      returnRequested: true,
      returnReason: "Size exchange requested",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    ownerDb.collection("orders").doc("ord_wa_1").update({
      status: "REFUNDED",
      refundAmount: 134.99,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Reviews and notifications enforce ownership and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("reviews").doc("rev_1").set({
      productId: "prod_headphones",
      userId: ALICE_UID,
      authorName: "Alice",
      rating: 5,
      comment: "Crisp audio and very comfortable!",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    bobDb.collection("reviews").doc("rev_1").update({
      comment: "Tampered",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("notifications").doc("notif_1").set({
      recipientUid: ALICE_UID,
      title: "Order Placed",
      message: "Your COD order is pending confirmation.",
      category: "ORDER",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("notifications").doc("notif_1").get());
});
