export const metadata = { title: 'Delete your account | JobRadar PK' };

export default function DeleteAccount() {
  return (
    <div className="mx-auto max-w-3xl px-4 py-10 leading-relaxed sm:px-6">
      <h1 className="font-display text-3xl font-bold">Delete your JobRadar PK account</h1>
      <p className="mt-4">You can permanently delete your account and all of its data at any time.</p>
      <h2 className="mt-8 text-xl font-bold">In the Android app</h2>
      <ol className="mt-3 list-decimal space-y-2 pl-6">
        <li>Open JobRadar PK and go to <b>Profile → Password &amp; account</b>.</li>
        <li>Tap <b>Delete my account</b>, then <b>Email me a code</b>.</li>
        <li>Enter the 6-digit code from the email and tap <b>Delete forever</b>.</li>
      </ol>
      <h2 className="mt-8 text-xl font-bold">On the website</h2>
      <p className="mt-3">Sign in, open <a className="text-brand underline" href="/profile">Profile</a>, and use <b>Delete account</b>.</p>
      <h2 className="mt-8 text-xl font-bold">Can’t sign in?</h2>
      <p className="mt-3">Email <a className="text-brand underline" href="mailto:shahnawaz@sustainablesolution360.com?subject=Delete%20my%20JobRadar%20PK%20account">shahnawaz@sustainablesolution360.com</a> from the address on your account and we will delete it within 7 days.</p>
      <h2 className="mt-8 text-xl font-bold">What is deleted</h2>
      <p className="mt-3">Your profile, CV text and extracted skills, saved jobs and tracker, AI results, and verification codes are deleted immediately. Payment records linked to your account are deleted too, except where we must keep a transaction record for accounting.</p>
    </div>
  );
}
