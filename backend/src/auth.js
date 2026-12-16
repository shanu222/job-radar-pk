import jwt from 'jsonwebtoken';
import { config } from './config.js';
import { query } from './db.js';
import { getSettings } from './lib/settings.js';

// Tokens carry the user's token_version: bumping it (password change, disable, "log out everywhere")
// instantly invalidates every token issued before. Admin sessions are short-lived.
export const signToken = (user) =>
  jwt.sign({ uid: user.id, tv: user.token_version || 0 }, config.jwtSecret, {
    expiresIn: user.role === 'admin' ? '12h' : '30d',
    algorithm: 'HS256',
  });

async function userFromToken(token) {
  const { uid, tv } = jwt.verify(token, config.jwtSecret, { algorithms: ['HS256'] });
  const { rows } = await query('SELECT * FROM users WHERE id = $1', [uid]);
  const u = rows[0];
  if (!u || u.disabled || (u.token_version || 0) !== (tv || 0)) return null;
  return u;
}

const bearer = (req) => (req.headers.authorization || '').replace(/^Bearer /, '');

export async function requireAuth(req, res, next) {
  try {
    const token = bearer(req) || (req.method === 'GET' && req.path.endsWith('.ics') ? req.query.token : '');
    if (!token) return res.status(401).json({ error: 'Please sign in' });
    const user = await userFromToken(token);
    if (!user) return res.status(401).json({ error: 'Session expired, please sign in again' });
    if (!user.email_verified && user.role !== 'admin') return res.status(401).json({ error: 'Please verify your email to continue', needsVerification: true });
    req.user = user;
    next();
  } catch {
    res.status(401).json({ error: 'Session expired, please sign in again' });
  }
}

export async function optionalAuth(req, _res, next) {
  const token = bearer(req);
  if (token) { try { req.user = await userFromToken(token); } catch { /* ignore */ } }
  next();
}

/** Admin = signed-in user with role 'admin', or the ADMIN_KEY header (for scripts/cron). */
export async function requireAdmin(req, res, next) {
  if (config.adminKey && req.headers['x-admin-key'] && req.headers['x-admin-key'] === config.adminKey) return next();
  try {
    const user = bearer(req) ? await userFromToken(bearer(req)) : null;
    if (user?.role === 'admin') { req.user = user; return next(); }
  } catch { /* fallthrough */ }
  res.status(403).json({ error: 'Admins only' });
}

/** Has this user paid (or been given Pro by an admin)? Paying users never see ads. */
function hasPaidPro(user) {
  if (!user) return false;
  if (user.role === 'admin' || user.is_free) return true;
  const now = new Date();
  return (user.play_until && new Date(user.play_until) > now) || (user.paid_until && new Date(user.paid_until) > now);
}

/** Can this user use CV upload / matching / AI? Also says whether Pro is on sale and whether to show ads. */
export async function accessFor(user) {
  const s = await getSettings();
  const extra = {
    subscriptions: !s.global_free,
    show_ads: s.ads_enabled !== false && !hasPaidPro(user),
    ai_credits: user?.ai_credits || 0,
  };
  return { ...(await baseAccess(user, s)), ...extra };
}

async function baseAccess(user, s) {
  if (!user) return { active: false, reason: 'signed_out' };
  if (user.role === 'admin') return { active: true, reason: 'admin' };
  if (s.global_free) return { active: true, reason: 'free_for_all' };
  if (user.is_free) return { active: true, reason: 'free_user' };
  const now = new Date();
  const play = user.play_until && new Date(user.play_until) > now ? new Date(user.play_until) : null;
  const manual = user.paid_until && new Date(user.paid_until) > now ? new Date(user.paid_until) : null;
  if (play && (!manual || play >= manual)) return { active: true, reason: 'play', paid_until: play.toISOString(), will_renew: user.play_will_renew ?? null };
  if (manual) return { active: true, reason: 'paid', paid_until: user.paid_until };
  const last = [user.play_until, user.paid_until].filter(Boolean).map((d) => new Date(d)).sort((a, b) => b - a)[0];
  return { active: false, reason: last ? 'expired' : 'unpaid', paid_until: last ? last.toISOString() : null };
}

export async function requireAccess(req, res, next) {
  const a = await accessFor(req.user);
  if (a.active) return next();
  res.status(402).json({
    error: a.reason === 'expired'
      ? 'Your JobRadar Pro subscription has ended. Renew it in the JobRadar PK Android app to keep using CV matching.'
      : 'CV matching is part of JobRadar Pro. Subscribe in the JobRadar PK Android app (Google Play) — it unlocks on the website too.',
    code: 'PAYMENT_REQUIRED',
  });
}

export const userView = async (u) => ({
  id: u.id, email: u.email, name: u.name, role: u.role, skills: u.skills, titles: u.titles,
  experience_years: u.experience_years, pref_locations: u.pref_locations, pref_categories: u.pref_categories,
  email_alerts: u.email_alerts, has_cv: !!u.cv_text, google: !!u.google_uid, has_password: !String(u.password_hash || '').startsWith('!'),
  country: u.country || null, domicile: u.domicile || null,
  is_free: u.is_free, paid_until: u.paid_until, play_until: u.play_until || null, play_will_renew: u.play_will_renew ?? null,
  play_product: u.play_product || null, access: await accessFor(u),
});

export async function audit(adminId, action, target, detail) {
  await query('INSERT INTO audit_log (admin_id, action, target, detail) VALUES ($1,$2,$3,$4)', [adminId || null, action, target || null, detail ? JSON.stringify(detail) : null]);
}
