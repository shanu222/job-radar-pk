/** JobRadar PK mark — the same icon as the Android app. */
export default function Logo({ size = 32, className = '' }) {
  return (
    <svg width={size} height={size} viewBox="0 0 108 108" className={className} aria-hidden="true">
      <defs><linearGradient id="jr-logo-g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stopColor="#1B4A8A" /><stop offset="1" stopColor="#0A1F3D" /></linearGradient></defs>
      <rect width="108" height="108" rx="24" fill="url(#jr-logo-g)" />
      <g transform="translate(53.5 54) scale(1.4) translate(-53.5 -54.5)">
      <path d="M38 70V34A36 36 0 0 1 63.46 44.54Z" fill="#34D399" fillOpacity=".18" />
      <g fill="none" stroke="#fff" strokeWidth="5" strokeLinecap="round">
        <path d="M38 58A12 12 0 0 1 50 70" />
        <path d="M38 46A24 24 0 0 1 62 70" strokeOpacity=".85" />
        <path d="M38 34A36 36 0 0 1 74 70" strokeOpacity=".6" />
      </g>
      <circle cx="38" cy="70" r="5" fill="#fff" />
      <circle cx="55.2" cy="45.4" r="7.5" fill="#34D399" fillOpacity=".28" />
      <circle cx="55.2" cy="45.4" r="4.2" fill="#34D399" />
      </g>
    </svg>
  );
}
