/**
 * Haven's Cloud Functions: server code that runs on Google's servers, not on
 * the phones. The app never calls these directly; they react to changes in
 * Firestore
 *
 * notifyOnNewExpense - when an expense is added, push a notification to the
 * other members in its split.
 * notifyOnUpdateExpense - when an expense's description, amount, payer or split
 * changes, notify everyone who was or is in the split (except the payer).
 * notifyOnNewSettlement - when a payment is recorded, notify the other person.
 */

const {
  onDocumentCreated,
  onDocumentUpdated,
  onDocumentWritten,
} = require("firebase-functions/v2/firestore");
const {onCall, HttpsError} = require("firebase-functions/v2/https");
const {onSchedule} = require("firebase-functions/v2/scheduler");
const {setGlobalOptions} = require("firebase-functions");
const logger = require("firebase-functions/logger");
const {initializeApp} = require("firebase-admin/app");
const {getFirestore, FieldValue} = require("firebase-admin/firestore");
const {getMessaging} = require("firebase-admin/messaging");

// server access to the project
initializeApp();

setGlobalOptions({region: "us-central1", maxInstances: 10});

const DEAD_TOKEN_ERRORS = [
  "messaging/registration-token-not-registered",
  "messaging/invalid-registration-token",
];

const money = (cents) => `$${(cents / 100).toFixed(2)}`;

/**
 * Sends an expense notification to each recipient's phones.
 * @param {Object} o householdId, expenseId, expense, recipientUids, action
 */
async function sendExpenseNotifications({
  householdId,
  expenseId,
  expense,
  recipientUids,
  action,
}) {
  if (recipientUids.length === 0) return;

  const db = getFirestore();

  // Retrieve recipient documents
  const userDocs = await db.getAll(
      ...recipientUids.map((uid) => db.doc(`users/${uid}`)),
  );

  const shares = expense.shares || {};
  const total = money(expense.amountCents);
  const messages = [];

  // Build one message per device
  for (const userDoc of userDocs) {
    if (userDoc.get("notificationPrefs.expenseAdded") === false) continue;
    // Getting the user token for each user
    const tokens = userDoc.get("fcmTokens") || [];
    // Checking if user is part of shares (required for editing expense)
    const hasShare = Object.prototype.hasOwnProperty.call(
        shares,
        userDoc.id,
    );
    // Creating the body of the notification
    const body = hasShare ?
      `Your share: ${money(shares[userDoc.id])} of ${total}` :
      `Your share in this expense was removed.`;

    for (const token of tokens) {
      messages.push({
        uid: userDoc.id,
        token,
        payload: {
          token,
          notification: {
            title: action === "added" ? "New Expense" : "Expense Updated",
            body: `${expense.paidByName} ${action} ` +
              `${expense.description}. ${body}`,
          },
          android: {
            priority: "high",
            notification: {channelId: "expenses"},
          },
          data: {
            type: "expense",
            householdId,
          },
        },
      });
    }
  }

  await sendAndCleanUp(messages, userDocs, `expense ${expenseId} ${action}`);
}


/**
 * Sends the messages, logs how many arrived, and removes tokens of phones
 * that can't receive anymore (app uninstalled, data cleared).
 * @param {Object[]} messages {uid, token, payload} for each phone
 * @param {Object[]} userDocs the recipients' users/{uid} documents
 * @param {string} label what was sent, for the logs
 */
async function sendAndCleanUp(messages, userDocs, label) {
  if (messages.length === 0) return;

  // Send notifications
  const result = await getMessaging().sendEach(
      messages.map((message) => {
        const payload = message.payload;
        return {
          token: payload.token,
          android: {priority: "high"},
          data: {
            ...payload.data,
            title: payload.notification.title,
            body: payload.notification.body,
          },
        };
      }),
  );

  logger.info(`${label}: sent ${result.successCount}/${messages.length}`);

  // Identify invalid tokens, grouped by user
  const deadTokensByUser = new Map();

  result.responses.forEach((response, i) => {
    if (
      response.error &&
      DEAD_TOKEN_ERRORS.includes(response.error.code)
    ) {
      const uid = messages[i].uid;

      if (!deadTokensByUser.has(uid)) {
        deadTokensByUser.set(uid, []);
      }

      deadTokensByUser.get(uid).push(messages[i].token);
    }
  });

  // Remove invalid tokens from Firestore
  await Promise.all(
      userDocs.map((userDoc) => {
        const dead = deadTokensByUser.get(userDoc.id) || [];

        if (dead.length === 0) return null;

        return userDoc.ref.update({
          fcmTokens: FieldValue.arrayRemove(...dead),
        });
      }),
  );
}


