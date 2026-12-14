// Google Play subscriptions through RevenueCat.
// The Android app identifies each signed-in user to RevenueCat as "jr_<user id>". Whenever RevenueCat tells us
// something changed (webhook) or the app asks (/api/billing/sync), we read the customer's current state from the
// RevenueCat REST API and store how long their "pro" entitlement lasts in users.play_until. accessFor() reads that,
// so Pro bought in the Android app works on the website too.
import { timingSafeEqual } from 'node:crypto';
import { query } from '../db.js';

const secretKey = () => process.env.REVENUECAT_SECRET_KEY || '';
export const entitlementId = () => process.env.REVENUECAT_ENTITLEMENT || 'pro';
export const revenueCatEnabled = () => !!secretKey();
export const playStoreUrl = () => process.env.PLAY_STORE_URL || 'https://play.google.com/store/apps/details?id=com.sustainablesolution360.jobradar';

export const rcAppUserId = (userId) => `jr_${userId}`;
export function userIdFromRc(appUserId) {
  const m = /^jr_(\d+)$/.exec(String(appUserId || ''));
  return m ? Number(m[1]) : null;
}

/** Constant-time check of the webhook Authorization header (accepts "secret" or "Bearer secret"). */
export function webhookAuthorized(header) {
  const want = process.env.REVENUECAT_WEBHOOK_AUTH || '';
  if (!want) return false;
  const got = String(header || '');
  return [want, `Bearer ${want}`].some((w) => {
    const a = Buffer.from(got); const b = Buffer.from(w);
    return a.length === b.length && timingSafeEqual(a, b);
  });
}

/** Reads the user's subscription from RevenueCat and saves it. Returns the updated user row (or null if not set up). */
export async function syncPlay(userId) {
  if (!revenueCatEnabled() || !userId) return null;
  const res = await fetch(`https://api.revenuecat.com/v1/subscribers/${encodeURIComponent(rcAppUserId(userId))}`, {
    headers: { authorization: `Bearer ${secretKey()}`, accept: 'application/json' },
    signal: AbortSignal.timeout(15000),
  });
  if (!res.ok) throw Object.assign(new Error(`RevenueCat answered ${res.status}`), { status: 502 });
  const { subscriber } = await res.json();
  const ent = subscriber?.entitlements?.[entitlementId()];
  let until = null; let product = null; let willRenew = null;
  if (ent) {
    product = ent.product_identifier || null;
    // Lifetime entitlements have no expiry
    until = ent.expires_date ? new Date(ent.expires_date) : new Date('2100-01-01T00:00:00Z');
    const subs = subscriber.subscriptions || {};
    const sub = subs[product] || Object.entries(subs).find(([k]) => k.split(':')[0] === String(product).split(':')[0])?.[1];
    if (sub) {
      // During a billing grace period Google keeps access open — honour it
      if (sub.grace_period_expires_date && new Date(sub.grace_period_expires_date) > until) until = new Date(sub.grace_period_expires_date);
      willRenew = !sub.unsubscribe_detected_at && !sub.billing_issues_detected_at;
    }
  }
  const { rows: [u] } = await query(
    `UPDATE users SET play_until = $2, play_product = $3, play_will_renew = $4, play_synced_at = now() WHERE id = $1 RETURNING *`,
    [userId, until, product, willRenew]);
  return u || null;
}
