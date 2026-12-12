export default function Logo({ className = "h-8 w-8" }) {
  return (
    <svg viewBox="0 0 48 48" aria-hidden="true" className={className}>
      <rect width="48" height="48" rx="12" fill="#ED7D3A" />
      <path
        d="M17 12h8.6c4.2 0 6.9 2.2 6.9 5.8 0 2.4-1.3 4.1-3.4 4.9 2.8.7 4.4 2.7 4.4 5.5 0 4-3 6.3-7.6 6.3H17V12Zm4.4 3.6v5.5h3.7c2 0 3.1-1 3.1-2.8 0-1.7-1.1-2.7-3.1-2.7h-3.7Zm0 8.9v5.9h4.2c2.2 0 3.4-1.1 3.4-3 0-1.9-1.2-2.9-3.4-2.9h-4.2Z"
        fill="#fff"
      />
    </svg>
  );
}
