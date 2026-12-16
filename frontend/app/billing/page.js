'use client';
// JobRadar Pro is sold only as a Google Play subscription in the Android app. This page shows the plan status,
// sends people to the app to subscribe, and re-checks the subscription for people who just subscribed.
import { useEffect, useState } from 'react';
import Link from 'next/link';
import { CheckCircle2, Clock, XCircle, RefreshCw, Smartphone, LogIn, BadgeCheck, ExternalLink } from 'lucide-react';
import { api, fmtDate } from '@/lib/api';
import { useAuth } from '@/components/AuthProvider';
import RequireAuth from '@/components/RequireAuth';
import { useToast } from '@/components/Toast';
import GooglePlayButton from '@/components/GooglePlayButton';

const PKG = 'com.sustainablesolution360.jobradar';
const STATUS = {
  pending: [Clock, 'Was waiting for review', 'bg-amber-50 text-amber-800'],
  approved: [CheckCircle2, 'Approved', 'bg-brand-tint text-brand-dark'],
  rejected: [XCircle, 'Not verified', 'bg-danger-tint text-danger'],
};
const METHOD = { easypaisa: 'Easypaisa', jazzcash: 'JazzCash', bank: 'Bank transfer' };

function Billing() {
  const { user, refreshUser, setUser } = useAuth();
  const [plan, setPlan] = useState(null);
  const [payments, setPayments] = useState([]);
  const [checking, setChecking] = useState(false);
  const toast = useToast();

  useEffect(() => {
    api('/api/billing/plan').then(setPlan).catch(() => setPlan({}));
    api('/api/billing/payments').then((d) => setPayments(d.payments)).catch(() => {});
    refreshUser();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function check() {
    setChecking(true);
    try {
      const d = await api('/api/billing/sync', { method: 'POST' });
      setUser(d.user);
      toast.success(d.user.access?.active ? 'JobRadar Pro is active on your account.' : 'No active Google Play subscription found for this account yet.');
    } catch (e) { toast.error(e); } finally { setChecking(false); }
  }

  if (!plan) return <div className="mx-auto max-w-4xl px-4 py-16"><div className="card h-80 animate-pulse" /></div>;
  const a = user.access || {};
  const playUrl = plan.play_store_url || `https://play.google.com/store/apps/details?id=${PKG}`;
  const manageUrl = `https://play.google.com/store/account/subscriptions?package=${PKG}`;
  const until = a.paid_until ? fmtDate(String(a.paid_until).slice(0, 10)) : null;

  if (a.subscriptions === false) return (
    <div className="mx-auto max-w-2xl px-4 py-16 text-center sm:px-6">
      <h1 className="font-display text-3xl font-bold">Everything is free right now</h1>
      <p className="mt-3 text-ink-soft">CV matching, AI tools, deadlines and reminders are free for every account. Get the Android app for reminders on your phone.</p>
      <div className="mt-6 flex justify-center"><GooglePlayButton href={playUrl} /></div>
      <Link href="/matches" className="btn-ghost mt-4 inline-flex">Go to my matches</Link>
    </div>
  );

  return (
    <div className="mx-auto max-w-4xl px-4 py-10 sm:px-6">
      <h1 className="font-display text-3xl font-bold">JobRadar Pro</h1>
      <div className="mt-4 mb-8 flex flex-wrap items-center gap-3">
        {a.active
          ? <span className="chip bg-brand-tint px-3 py-1.5 text-sm text-brand-dark"><BadgeCheck size={15} />
              {a.reason === 'play' ? (a.will_renew === false ? `Pro active until ${until} (won’t renew)` : `Pro active · renews ${until}`)
                : a.reason === 'paid' ? `Pro active until ${until}`
                : a.reason === 'free_for_all' ? 'CV matching is free for everyone right now'
                : a.reason === 'admin' ? 'Admin, full access' : 'You have free Pro access'}
            </span>
          : <span className="chip bg-paper px-3 py-1.5 text-sm text-ink-soft">{a.reason === 'expired' ? 'Your Pro subscription has ended' : 'Free plan. CV matching needs Pro.'}</span>}
        {a.active && <Link href="/matches" className="text-sm font-semibold text-brand">Go to my matches</Link>}
      </div>

      {a.active && a.reason === 'play' && (
        <section className="card mb-8 flex flex-wrap items-center gap-4 p-6">
          <div className="min-w-0 flex-1">
            <h2 className="font-display text-lg font-bold">Your subscription is managed by Google Play</h2>
            <p className="mt-1 text-sm text-ink-soft">Change or cancel it from the Google account you subscribed with. Pro stays active until the end of the period you paid for.</p>
          </div>
          <a href={manageUrl} target="_blank" rel="noopener noreferrer" className="btn-ghost">Manage on Google Play <ExternalLink size={15} /></a>
        </section>
      )}

      {!a.active && (
        <section className="card overflow-hidden">
          <div className="p-6 sm:p-8">
            <p className="text-sm font-semibold text-brand">Subscribe in the Android app</p>
            <h2 className="mt-1 font-display text-2xl font-bold">Get Pro on your phone — it unlocks here too</h2>
            <p className="mt-2 max-w-2xl text-ink-soft">JobRadar Pro is a Google Play subscription. Buy it once in the JobRadar PK app and it works on this website with the same account. You can cancel any time in Google Play.</p>
            <ol className="mt-6 grid gap-4 sm:grid-cols-3">
              {[
                [Smartphone, 'Install the app', 'Get JobRadar PK from Google Play on your Android phone.'],
                [LogIn, 'Sign in', <>Use this same account: <b className="break-all">{user.email}</b></>],
                [BadgeCheck, 'Subscribe', 'Profile → JobRadar Pro → Subscribe. Pay with any Google Play payment method.'],
              ].map(([Icon, t, d], i) => (
                <li key={t} className="rounded-[10px] bg-paper p-4">
                  <span className="flex items-center gap-2 text-sm font-semibold"><span className="grid h-6 w-6 place-items-center rounded-full bg-brand text-xs text-white">{i + 1}</span><Icon size={16} className="text-ink-soft" />{t}</span>
                  <p className="mt-2 text-sm text-ink-soft">{d}</p>
                </li>
              ))}
            </ol>
            <div className="mt-7 flex flex-wrap items-center gap-3">
              <GooglePlayButton href={playUrl} />
              <button onClick={check} disabled={checking} className="btn-ghost h-12">
                <RefreshCw size={16} className={checking ? 'animate-spin' : ''} />{checking ? 'Checking…' : 'I’ve subscribed — check again'}
              </button>
            </div>
            <p className="mt-4 text-xs text-ink-soft">Payment methods available in Google Play in Pakistan include debit/credit cards, mobile carrier billing and Google Play balance, depending on your phone and network.</p>
          </div>
        </section>
      )}

      {payments.length > 0 && (
        <section className="mt-10">
          <h2 className="mb-1 font-display text-lg font-bold">Earlier payments</h2>
          <p className="mb-3 text-sm text-ink-soft">Payments by Easypaisa, JazzCash and bank are no longer accepted. Days already granted stay on your account.</p>
          <div className="card divide-y divide-line">
            {payments.map((p) => {
              const [Icon, label, cls] = STATUS[p.status] || STATUS.pending;
              return (
                <div key={p.id} className="flex flex-wrap items-center gap-3 p-4 text-sm">
                  <span className={`chip ${cls}`}><Icon size={13} />{label}</span>
                  <span className="font-medium">{METHOD[p.method] || p.method}, Rs {Number(p.amount || 0).toLocaleString()}</span>
                  <span className="ml-auto text-ink-soft">{fmtDate(p.created_at.slice(0, 10))}</span>
                  {p.status === 'approved' && p.days_granted && <p className="w-full text-ink-soft">{p.days_granted} days added</p>}
                </div>
              );
            })}
          </div>
        </section>
      )}
    </div>
  );
}

export default function BillingPage() { return <RequireAuth title="Sign in to see your plan"><Billing /></RequireAuth>; }
