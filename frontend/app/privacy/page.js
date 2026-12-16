export const metadata = { title: 'Privacy Policy | JobRadar PK' };

const H = ({ children }) => <h2 className="mt-8 text-xl font-bold">{children}</h2>;

export default function Privacy() {
  return (
    <div className="mx-auto max-w-3xl px-4 py-10 leading-relaxed sm:px-6">
      <h1 className="font-display text-3xl font-bold">Privacy Policy</h1>
      <p className="mt-2 text-ink-soft">Last updated: 17 December 2026</p>
      <p className="mt-6">JobRadar PK (the website and the Android app) is operated by Resilience Technologies Labs (SMC-Private) Limited / Sustainable Solution 360, Islamabad, Pakistan (“we”). This policy explains what we collect, why, and the choices you have. JobRadar PK is an independent service and is not affiliated with any government body or employer.</p>

      <H>What we collect</H>
      <ul className="mt-3 list-disc space-y-2 pl-6">
        <li><b>Account details:</b> your name, email address, password (stored only as a secure hash), country and domicile province. If you sign in with Google, we receive your name, email and Google account ID.</li>
        <li><b>Your CV (optional, Pro):</b> the text of the CV you upload and the skills, job titles and years of experience we extract from it. The original file is not kept.</li>
        <li><b>Job search activity:</b> jobs you save, their status in your tracker, and your job preferences.</li>
        <li><b>Ads (Android app):</b> free users of the Android app may see ads from Google AdMob. AdMob may collect your device’s advertising ID, approximate location from your IP address, and information about how you interact with ads, to show and measure ads. You can reset or delete your advertising ID, or opt out of personalised ads, in your phone’s Settings → Google → Ads. Users in the EU and UK are asked for consent first. People who pay for Pro do not see ads.</li>
        <li><b>Subscriptions (Pro):</b> Pro is bought through Google Play in the Android app. Google processes the payment; we receive only your subscription status (product, start, renewal and expiry dates) through RevenueCat, linked to your JobRadar account number. We never see your card or payment details. Records of earlier manual payments (method, amount, transaction ID, sender number, screenshot) are kept for accounting.</li>
        <li><b>Technical data:</b> basic server logs (IP address, time, request) kept for security and rate limiting.</li>
      </ul>

      <H>How we use it</H>
      <ul className="mt-3 list-disc space-y-2 pl-6">
        <li>To run your account and show jobs you are eligible for.</li>
        <li>To match jobs to your CV and, if you ask, to generate a fit check or cover letter with an AI provider.</li>
        <li>To send verification codes, deadline reminders, match alerts and payment confirmations by email, and reminders as notifications on your phone.</li>
        <li>To unlock Pro on the app and website for your subscription, and to prevent fraud and abuse.</li>
      </ul>
      <p className="mt-3">We do not sell your personal data and we do not show third-party ads.</p>

      <H>Who we share it with</H>
      <ul className="mt-3 list-disc space-y-2 pl-6">
        <li><b>Service providers</b> that host or process data for us: Railway (servers and database), Vercel (website hosting), Resend (email), Google (sign-in and Google Play billing), RevenueCat (subscription status), Google AdMob (ads in the Android app), Google Firebase Cloud Messaging (phone notifications, using a device token), and the AI provider configured for the AI tools (e.g. Google Gemini), which receives the job advertisement and your CV text only when you use an AI tool.</li>
        <li><b>Job searches:</b> job titles and locations (not your name or contact details) are sent to Google Jobs via RapidAPI to find listings for you.</li>
        <li>Employers do <b>not</b> receive your CV from us. You apply on the original advertisement yourself.</li>
        <li>Authorities, if required by Pakistani law.</li>
      </ul>

      <H>Security and retention</H>
      <p className="mt-3">Data is sent over HTTPS and stored in access-controlled databases. Passwords are hashed with bcrypt. We keep your data while your account exists. Payment records may be kept for up to 5 years for accounting where the law requires.</p>

      <H>Your choices and rights</H>
      <ul className="mt-3 list-disc space-y-2 pl-6">
        <li>Edit your profile and preferences, or replace your CV, at any time.</li>
        <li>Turn off email alerts in Profile, and phone notifications in the app or your phone settings.</li>
        <li>Delete your account and all its data from Profile → Password &amp; account → Delete my account, or see <a className="text-brand underline" href="/delete-account">how to delete your account</a>.</li>
      </ul>

      <H>Children</H>
      <p className="mt-3">JobRadar PK is meant for job seekers aged 18 and over and is not directed at children.</p>

      <H>Contact</H>
      <p className="mt-3">Email <a className="text-brand underline" href="mailto:shahnawaz@sustainablesolution360.com">shahnawaz@sustainablesolution360.com</a> or WhatsApp +92 340 3318127.</p>
    </div>
  );
}