// 1. New expense
exports.notifyOnNewExpense = onDocumentCreated(
    "households/{householdId}/expenses/{expenseId}",
    async (event) => {
    // event.data is the wrapper around the doc
    // while event.data.data() is the field and its values
    // null check
      const expense = event.data && event.data.data();
      if (!expense) return;

      const shares = expense.shares || {};

      const recipients = Object.keys(shares).filter(
          (uid) => uid !== expense.paidByUid,
      );

      await sendExpenseNotifications({
        householdId: event.params.householdId,
        expenseId: event.params.expenseId,
        expense,
        recipientUids: recipients,
        action: "added",
      });
    },
);


// 2. Updated expense
exports.notifyOnUpdateExpense = onDocumentUpdated(
    "households/{householdId}/expenses/{expenseId}",
    async (event) => {
      const before = event.data.before.data();
      const after = event.data.after.data();

      // Compare expense fields (a new payer changes everyone's balances)
      const expenseChanged =
        before.description !== after.description ||
        before.amountCents !== after.amountCents ||
        before.paidByUid !== after.paidByUid;

      // Compare shares independently of object key ordering
      const oldShares = before.shares || {};
      const newShares = after.shares || {};

      const allUids = [
        ...new Set([
          ...Object.keys(oldShares),
          ...Object.keys(newShares),
        ]),
      ];

      const sharesChanged = allUids.some(
          (uid) => oldShares[uid] !== newShares[uid],
      );

      if (!expenseChanged && !sharesChanged) return;

      // Include old and new participants so removed members
      // are also informed about the change
      const recipients = allUids.filter(
          (uid) => uid !== after.paidByUid,
      );

      await sendExpenseNotifications({
        householdId: event.params.householdId,
        expenseId: event.params.expenseId,
        expense: after,
        recipientUids: recipients,
        action: "updated",
      });
    },
);


// 3. New settlement
exports.notifyOnNewSettlement = onDocumentCreated(
    "households/{householdId}/settlements/{settlementId}",
    async (event) => {
      const settlement = event.data && event.data.data();
      if (!settlement) return;

      const {fromUid, toUid, amount, whoSettled, settledInFull} = settlement;
      if (!fromUid || !toUid) return;

      const recipientUid = whoSettled === toUid ? fromUid : toUid;
      if (recipientUid === whoSettled) return;

      const householdId = event.params.householdId;
      const db = getFirestore();
      const [userDoc, recorderDoc] = await db.getAll(
          db.doc(`users/${recipientUid}`),
          db.doc(`households/${householdId}/members/${whoSettled}`),
      );

      const name = recorderDoc.get("displayName") || "A roommate";
      if (userDoc.get("notificationPrefs.expenseAdded") === false) return;
      const paid = money(amount);
      const allSettled = settledInFull ? " You're all settled up." : "";

      const recipientGotPaid = recipientUid === toUid;
      const title = recipientGotPaid ?
        `${name} paid you ${paid}` :
        `${name} received your ${paid} payment`;
      const body = recipientGotPaid ?
        `Payment recorded in Haven.${allSettled}` :
        `${name} marked it as received.${allSettled}`;

      const tokens = userDoc.get("fcmTokens") || [];
      const messages = tokens.map((token) => ({
        uid: recipientUid,
        token,
        payload: {
          token,
          notification: {title, body},
          android: {
            priority: "high",
            notification: {channelId: "expenses"},
          },
          data: {type: "expense", householdId},
        },
      }));

      await sendAndCleanUp(
          messages,
          [userDoc],
          `settlement ${event.params.settlementId}`,
      );
    },
);


/**
 * Sends one notification to some people. Anyone who switched this type off
 * in Settings (users/{uid}.notificationPrefs.<pref> === false) is skipped.
 * @param {Object} o what to send and to whom
 */
async function notifyUsers({
  uids, householdId, title, body, type, channelId, pref, targetId, label,
}) {
  const unique = [...new Set(uids)].filter(Boolean);
  if (unique.length === 0) return;

  const db = getFirestore();
  const userDocs = await db.getAll(
      ...unique.map((uid) => db.doc(`users/${uid}`)),
  );

  const messages = [];
  for (const userDoc of userDocs) {
    if (userDoc.get(`notificationPrefs.${pref}`) === false) continue;
    for (const token of userDoc.get("fcmTokens") || []) {
      messages.push({
        uid: userDoc.id,
        token,
        payload: {
          token,
          notification: {title, body},
          android: {priority: "high", notification: {channelId}},
          data: {type, householdId, targetId: targetId || ""},
        },
      });
    }
  }
  await sendAndCleanUp(messages, userDocs, label);
}

