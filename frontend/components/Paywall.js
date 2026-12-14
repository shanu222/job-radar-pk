'use client';
import Link from 'next/link';
import { useEffect, useState } from 'react';
import { FileText, BellRing, Wand2, Check, ListFilter } from 'lucide-react';
import { api } from '@/lib/api';
import GooglePlayButton from './GooglePlayButton';

export default function Paywall({ reason }) {
  const [plan, setPlan] = useState(null);
  useEffect(() => { api('/api/billing/plan', { auth: false }).then(setPlan).catch(() => {}); }, []);
  const expired = reason === 'expired';
  return (
    <div className="mx-auto max-w-3xl px-4 py-14">
      <div className="card overflow-hidden">
        <div className="p-8 sm:p-10">
          <p className="mb-2 text-sm font-semibold text-brand">JobRadar Pro</p>
          <h1 className="font-display text-3xl font-bold leading-tight">{expired ? 'Your plan has ended. Renew to keep matching.' : 'Let your CV find the jobs for you'}</h1>
          <p className="mt-3 text-ink-soft">Browsing jobs, deadlines and saving jobs stay free. CV matching and AI tools are part of Pro.</p>
          <ul className="mt-6 grid gap-3 text-sm sm:grid-cols-2">
            {[
              [FileText, 'Upload your CV and we read your skills, titles and experience'],
              [ListFilter, 'Every job scored against your CV, including results from LinkedIn and Indeed'],
              [Wand2, 'AI fit analysis and cover letters for any job'],
              [BellRing, 'Daily email when matching jobs are about to close'],
            ].map(([Icon, t]) => <li key={t} className="flex gap-2.5"><Icon size={18} className="mt-0.5 shrink-0 text-ink-soft" />{t}</li>)}
          </ul>
          <div className="mt-8 flex flex-wrap items-center gap-3">
            <GooglePlayButton href={plan?.play_store_url || 'https://play.google.com/store/apps/details?id=com.sustainablesolution360.jobradar'} />
            <Link href="/billing" className="btn-ghost h-12">How it works</Link>
          </div>
          <p className="mt-3 flex items-center gap-1.5 text-xs text-ink-soft"><Check size={14} /> Subscribe in the JobRadar PK Android app with this account — Pro unlocks here automatically.</p>
        </div>
      </div>
    </div>
  );
}
