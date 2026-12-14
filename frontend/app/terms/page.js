export const metadata = { title: 'Terms of Service | JobRadar PK' };

const H = ({ children }) => <h2 className="mt-8 text-xl font-bold">{children}</h2>;

export default function Terms() {
  return (
    <div className="mx-auto max-w-3xl px-4 py-10 leading-relaxed sm:px-6">
      <h1 className="font-display text-3xl font-bold">Terms of Service</h1>
      <p className="mt-2 text-ink-soft">Last updated: 14 December 2026</p>
      <p className="mt-6">These terms apply to JobRadar PK, the website and the Android app, operated by Resilience Technologies Labs (SMC-Private) Limited / Sustainable Solution 360, Islamabad, Pakistan (“we”, “us”). By creating an account or using JobRadar PK you agree to these terms and to our <a className="text-brand underline" href="/privacy">Privacy Policy</a>. If you do not agree, please do not use the service.</p>

      <H>What JobRadar PK does</H>
      <p className="mt-3">JobRadar PK collects job advertisements from public sources, such as government and company websites, newspapers and job boards, and shows them in one place with their deadlines. It can match jobs to your CV and send you reminders. JobRadar PK is an independent service. It is not affiliated with, endorsed by or acting for any government body, employer or recruiter.</p>

      <H>Job listings</H>
      <ul className="mt-3 list-disc space-y-2 pl-6">
        <li>Listings are summaries of advertisements published by others. We try to keep them accurate, but titles, eligibility, deadlines and other details can be wrong, out of date or changed by the advertiser.</li>
        <li>Always read the official advertisement and apply through the employer’s own process before the deadline. We are not responsible for missed deadlines, rejected applications or decisions made by employers.</li>
        <li>We never charge you to apply for a job and we never ask for fees on behalf of employers. Be careful with any advertisement that asks you to pay to be hired, and report it to us.</li>
      </ul>

      <H>Your account</H>
      <ul className="mt-3 list-disc space-y-2 pl-6">
        <li>You must be 18 or older and give accurate details, including your country and domicile, so we can show jobs you are eligible for.</li>
        <li>Keep your password private. You are responsible for activity on your account. Tell us at once if you think someone else has used it.</li>
        <li>One account per person. Accounts may not be shared, sold or transferred.</li>
      </ul>

      <H>Free features and Pro</H>
      <ul className="mt-3 list-disc space-y-2 pl-6">
        <li>Browsing jobs, deadlines and saving jobs are free.</li>
        <li>CV matching and the AI tools are part of Pro, a paid subscription. Pro is bought only through Google Play in the JobRadar PK Android app. Once active, it also unlocks on the website when you sign in with the same account.</li>
        <li>The price, billing period and any free trial are shown in Google Play before you buy. Google Play charges you and handles renewals, under the Google Play Terms of Service.</li>
        <li>Subscriptions renew automatically until you cancel. You can cancel at any time in Google Play → Payments &amp; subscriptions → Subscriptions. Pro stays active until the end of the period you have paid for.</li>
        <li>Refunds are handled by Google Play under its refund policy. Deleting your JobRadar PK account does not cancel a Google Play subscription, so cancel it in Google Play first.</li>
        <li>We may change Pro features or prices. Price changes apply from your next renewal, and Google Play will tell you in advance.</li>
      </ul>

      <H>AI tools</H>
      <p className="mt-3">Match scores, fit checks and cover letters are generated automatically, partly with AI. They can be incomplete or wrong. Review anything generated before you use it. It is not career, legal or immigration advice.</p>

      <H>Acceptable use</H>
      <p className="mt-3">You agree not to:</p>
      <ul className="mt-3 list-disc space-y-2 pl-6">
        <li>copy, scrape or resell listings or other content from JobRadar PK in bulk, or use automated tools to access it;</li>
        <li>try to get around Pro, sign-in, rate limits or other security measures, or interfere with the service;</li>
        <li>upload content you have no right to use, or anything unlawful, misleading or harmful;</li>
        <li>use JobRadar PK to post fake jobs, collect other people’s data or commit fraud.</li>
      </ul>
      <p className="mt-3">We may suspend or close accounts that break these terms. If your account is closed for a breach, paid time is not refunded beyond what Google Play’s policies provide.</p>

      <H>Your content</H>
      <p className="mt-3">You keep ownership of your CV and anything else you upload. You allow us to store and process it only to provide the service, as described in the <a className="text-brand underline" href="/privacy">Privacy Policy</a>. You can delete it, or your whole account, at any time. See <a className="text-brand underline" href="/delete-account">how to delete your account</a>.</p>

      <H>Our content</H>
      <p className="mt-3">The JobRadar PK name, design, software and our own text belong to us. Job advertisements belong to their original publishers, and links take you to them.</p>

      <H>Availability and liability</H>
      <ul className="mt-3 list-disc space-y-2 pl-6">
        <li>We aim to keep JobRadar PK running, but it is provided “as is”. It may sometimes be unavailable, and reminders or alerts may be late or not arrive. Do not rely on it as your only reminder for an important deadline.</li>
        <li>As far as the law allows, we are not liable for indirect losses, lost opportunities or lost income arising from your use of the service. Our total liability to you is limited to the amount you paid for Pro in the 3 months before the claim.</li>
        <li>Nothing in these terms limits rights you have under Pakistani law that cannot be excluded.</li>
      </ul>

      <H>Changes to these terms</H>
      <p className="mt-3">We may update these terms. When we make an important change we will update the date above and tell you in the app, on the website or by email. If you keep using JobRadar PK after a change, you accept the new terms.</p>

      <H>Governing law</H>
      <p className="mt-3">These terms are governed by the laws of Pakistan. Disputes go to the courts of Islamabad.</p>

      <H>Contact</H>
      <p className="mt-3">Email <a className="text-brand underline" href="mailto:shahnawaz@sustainablesolution360.com">shahnawaz@sustainablesolution360.com</a> or WhatsApp +92 340 3318127.</p>
    </div>
  );
}
