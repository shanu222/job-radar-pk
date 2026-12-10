// Official-style "Get it on Google Play" link to the JobRadar PK Android app.
export default function GooglePlayButton({ href, className = '' }) {
  return (
    <a href={href} target="_blank" rel="noopener noreferrer"
      className={`inline-flex h-12 items-center gap-3 rounded-[10px] bg-ink px-5 text-white hover:opacity-90 ${className}`}>
      <svg viewBox="0 0 24 24" width="22" height="22" aria-hidden="true"><path fill="#34A853" d="M3.6 1.8 13.4 12 3.6 22.2c-.4-.2-.6-.6-.6-1.1V2.9c0-.5.2-.9.6-1.1z"/><path fill="#FBBC04" d="m16.6 8.8-3.2 3.2 3.2 3.2 3.7-2.1c1-.6 1-1.6 0-2.2z"/><path fill="#4285F4" d="M3.6 1.8c.3-.2.8-.2 1.3.1l11.7 6.9-3.2 3.2z"/><path fill="#EA4335" d="m13.4 12 3.2 3.2-11.7 6.9c-.5.3-1 .3-1.3.1z"/></svg>
      <span className="text-left leading-tight"><span className="block text-[11px] opacity-80">GET IT ON</span><span className="block text-base font-semibold">Google Play</span></span>
    </a>
  );
}
