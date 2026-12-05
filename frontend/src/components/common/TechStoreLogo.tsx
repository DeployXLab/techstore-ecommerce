import { Link } from 'react-router-dom';

interface TechStoreLogoProps {
  variant?: 'dark' | 'light';
  to?: string;
}

export function TechStoreLogo({ variant = 'dark', to = '/' }: TechStoreLogoProps) {
  const textColor = variant === 'light' ? 'text-white' : 'text-slate-900';
  const subColor = variant === 'light' ? 'text-blue-200' : 'text-slate-500';

  return (
    <Link to={to} className="inline-flex items-center gap-2.5 group shrink-0">
      <div className="w-10 h-10 rounded-xl bg-blue-600 flex items-center justify-center shadow-sm shadow-blue-600/20 group-hover:bg-blue-700 transition-colors">
        <svg
          width="22"
          height="22"
          viewBox="0 0 24 24"
          fill="none"
          xmlns="http://www.w3.org/2000/svg"
          aria-hidden="true"
        >
          <path
            d="M4 6.5C4 5.11929 5.11929 4 6.5 4H17.5C18.8807 4 20 5.11929 20 6.5V13.5C20 14.8807 18.8807 16 17.5 16H6.5C5.11929 16 4 14.8807 4 13.5V6.5Z"
            stroke="white"
            strokeWidth="2"
          />
          <path d="M9 20H15" stroke="white" strokeWidth="2" strokeLinecap="round" />
          <path d="M12 16V20" stroke="white" strokeWidth="2" strokeLinecap="round" />
          <path d="M9.5 8.5L11.5 10.5L15 7.5" stroke="#93C5FD" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
      </div>
      <div className="leading-tight">
        <span className={`text-xl font-extrabold tracking-tight ${textColor}`}>
          Tech<span className="text-blue-600">Store</span>
        </span>
        <span className={`block text-[10px] font-semibold uppercase tracking-widest ${subColor}`}>
          Sri Lanka
        </span>
      </div>
    </Link>
  );
}
