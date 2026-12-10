import type { ReactNode } from 'react';
import type { PublicUser } from '../types/forum';
import BadgeStrip from './BadgeStrip';

export type ProfileMetricItem = { label: string; value: number | string; onClick?: () => void };

export default function ProfileOverviewHeader({
  profile,
  metrics,
  identityCard,
  action,
  badges,
}: {
  profile: PublicUser;
  metrics: ProfileMetricItem[];
  identityCard: ReactNode;
  action?: ReactNode;
  badges?: PublicUser['badges'];
}) {
  const avatar = profile.picture || `https://ui-avatars.com/api/?background=555&color=fff&name=${encodeURIComponent(profile.name || 'User')}`;
  return (
    <section className="grid gap-7 border-b border-[#252525] bg-[#100707] px-5 py-8 sm:px-8 lg:grid-cols-[minmax(0,1fr)_minmax(320px,440px)] lg:gap-10 lg:px-10 lg:py-9">
      <div className="flex min-w-0 flex-col justify-between gap-8">
        <div className="flex flex-wrap items-center gap-4 sm:gap-5">
          <img src={avatar} alt="" width={104} height={104} className="h-20 w-20 rounded-full bg-[#888] object-cover sm:h-28 sm:w-28" referrerPolicy="no-referrer" />
          <div className="min-w-0 flex-1">
            <h1 className="m-0 truncate font-sans text-2xl font-bold text-white sm:text-3xl">{profile.name || 'Pengguna'}</h1>
            <p className="m-0 mt-1 truncate font-sans text-lg text-[#bbb]">@{profile.username || 'user'}</p>
            {profile.designation && <p className="m-0 mt-1 truncate font-mono text-[10px] uppercase tracking-widest text-[#777]">{profile.designation}</p>}
          </div>
          {action}
        </div>
        <div className="grid grid-cols-5 gap-1 rounded-2xl bg-[#151515] p-3 sm:gap-2 sm:p-4">
          {metrics.map((metric) => (
            <button key={metric.label} type="button" onClick={metric.onClick} disabled={!metric.onClick} className={`min-w-0 rounded-lg px-1 py-1 text-center font-sans ${metric.onClick ? 'cursor-pointer transition-colors hover:bg-white/10' : 'cursor-default'}`}>
              <span className="m-0 block truncate text-[10px] text-[#aaa] sm:text-sm">{metric.label}</span>
              <span className="m-0 mt-1 block truncate text-sm font-semibold text-white sm:text-base">{metric.value}</span>
            </button>
          ))}
        </div>
        {badges?.length ? <div className="flex flex-wrap gap-2"><BadgeStrip badges={badges} compact /></div> : null}
      </div>
      <div className="min-w-0 border border-[#333] bg-[#0c0c0c] p-2.5 sm:p-3">
        <p className="m-0 mb-2 px-1 font-mono text-[9px] uppercase tracking-[0.35em] text-[#777]">Personnel ID Card</p>
        {identityCard}
      </div>
    </section>
  );
}