// "Thu, Nov 20" from an epoch day (a calendar day, so format in UTC)
const formatDay = (epochDay) =>
  new Date(epochDay * 86400000).toLocaleDateString("en-US", {
    weekday: "short", month: "short", day: "numeric", timeZone: "UTC",
  });


// 4. A roommate hands a chore over to you
exports.notifyOnTransferRequest = onDocumentCreated(
    "households/{householdId}/choreTransfers/{transferId}",
    async (event) => {
      const t = event.data && event.data.data();
      if (!t || t.status !== "pending" || !t.toUid) return;

      await notifyUsers({
        uids: [t.toUid],
        householdId: event.params.householdId,
        title: "Chore Request",
        body: `${t.fromName}: Can you take over ${t.choreTitle}?`,
        type: "chore_handover",
        channelId: "chores",
        pref: "choreRequested",
        targetId: event.params.transferId,
        label: `transfer ${event.params.transferId} requested`,
      });
    },
);


// 5. Your hand-over was accepted or declined
exports.notifyOnTransferResponse = onDocumentUpdated(
    "households/{householdId}/choreTransfers/{transferId}",
    async (event) => {
      const before = event.data.before.data();
      const after = event.data.after.data();
      if (before.status !== "pending") return;
      if (after.status !== "accepted" && after.status !== "declined") return;

      const accepted = after.status === "accepted";
      await notifyUsers({
        uids: [after.fromUid],
        householdId: event.params.householdId,
        title: accepted ? "Chore Accepted" : "Chore Declined",
        body: `${after.toName} ${after.status} ${after.choreTitle}.`,
        type: "handover_response",
        channelId: "chores",
        pref: accepted ? "choreAccepted" : "choreDeclined",
        targetId: event.params.transferId,
        label: `transfer ${event.params.transferId} ${after.status}`,
      });
    },
);


// 6. A shared chore is added for you (personal chores live in
// personalChores, so they never reach this trigger)
exports.notifyOnNewChore = onDocumentCreated(
    "households/{householdId}/chores/{choreId}",
    async (event) => {
      const chore = event.data && event.data.data();
      if (!chore || !chore.assigneeUid) return;
      // you don't need a push for a chore you gave yourself
      if (chore.assigneeUid === chore.createdByUid) return;

      await notifyUsers({
        uids: [chore.assigneeUid],
        householdId: event.params.householdId,
        title: "New Chore",
        body: `A new chore for you: ${chore.title}. ` +
          `Due ${formatDay(chore.dueEpochDay)}`,
        type: "chore_added",
        channelId: "chores",
        pref: "choreAdded",
        targetId: event.params.choreId,
        label: `chore ${event.params.choreId} added`,
      });
    },
);


// 7. Every morning: tell people their chores are due today.
// Same calendar day the app uses (a whole number of days since 1970).
const TURN_TIME_ZONE = "America/New_York";

const todayEpochDay = (timeZone) => {
  const [y, m, d] = new Intl.DateTimeFormat("en-CA", {timeZone})
      .format(new Date()).split("-").map(Number);
  return Date.UTC(y, m - 1, d) / 86400000;
};

exports.notifyChoresDueToday = onSchedule(
    {schedule: "every day 08:00", timeZone: TURN_TIME_ZONE},
    async () => {
      const db = getFirestore();
      const today = todayEpochDay(TURN_TIME_ZONE);
      const byUser = new Map(); // uid -> {householdId, titles}

      const add = (doc, uid, title) => {
        if (!uid) return;
        if (!byUser.has(uid)) {
          byUser.set(uid, {householdId: doc.ref.parent.parent.id, titles: []});
        }
        byUser.get(uid).titles.push(title);
      };

      // 1) unfinished chores due today
      const open = await db.collectionGroup("chores")
          .where("dueEpochDay", "==", today).get();
      for (const doc of open.docs) {
        const c = doc.data();
        if (!c.done) add(doc, c.assigneeUid, c.title);
      }

      // 2) finished repeating chores whose next turn starts today. The app
      // rolls these over on the phone (resolveOccurrence), so the stored
      // copy still shows the old date: due date + repeat interval = today.
      for (const days of [1, 7, 14]) {
        const rolled = await db.collectionGroup("chores")
            .where("dueEpochDay", "==", today - days).get();
        for (const doc of rolled.docs) {
          const c = doc.data();
          if (!c.done || c.repeatDays !== days || !c.nextAssigneeUid) continue;
          if (c.endEpochDay > 0 && today > c.endEpochDay) continue;
          add(doc, c.rotate ? c.nextAssigneeUid : c.assigneeUid, c.title);
        }
      }

      for (const [uid, {householdId, titles}] of byUser) {
        await notifyUsers({
          uids: [uid],
          householdId,
          title: "It's your turn",
          body: titles.length === 1 ?
            `${titles[0]} · Due today` :
            `${titles.length} chores are due today: ${titles.join(", ")}`,
          type: "chore_turn",
          channelId: "chores",
          pref: "choreTurn",
          label: `due today for ${uid}`,
        });
      }
    },
);


