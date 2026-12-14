// Billing. JobRadar Pro is a Google Play subscription bought in the Android app and tracked through RevenueCat;
// the same account gets Pro on the website. Manual payments (Easypaisa / JazzCash / bank) are closed.
import { Router } from 'express';
import rateLimit from 'express-rate-limit';
import { query } from '../db.js';
import { requireAuth, userView, audit } from '../auth.js';
import { syncPlay, revenueCatEnabled, userIdFromRc, webhookAuthorized } from '../lib/revenuecat.js';
import { getSettings, publicSettings } from '../lib/settings.js';

const r = Router();
const syncLimiter = rateLimit({ windowMs: 60_000, limit: 10, keyGenerator: (req) => `s${req.user?.id}`, message: { error: 'Please wait a moment and try again.' } });

/** Identify the image by its bytes, not by the file name/extension the browser claims. */
export function sniffImage(buf) {
  if (!buf || buf.length < 12) return null;
  if (buf[0] === 0x89 && buf.subarray(1, 4).toString('latin1') === 'PNG') return 'image/png';
  if (buf[0] === 0xff && buf[1] === 0xd8 && buf[2] === 0xff) return 'image/jpeg';
  if (buf.subarray(0, 4).toString('latin1') === 'RIFF' && buf.subarray(8, 12).toString('latin1') === 'WEBP') return 'image/webp';
  return null;
}

r.get('/plan', async (_req, res) => res.json(publicSettings(await getSettings())));

r.get('/payments', requireAuth, async (req, res) => {
  const { rows } = await query(
    `SELECT id, method, amount, txn_id, sender_number, status, admin_note, days_granted, created_at, reviewed_at
       FROM payments WHERE user_id = $1 ORDER BY created_at DESC LIMIT 50`, [req.user.id]);
  res.json({ payments: rows });
});

// Manual Easypaisa / JazzCash / bank payments are closed: Pro is sold only as a Google Play subscription in
// the Android app. Old payment records stay readable above and in the admin panel.
r.post('/payments', requireAuth, (_req, res) => res.status(410).json({
  error: 'Payments by Easypaisa, JazzCash or bank are no longer accepted. Subscribe to JobRadar Pro in the JobRadar PK Android app on Google Play — it unlocks on the website too.',
  code: 'USE_GOOGLE_PLAY',
}));

/** The app (after a purchase) or the website ("I already subscribed") asks us to re-read the user's subscription. */
r.post('/sync', requireAuth, syncLimiter, async (req, res) => {
  if (!revenueCatEnabled()) return res.json({ user: await userView(req.user), synced: false });
  try {
    const u = await syncPlay(req.user.id);
    res.json({ user: await userView(u || req.user), synced: true });
  } catch (e) {
    console.error('[billing sync]', e.message);
    res.status(502).json({ error: 'Couldn’t check your Google Play subscription right now. Please try again in a minute.' });
  }
});

/**
 * RevenueCat webhook. Set its URL to <API>/api/billing/revenuecat and its Authorization header to REVENUECAT_WEBHOOK_AUTH.
 * We answer at once and then re-read every account the event mentions (purchases, renewals, cancellations,
 * expirations, refunds and transfers all come down to "what is this customer's entitlement now").
 */
r.post('/revenuecat', async (req, res) => {
  if (!webhookAuthorized(req.headers.authorization)) return res.status(401).json({ error: 'Unauthorized' });
  const e = req.body?.event || {};
  const ids = new Set(
    [e.app_user_id, e.original_app_user_id, ...(e.aliases || []), ...(e.transferred_from || []), ...(e.transferred_to || [])]
      .map(userIdFromRc).filter(Boolean),
  );
  res.json({ ok: true });
  for (const id of ids) {
    syncPlay(id)
      .then((u) => u && audit(null, 'play.sync', `user:${id}`, { event: e.type, env: e.environment, until: u.play_until }))
      .catch((err) => console.error('[revenuecat webhook]', e.type, id, err.message));
  }
});

export default r;
