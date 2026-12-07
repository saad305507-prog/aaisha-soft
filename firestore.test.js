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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user cannot read or write any aaisha-soft collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("customers").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("products").doc("p1").set({
      sku: "50064861",
      barcodes: ["50064861", "6221001001"],
      name: "فازلين شفاف اصلي",
      category: "عناية",
      costPrice: 80,
      sellPrice: 100,
      warehouse: "مخزن فرعي المحل",
      quantity: 6,
      minQuantity: 2,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: user profile, product, customer, supplier, finance, sale, backup CRUD & partial update succeed", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aaisha Store",
      email: "alice@example.com",
      seeded: true,
      autoUpload: true,
      autoDownload: false,
      retentionMode: "older_than_days",
      retentionDays: 90,
      retentionKeepLast: 10,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      retentionMode: "keep_last_n",
      retentionKeepLast: 15,
      updatedAt: updated,
    })
  );

  const prodRef = alice.collection("users").doc(ALICE_UID).collection("products").doc("p-1");
  await assertSucceeds(
    prodRef.set({
      sku: "50064861",
      barcodes: ["50064861", "6221001001"],
      name: "فازلين شفاف اصلي",
      category: "عناية",
      costPrice: 80.0,
      sellPrice: 100.0,
      warehouse: "مخزن فرعي المحل",
      quantity: 6.0,
      minQuantity: 2.0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    prodRef.update({
      barcodes: ["50064861", "6221001001", "6221001099"],
      quantity: 4.0,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("products").get()
  );

  const custRef = alice.collection("users").doc(ALICE_UID).collection("customers").doc("c-101");
  await assertSucceeds(
    custRef.set({
      code: "C-101",
      name: "عائشة محمود",
      phone: "01044335944",
      pricingType: "قطاعي",
      openingBalance: 450.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("suppliers").doc("s-10002").set({
      code: "10002",
      name: "محمود بروتين",
      phone: "",
      address: "",
      balance: 0.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("finance_entries").doc("fin-1").set({
      kind: "income",
      title: "سداد عميل - عائشة محمود",
      amount: 150.0,
      partyName: "عائشة محمود",
      notes: "نقدي",
      entryDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("sales").doc("sale-1").set({
      customerName: "نقدي",
      paymentType: "نقدي",
      subtotal: 100.0,
      discount: 0.0,
      total: 100.0,
      itemsSummary: "فازلين شفاف اصلي × 1",
      saleDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("cloud_backups").doc("cld-1").set({
      name: "aaisha_cloud_2026.json",
      accountEmail: "alice@example.com",
      itemCount: 5,
      payloadJson: "{\"app\":\"aaisha-soft\"}",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Rejects cross-user access, shadow fields, @DocumentId leakage, invalid enums, and immutable createdAt tampering", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("products").doc("p-1").set({
      sku: "50064861",
      barcodes: ["50064861", "6221001001"],
      name: "فازلين شفاف اصلي",
      category: "عناية",
      costPrice: 80.0,
      sellPrice: 100.0,
      warehouse: "مخزن فرعي المحل",
      quantity: 6.0,
      minQuantity: 2.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read & write must fail
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("products").doc("p-1").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("products").doc("p-1").update({
      quantity: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // @DocumentId 'id' leakage or ghost field must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("products").doc("p-2").set({
      id: "p-2",
      sku: "12345",
      barcodes: ["12345"],
      name: "صنف",
      category: "عام",
      costPrice: 10,
      sellPrice: 15,
      warehouse: "مخزن رئيسي",
      quantity: 2,
      minQuantity: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid warehouse enum must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("products").doc("p-3").set({
      sku: "12345",
      barcodes: ["12345"],
      name: "صنف",
      category: "عام",
      costPrice: 10,
      sellPrice: 15,
      warehouse: "مخزن وهمي",
      quantity: 2,
      minQuantity: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Oversized barcodes array (>30) must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("products").doc("p-barcodes-limit").set({
      sku: "12345",
      barcodes: Array.from({ length: 31 }, (_, i) => `BC-${i}`),
      name: "صنف",
      category: "عام",
      costPrice: 10,
      sellPrice: 15,
      warehouse: "مخزن رئيسي",
      quantity: 2,
      minQuantity: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid sale paymentType enum must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("sales").doc("sale-bad-pay").set({
      customerName: "نقدي",
      paymentType: "شيك_غير_معتمد",
      subtotal: 50,
      discount: 0,
      total: 50,
      itemsSummary: "صنف × 1",
      saleDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Immutable createdAt overwrite must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("products").doc("p-1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("products").doc("p-4").set({
      sku: "999",
      barcodes: ["999"],
      name: "مستقبل",
      category: "عام",
      costPrice: 10,
      sellPrice: 15,
      warehouse: "مخزن رئيسي",
      quantity: 2,
      minQuantity: 1,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Employees, protected Installment contracts, and Returns enforce ownership and mandatory protection clauses", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Employee create & update (including roleType)
  const empRef = alice.collection("users").doc(ALICE_UID).collection("employees").doc("emp-1");
  await assertSucceeds(
    empRef.set({
      code: "EMP-01",
      name: "أحمد علي محمود",
      jobTitle: "كاشير أول",
      department: "المبيعات",
      roleType: "بائع",
      phone: "01012345678",
      nationalId: "29501011234567",
      baseSalary: 6000.0,
      bonus: 500.0,
      deductions: 0.0,
      hireDate: "2026-01-15",
      attendanceScore: 98,
      performanceRating: 5,
      status: "نشط",
      notes: "التزام ممتاز",
      docIdFrontPath: "employees/emp-1/id_front.jpg",
      docIdBackPath: "employees/emp-1/id_back.jpg",
      docCriminalPath: "employees/emp-1/criminal.jpg",
      docBirthPath: "",
      docEducationPath: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    empRef.update({
      bonus: 800.0,
      roleType: "موظف",
      updatedAt: updated,
    })
  );
  await assertFails(
    empRef.update({
      roleType: "مدير_غير_صالح",
      updatedAt: updated,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("employees").get());

  // Installment succeeds with clausesAccepted == true and fails if false
  const instRef = alice.collection("users").doc(ALICE_UID).collection("installments").doc("inst-1");
  await assertSucceeds(
    instRef.set({
      contractNumber: "INS-1001",
      customerName: "عائشة محمود",
      customerPhone: "01044335944",
      customerNationalId: "29601011234567",
      productName: "باقة أجهزة",
      totalPrice: 12000.0,
      downPayment: 2000.0,
      interestRate: 15.0,
      monthsCount: 10,
      monthlyAmount: 1150.0,
      paidAmount: 2000.0,
      remainingAmount: 11500.0,
      paidInstallments: 0,
      guarantorName: "سعد محمد",
      guarantorNationalId: "29001011234567",
      guarantorPhone: "01030550754",
      guarantorAddress: "القاهرة",
      guaranteeType: "إيصالات أمانة",
      lateFeePercent: 5.0,
      graceDays: 3,
      clausesAccepted: true,
      status: "نشط",
      contractDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("installments").doc("inst-bad").set({
      contractNumber: "INS-1002",
      customerName: "عميل",
      customerPhone: "",
      customerNationalId: "",
      productName: "صنف",
      totalPrice: 1000.0,
      downPayment: 100.0,
      interestRate: 10.0,
      monthsCount: 5,
      monthlyAmount: 200.0,
      paidAmount: 100.0,
      remainingAmount: 900.0,
      paidInstallments: 0,
      guarantorName: "ضامن",
      guarantorNationalId: "",
      guarantorPhone: "",
      guarantorAddress: "",
      guaranteeType: "إيصالات أمانة",
      lateFeePercent: 2.0,
      graceDays: 3,
      clausesAccepted: false,
      status: "نشط",
      contractDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Return record requires supervisorConfirmed == true
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("returns").doc("ret-1").set({
      returnType: "مرتجع عميل",
      invoiceRef: "INV-201",
      partyName: "عائشة محمود",
      itemsSummary: "فازلين × 1",
      totalAmount: 100.0,
      reason: "استبدال مقاس",
      restockToWarehouse: true,
      supervisorConfirmed: true,
      returnDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("returns").doc("ret-bad").set({
      returnType: "مرتجع عميل",
      invoiceRef: "INV-202",
      partyName: "عائشة محمود",
      itemsSummary: "فازلين × 1",
      totalAmount: 100.0,
      reason: "تالف",
      restockToWarehouse: false,
      supervisorConfirmed: false,
      returnDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Expenses collection & vault validation
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("expenses").doc("exp-1").set({
      category: "إيجار",
      title: "إيجار المحل الشهري",
      amount: 2500.0,
      vault: "خزنة كاش",
      notes: "سداد شهري",
      expenseDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("expenses").doc("exp-bad").set({
      category: "إيجار",
      title: "مصروف غير صالح",
      amount: 100.0,
      vault: "خزنة وهمية",
      notes: "",
      expenseDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("expenses").get());

  // Admin users permissions collection
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("admin_users").doc("adm-1").set({
      username: "cashier1",
      displayName: "سارة الكاشير",
      pinOrPass: "5544",
      canLogin: true,
      canAccessSettings: false,
      canAccessSuppliers: false,
      fullControl: false,
      isActive: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("admin_users").get());
});

test("Inventory models: Categories CRUD, enriched Products (tax & links), and Suppliers validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Empty categories list is allowed for owner
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("categories").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("categories").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("categories").get());

  // Category create + subcategory + partial update
  const catRef = alice.collection("users").doc(ALICE_UID).collection("categories").doc("cat-care");
  await assertSucceeds(
    catRef.set({
      name: "عناية",
      parentCategoryId: "",
      parentGroupName: "عام",
      description: "منتجات العناية الشخصية",
      defaultTaxRatePercent: 14.0,
      sortOrder: 1,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    catRef.update({
      defaultTaxRatePercent: 10.0,
      active: true,
      updatedAt: updated,
    })
  );

  // Category validation rejects invalid tax rate, @DocumentId 'id', and immutable createdAt overwrite
  await assertFails(
    catRef.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("categories").doc("cat-bad-tax").set({
      name: "ضريبة خاطئة",
      parentCategoryId: "",
      parentGroupName: "عام",
      description: "",
      defaultTaxRatePercent: 150.0,
      sortOrder: 2,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("categories").doc("cat-bad-id").set({
      id: "cat-bad-id",
      name: "معرف زائد",
      parentCategoryId: "",
      parentGroupName: "عام",
      description: "",
      defaultTaxRatePercent: 14.0,
      sortOrder: 2,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Enriched Supplier create & update
  const supRef = alice.collection("users").doc(ALICE_UID).collection("suppliers").doc("sup-1003");
  await assertSucceeds(
    supRef.set({
      code: "1003",
      name: "شركة النور للتوريدات",
      phone: "01001112233",
      address: "القاهرة - مدينة نصر",
      email: "orders@alnour.example.com",
      taxNumber: "123-456-789",
      notes: "توريد أسبوعي",
      balance: 2500.0,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    supRef.update({
      notes: "توريد كل أحد",
      active: false,
      updatedAt: updated,
    })
  );

  // Enriched Product with categoryId, supplierId, supplierName, taxRatePercent, taxInclusive
  const prodRef = alice.collection("users").doc(ALICE_UID).collection("products").doc("p-taxed");
  await assertSucceeds(
    prodRef.set({
      sku: "6229990001",
      barcodes: ["6229990001"],
      name: "كريم مرطب 100مل",
      category: "عناية",
      categoryId: "cat-care",
      mainGroup: "عناية",
      subGroup: "شخصي",
      supplierId: "sup-1003",
      supplierName: "شركة النور للتوريدات",
      costPrice: 60.0,
      sellPrice: 100.0,
      wholesalePrice: 88.0,
      superWholesalePrice: 82.0,
      minSellPrice: 75.0,
      taxRatePercent: 14.0,
      taxInclusive: false,
      warehouse: "مخزن فرعي المحل",
      quantity: 12.0,
      minQuantity: 3.0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("products").doc("p-bad-tax").set({
      sku: "6229990002",
      barcodes: ["6229990002"],
      name: "صنف بضريبة سالبة",
      category: "عناية",
      taxRatePercent: -5.0,
      costPrice: 10.0,
      sellPrice: 20.0,
      warehouse: "مخزن فرعي المحل",
      quantity: 1.0,
      minQuantity: 1.0,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Full Kotlin POS sale, sale invoice update, purchase finance entry, and product location fields succeed and reject invalid bounds", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Full AaishaProduct payload including originCountry and shelfLocation
  const prodRef = alice.collection("users").doc(ALICE_UID).collection("products").doc("p-full");
  await assertSucceeds(
    prodRef.set({
      sku: "1005",
      barcodes: ["1005", "6221001005"],
      name: "شامبو طبيعي 400مل",
      category: "عناية",
      categoryId: "cat-care",
      mainGroup: "عناية",
      subGroup: "شخصي",
      supplierId: "sup-1003",
      supplierName: "شركة النور للتوريدات",
      costPrice: 55.0,
      sellPrice: 85.0,
      wholesalePrice: 75.0,
      superWholesalePrice: 70.0,
      minSellPrice: 65.0,
      taxRatePercent: 14.0,
      taxInclusive: false,
      warehouse: "مخزن فرعي المحل",
      originCountry: "مصر",
      shelfLocation: "رف A-3",
      quantity: 10.0,
      minQuantity: 2.0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    prodRef.update({
      originCountry: "تركيا",
      shelfLocation: "رف B-1",
      quantity: 8.0,
      updatedAt: updated,
    })
  );

  // Full completePosSale sale payload (with invoiceType, paidAmount, remainingAmount, invoiceNumber, vault, deliveryFee)
  const saleRef = alice.collection("users").doc(ALICE_UID).collection("sales").doc("sale-1001");
  await assertSucceeds(
    saleRef.set({
      invoiceNumber: "1001",
      invoiceType: "فاتورة ضريبية",
      customerName: "عائشة محمود",
      paymentType: "كاش",
      vault: "خزنة كاش",
      subtotal: 170.0,
      discount: 10.0,
      deliveryFee: 0.0,
      total: 160.0,
      paidAmount: 100.0,
      remainingAmount: 60.0,
      deliveryPhone: "",
      deliveryAddress: "",
      itemsSummary: "شامبو طبيعي 400مل × 2",
      saleDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // updateSaleInvoice partial update
  await assertSucceeds(
    saleRef.update({
      invoiceType: "فاتورة بيع",
      customerName: "عائشة محمود",
      paymentType: "انستا باي",
      discount: 5.0,
      total: 165.0,
      paidAmount: 165.0,
      remainingAmount: 0.0,
      saleDateMillis: Date.now() - 500,
      updatedAt: updated,
    })
  );

  // Reject negative paidAmount or remainingAmount on sales
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("sales").doc("sale-neg-paid").set({
      invoiceNumber: "1002",
      customerName: "عائشة محمود",
      paymentType: "كاش",
      vault: "خزنة كاش",
      subtotal: 100.0,
      discount: 0.0,
      deliveryFee: 0.0,
      total: 100.0,
      paidAmount: -10.0,
      remainingAmount: 110.0,
      deliveryPhone: "",
      deliveryAddress: "",
      itemsSummary: "صنف × 1",
      saleDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Full finance_entries payload from completePosSale / recordPurchaseOrReturn
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("finance_entries").doc("sin-1001").set({
      kind: "income",
      invoiceNumber: "1001",
      title: "فاتورة 1001 (كاش) - عائشة محمود",
      amount: 100.0,
      paidAmount: 100.0,
      remainingAmount: 60.0,
      partyName: "عائشة محمود",
      notes: "شامبو طبيعي 400مل × 2",
      vault: "خزنة كاش",
      entryDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("finance_entries").doc("pur-1001").set({
      kind: "purchase",
      invoiceNumber: "1001",
      title: "فاتورة مشتريات 1001 - شركة النور للتوريدات",
      amount: 550.0,
      paidAmount: 300.0,
      remainingAmount: 250.0,
      partyName: "شركة النور للتوريدات",
      notes: "شامبو طبيعي 400مل × 10",
      vault: "الخزينة التلقائية الرئيسية",
      entryDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("finance_entries").doc("fin-neg-rem").set({
      kind: "income",
      invoiceNumber: "1003",
      title: "فاتورة خاطئة",
      amount: 100.0,
      paidAmount: 100.0,
      remainingAmount: -5.0,
      partyName: "عميل",
      notes: "تجربة",
      vault: "خزنة كاش",
      entryDateMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );
});


