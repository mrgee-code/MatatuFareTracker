/**
 * Cloud Functions for Matatu Fare Tracker.
 *
 * Deploy with:
 *   cd functions && npm install
 *   firebase deploy --only functions
 *
 * Requires the Firebase CLI and a Blaze (pay-as-you-go) plan — Cloud
 * Functions triggers aren't available on the free Spark plan. In practice
 * this stays free/near-free at hobby-project volume.
 */

const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();

/**
 * Fires whenever a new fareReports/{reportId} document is created.
 * Looks up the parent route's name, then publishes a notification to the
 * route's FCM topic (route_<routeId>) — only devices that favorited that
 * route are subscribed to it, so this naturally targets the right audience
 * without the function needing to know who those users are.
 */
exports.notifyOnNewFareReport = onDocumentCreated(
  "fareReports/{reportId}",
  async (event) => {
    const report = event.data?.data();
    if (!report || !report.routeId) return;

    const db = getFirestore();
    const routeDoc = await db.collection("routes").doc(report.routeId).get();
    if (!routeDoc.exists) return;

    const route = routeDoc.data();
    const routeName = `${route.origin} – ${route.destination}`;
    const amount = Math.round(report.amount ?? 0);

    const message = {
      topic: `route_${report.routeId}`,
      notification: {
        title: `New fare on ${routeName}`,
        body: `Someone just reported KSh ${amount}.`,
      },
      data: {
        routeId: report.routeId,
      },
    };

    await getMessaging().send(message);
  }
);
