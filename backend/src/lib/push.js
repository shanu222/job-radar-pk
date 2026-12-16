// Firebase Cloud Messaging (HTTP v1) — real-time notifications to the Android app.
// Needs FIREBASE_SERVICE_ACCOUNT on the server: the JSON key from Firebase → Project settings →
// Service accounts → Generate new private key (paste the whole JSON, or base64 of it).
import { SignJWT, importPKCS8 } from 'jose';
import { query } from '../db.js';

let account;
function serviceAccount() {
  if (account !== undefined) return account;
  const raw = (process.env.FIREBASE_SERVICE_ACCOUNT || '').trim();
  if (!raw) return (account = null);
  try {
    const json = raw.startsWith('{') ? raw : Buffer.from(raw, 'base64').toString('utf8');
    const a = JSON.parse(json);
    account = a.client_email && a.private_key && a.project_id ? a : null;
  } catch { account = null; }
  if (!account) console.warn('[push] FIREBASE_SERVICE_ACCOUNT is not valid JSON');
  return account;
}

export const pushEnabled = () => !!serviceAccount();

let cached = { token: null, exp: 0 };
async function accessToken() {
  if (cached.token && Date.now() < cached.exp - 60_000) return cached.token;
  const a = serviceAccount();
  const key = await importPKCS8(a.private_key, 'RS256');
  const now = Math.floor(Date.now() / 1000);
  const assertion = await new SignJWT({ scope: 'https://www.googleapis.com/auth/firebase.messaging' })
    .setProtectedHeader({ alg: 'RS256', typ: 'JWT' })
    .setIssuer(a.client_email).setSubject(a.client_email)
    .setAudience('https://oauth2.googleapis.com/token')
    .setIssuedAt(now).setExpirationTime(now + 3600)
    .sign(key);
  const res = await fetch('https://oauth2.googleapis.com/token', {
    method: 'POST',
    headers: { 'content-type': 'application/x-www-form-urlencoded' },
    body: new URLSearchParams({ grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer', assertion }),
  });
  if (!res.ok) throw new Error(`FCM auth failed (${res.status})`);
  const j = await res.json();
  cached = { token: j.access_token, exp: Date.now() + (j.expires_in || 3600) * 1000 };
  return cached.token;
}

/**
 * Sends one notification to every device of a user. Data-only messages, so the app always builds the
 * notification itself (same look in foreground and background). Returns how many devices got it.
 * data: { title, body, channel: 'deadlines'|'matches'|'news', jobId?, url? }
 */
export async function pushToUser(userId, data) {
  if (!pushEnabled()) return 0;
  const { rows } = await query('SELECT token FROM push_tokens WHERE user_id = $1', [userId]);
  let delivered = 0;
  for (const { token } of rows) {
    if (await sendOne(token, data)) delivered++;
  }
  return delivered;
}

async function sendOne(token, data) {
  const a = serviceAccount();
  const payload = Object.fromEntries(Object.entries(data).filter(([, v]) => v != null).map(([k, v]) => [k, String(v)]));
  try {
    const res = await fetch(`https://fcm.googleapis.com/v1/projects/${a.project_id}/messages:send`, {
      method: 'POST',
      headers: { authorization: `Bearer ${await accessToken()}`, 'content-type': 'application/json' },
      body: JSON.stringify({ message: { token, data: payload, android: { priority: 'HIGH', ttl: '86400s' } } }),
    });
    if (res.ok) return true;
    const err = await res.text();
    // Uninstalled app or expired token: forget it
    if (res.status === 404 || /UNREGISTERED|INVALID_ARGUMENT/.test(err)) await query('DELETE FROM push_tokens WHERE token = $1', [token]);
    else console.warn('[push] send failed', res.status, err.slice(0, 200));
  } catch (e) {
    console.warn('[push] send error', e.message);
  }
  return false;
}

/** Admin broadcast to every device (optionally only free or only Pro users). */
export async function pushToAll(data) {
  if (!pushEnabled()) return 0;
  const { rows } = await query('SELECT DISTINCT t.user_id FROM push_tokens t JOIN users u ON u.id = t.user_id WHERE NOT u.disabled');
  let n = 0;
  for (const r of rows) n += await pushToUser(r.user_id, data);
  return n;
}
