import { query } from '../db.js';
import { matchJobsForUser } from './matching.js';
import { accessFor } from '../auth.js';
import { pushEnabled, pushToUser } from '../lib/push.js';

/**
 * Real-time phone notifications (runs every hour and right after each job import):
 *  • saved jobs closing in 3 days, tomorrow or today (everyone)
 *  • new strong CV matches (users with CV matching access)
 * Each job is notified at most once per kind, tracked in reminders_sent with 'push-' kinds.
 */
export async function runPushAlerts() {
  if (!pushEnabled()) return { sent: 0, skipped: 'FIREBASE_SERVICE_ACCOUNT not set' };
  const { rows: users } = await query(
    `SELECT u.* FROM users u WHERE NOT u.disabled AND EXISTS (SELECT 1 FROM push_tokens t WHERE t.user_id = u.id)`);
  let sent = 0;
  for (const u of users) {
    try {
      const already = new Set((await query(`SELECT job_id, kind FROM reminders_sent WHERE user_id = $1 AND kind LIKE 'push-%'`, [u.id])).rows.map((r) => `${r.job_id}:${r.kind}`));
      const mark = (jobId, kind) => query(`INSERT INTO reminders_sent (user_id, job_id, kind) VALUES ($1,$2,$3) ON CONFLICT DO NOTHING`, [u.id, jobId, kind]);

      // 1. Saved jobs closing soon
      const { rows: closing } = await query(
        `SELECT j.id, j.title, j.company, (j.deadline - CURRENT_DATE) AS days_left
           FROM saved_jobs s JOIN jobs j ON j.id = s.job_id
          WHERE s.user_id = $1 AND s.status IN ('saved','applied') AND j.deadline BETWEEN CURRENT_DATE AND CURRENT_DATE + 3
          ORDER BY j.deadline`, [u.id]);
      for (const j of closing) {
        const d = Number(j.days_left);
        if (![0, 1, 3].includes(d)) continue;
        const kind = `push-d${d}`;
        if (already.has(`${j.id}:${kind}`)) continue;
        const title = d === 0 ? 'Last date today' : d === 1 ? 'Closes tomorrow' : 'Closes in 3 days';
        if (await pushToUser(u.id, { title, body: j.title + (j.company ? ` — ${j.company}` : ''), channel: 'deadlines', jobId: j.id })) sent++;
        await mark(j.id, kind);
      }

      // 2. New strong CV matches (one grouped notification)
      if (u.cv_text && (await accessFor(u)).active) {
        const fresh = (await matchJobsForUser(u, { sinceHours: 6, minScore: 70, limit: 10 })).filter((j) => !already.has(`${j.id}:push-match`));
        if (fresh.length) {
          const top = fresh[0];
          const title = fresh.length === 1 ? 'New strong match for your CV' : `${fresh.length} new strong matches for your CV`;
          if (await pushToUser(u.id, { title, body: `${Math.round(top.score || 0)}% · ${top.title}${top.company ? ` — ${top.company}` : ''}`, channel: 'matches', jobId: top.id })) sent++;
          for (const j of fresh) await mark(j.id, 'push-match');
        }
      }
    } catch (e) {
      console.error(`[push] user ${u.id}:`, e.message);
    }
  }
  if (sent) console.log(`[push] sent ${sent} notifications`);
  return { sent };
}
