const env = process.env;

export const config = {
  port: Number(env.PORT || 4000),
  databaseUrl: env.DATABASE_URL,
  jwtSecret: env.JWT_SECRET || 'dev-only-change-me',
  // This API's own public URL (for links in emails). Railway sets RAILWAY_PUBLIC_DOMAIN automatically.
  publicApiUrl: (env.PUBLIC_API_URL || (env.RAILWAY_PUBLIC_DOMAIN ? `https://${env.RAILWAY_PUBLIC_DOMAIN}` : `http://localhost:${env.PORT || 4000}`)).replace(/\/$/, ''),
  frontendUrl: (env.FRONTEND_URL || 'http://localhost:3000').split(',').map((s) => s.trim()),
  adminKey: env.ADMIN_KEY || '',

  // Optional paid/keyed sources
  rapidApiKey: env.RAPIDAPI_KEY || '', // JSearch (Google Jobs aggregator, covers Pakistan + world)
  anthropicKey: env.ANTHROPIC_API_KEY || '', // optional: smarter CV skill extraction

  // Email (any SMTP: Gmail app password, Resend SMTP, Brevo, Zoho...)
  smtp: {
    host: env.SMTP_HOST || '',
    port: Number(env.SMTP_PORT || 587),
    user: env.SMTP_USER || '',
    pass: env.SMTP_PASS || '',
    from: env.MAIL_FROM || 'JobRadar PK <alerts@example.com>',
  },

  // Cron schedules (server time is UTC on Railway). Defaults: ingest every 3h, reminders 04:00 UTC = 9:00 PKT
  ingestCron: env.INGEST_CRON || '0 */3 * * *',
  reminderCron: env.REMINDER_CRON || '20 * * * *', // hourly: emails go out soon after a match or deadline appears (each job once)
  reminderDaysAhead: Number(env.REMINDER_DAYS_AHEAD || 3),
  runIngestOnBoot: env.RUN_INGEST_ON_BOOT !== 'false',
  userAgent: env.SCRAPER_USER_AGENT || 'JobRadarPK/1.0 (+https://jobradar.pk; job aggregator)',
};
