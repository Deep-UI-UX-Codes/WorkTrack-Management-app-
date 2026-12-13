
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, Timestamp } = require("firebase-admin/firestore");
const { getAuth } = require("firebase-admin/auth");
const crypto = require("crypto");

initializeApp();

const db = getFirestore();
const auth = getAuth();

const PLANS = {
  monthly: { amount: 549, days: 30 },
  quarterly: { amount: 1400, days: 90 },
  halfyearly: { amount: 3100, days: 180 },
  yearly: { amount: 6400, days: 365 }
};

// CUSTOMER PAYMENT REQUEST
exports.submitPayment = onCall(async (request) => {
  const { name, email, plan, utr } = request.data || {};

  if (!name || !email || !utr || !PLANS[plan]) {
    throw new HttpsError("invalid-argument", "Please fill all details.");
  }

  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    throw new HttpsError("invalid-argument", "Invalid email.");
  }

  if (!/^[A-Za-z0-9]{8,30}$/.test(utr)) {
    throw new HttpsError("invalid-argument", "Invalid UTR format.");
  }

  const existing = await db.collection("paymentRequests")
    .where("utr", "==", utr)
    .limit(1).get();

  if (!existing.empty) {
    throw new HttpsError("already-exists", "UTR already submitted.");
  }

  const ref = await db.collection("paymentRequests").add({
    name: String(name).trim().slice(0, 100),
    email: String(email).trim().toLowerCase(),
    plan,
    amount: PLANS[plan].amount,
    utr,
    status: "pending",
    createdAt: Timestamp.now()
  });

  return {
    success: true,
    requestId: ref.id,
    message: "Payment request submitted for verification."
  };
});

// ADMIN APPROVES PAYMENT
exports.approvePayment = onCall(async (request) => {
  if (!request.auth || request.auth.token.admin !== true) {
    throw new HttpsError("permission-denied", "Admin only.");
  }

  const requestId = request.data?.requestId;

  if (!requestId) {
    throw new HttpsError("invalid-argument", "Request ID required.");
  }

  const ref = db.collection("paymentRequests").doc(requestId);
  const snap = await ref.get();

  if (!snap.exists || snap.data().status !== "pending") {
    throw new HttpsError("failed-precondition", "Request not pending.");
  }

  const payment = snap.data();
  const plan = PLANS[payment.plan];

  if (!plan || plan.amount !== payment.amount) {
    throw new HttpsError("failed-precondition", "Invalid plan.");
  }

  let user;

  try {
    user = await auth.getUserByEmail(payment.email);
  } catch (error) {
    if (error.code !== "auth/user-not-found") throw error;

    user = await auth.createUser({
      email: payment.email,
      displayName: payment.name,
      password: crypto.randomBytes(32).toString("hex"),
      emailVerified: false
    });
  }

  const now = Timestamp.now();
  const oldSub = await db.collection("subscriptions")
    .doc(user.uid).get();

  const oldExpiry = oldSub.exists
    ? oldSub.data().expiresAt?.toDate()
    : null;

  const start = oldExpiry && oldExpiry > now.toDate()
    ? oldExpiry
    : now.toDate();

  const expiry = new Date(start);
  expiry.setDate(expiry.getDate() + plan.days);

  await db.collection("subscriptions").doc(user.uid).set({
    uid: user.uid,
    email: payment.email,
    plan: payment.plan,
    status: "active",
    startsAt: now,
    expiresAt: Timestamp.fromDate(expiry),
    updatedAt: now
  });

  await ref.update({
    status: "approved",
    uid: user.uid,
    approvedAt: now
  });

  // Generate secure password setup link
  const resetLink = await auth.generatePasswordResetLink(
    payment.email
  );

  // Firebase Trigger Email extension can send this email.
  await db.collection("mail").add({
    to: payment.email,
    message: {
      subject: "Welcome to WorkTrack Pro Premium",
      text:
        "Your payment has been verified.\n" +
        "Your Premium account is active.\n\n" +
        "Set your password using this secure link:\n" +
        resetLink + "\n\n" +
        "Subscription expires on: " + expiry.toDateString()
    }
  });

  return {
    success: true,
    email: payment.email,
    expiry: expiry.toISOString()
  };
});