// 8. A roommate joins the household (joining is instant with an invite code,
// so there is no separate "accept" step). Also fires when someone comes back.
exports.notifyOnRoommateJoined = onDocumentWritten(
    "households/{householdId}/members/{uid}",
    async (event) => {
      const before = event.data.before.exists ?
        event.data.before.data() : null;
      const after = event.data.after.exists ? event.data.after.data() : null;
      if (!after || after.active !== true) return;
      if (before && before.active === true) return; // some other edit

      const {householdId, uid} = event.params;
      const members = await getFirestore()
          .collection(`households/${householdId}/members`)
          .where("active", "==", true).get();
      const others = members.docs.map((d) => d.id).filter((id) => id !== uid);

      await notifyUsers({
        uids: others,
        householdId,
        title: "New Roommate",
        body: `${after.displayName || "Someone"} joined your household.`,
        type: "roommate_accepted",
        channelId: "roommates",
        pref: "roommateJoined",
        targetId: uid,
        label: `roommate ${uid} joined`,
      });
    },
);


/**
 * Resends a pending handover notification without changing the request.
 */
exports.resendTransferNotification = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Please sign in.");
  }

  const uid = request.auth.uid;
  const {householdId, transferId} = request.data || {};

  if (
    typeof householdId !== "string" ||
    typeof transferId !== "string" ||
    !householdId || !transferId ||
    householdId.includes("/") || transferId.includes("/")
  ) {
    throw new HttpsError("invalid-argument", "Invalid request.");
  }

  const db = getFirestore();
  const household = db.collection("households").doc(householdId);
  const transfer = household.collection("choreTransfers").doc(transferId);

  // Server-managed cooldown, separate from editable household documents.
  const cooldown = db.collection("transferReminderLimits")
      .doc(householdId).collection("requests").doc(transferId);

  const t = await db.runTransaction(async (tx) => {
    const snap = await tx.get(transfer);
    const data = snap.data();

    if (!data || data.fromUid !== uid) {
      throw new HttpsError("permission-denied", "Not your request.");
    }

    if (data.status !== "pending") {
      throw new HttpsError("failed-precondition", "Request is closed.");
    }

    const [sender, receiver, chore, limit, user] = await Promise.all([
      tx.get(household.collection("members").doc(uid)),
      tx.get(household.collection("members").doc(data.toUid)),
      tx.get(household.collection("chores").doc(data.choreId)),
      tx.get(cooldown),
      tx.get(db.collection("users").doc(data.toUid)),
    ]);

    if (sender.get("active") !== true ||
        receiver.get("active") !== true ||
        receiver.get("vacation") === true) {
      throw new HttpsError("failed-precondition", "Roommate unavailable.");
    }

    const c = chore.data();

    if (!c || c.done ||
        c.assigneeUid !== uid ||
        c.dueEpochDay !== data.dueEpochDay) {
      throw new HttpsError("failed-precondition", "Chore has changed.");
    }

    if (user.get("notificationPrefs.choreRequested") === false) {
      throw new HttpsError(
          "failed-precondition", "Roommate has reminders disabled.",
      );
    }

    const last = limit.get("lastReminderAt");
    const created = data.createdAt;
    const lastMillis = Math.max(
        last ? last.toMillis() : 0,
        created ? created.toMillis() : 0,
    );

    if (Date.now() - lastMillis < 300000) {
      throw new HttpsError(
          "resource-exhausted", "Please wait five minutes between reminders.",
      );
    }

    tx.set(cooldown, {
      lastReminderAt: FieldValue.serverTimestamp(),
    });

    return data;
  });

  await notifyUsers({
    uids: [t.toUid],
    householdId,
    title: "Chore Request Reminder",
    body: `${t.fromName}: Can you take over ${t.choreTitle}?`,
    type: "chore_handover",
    channelId: "chores",
    pref: "choreRequested",
    targetId: transferId,
    label: `transfer ${transferId} reminder`,
  });

  return {ok: true};
});
