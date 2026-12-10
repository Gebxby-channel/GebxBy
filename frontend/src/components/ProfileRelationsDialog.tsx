import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../lib/api';
import type { PublicUser } from '../types/forum';

export type ProfileRelationTab = 'followers' | 'following';

export default function ProfileRelationsDialog({
  userId,
  viewerUserId,
  initialTab,
  onClose,
}: {
  userId: string;
  viewerUserId?: string;
  initialTab: ProfileRelationTab;
  onClose: () => void;
}) {
  const [tab, setTab] = useState<ProfileRelationTab>(initialTab);
  const [users, setUsers] = useState<PublicUser[]>([]);
  const [loading, setLoading] = useState(true);
  const [failed, setFailed] = useState(false);
  const navigate = useNavigate();

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setFailed(false);
    api.get<PublicUser[]>(`/api/user/${userId}/${tab}`, { signal: controller.signal })
      .then((response) => setUsers(Array.isArray(response.data) ? response.data : []))
      .catch(() => {
        if (!controller.signal.aborted) {
          setUsers([]);
          setFailed(true);
        }
      })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [tab, userId]);

  return (
    <div className="fixed inset-0 z-[80] flex items-center justify-center bg-black/70 p-4" onMouseDown={onClose}>
      <section role="dialog" aria-modal="true" aria-labelledby="profile-relations-title" className="w-full max-w-lg overflow-hidden rounded-2xl border border-[#333] bg-[#111] shadow-2xl" onMouseDown={(event) => event.stopPropagation()}>
        <header className="flex items-center justify-between border-b border-[#292929] px-5 py-4">
          <h2 id="profile-relations-title" className="m-0 text-lg font-bold text-white">Pengguna</h2>
          <button type="button" onClick={onClose} className="rounded-full px-3 py-1.5 text-sm text-[#aaa] hover:bg-white/10 hover:text-white">Tutup</button>
        </header>
        <div className="grid grid-cols-2 border-b border-[#292929]">
          <button type="button" onClick={() => setTab('followers')} className={`min-h-12 border-b-2 text-sm font-semibold ${tab === 'followers' ? 'border-[#ff1744] text-white' : 'border-transparent text-[#888]'}`}>Pengikut</button>
          <button type="button" onClick={() => setTab('following')} className={`min-h-12 border-b-2 text-sm font-semibold ${tab === 'following' ? 'border-[#ff1744] text-white' : 'border-transparent text-[#888]'}`}>Mengikuti</button>
        </div>
        <div className="max-h-[60vh] overflow-y-auto">
          {loading ? <div className="space-y-3 p-5" aria-busy="true"><div className="h-14 animate-pulse rounded-xl bg-[#1b1b1b]" /><div className="h-14 animate-pulse rounded-xl bg-[#1b1b1b]" /></div>
            : failed ? <p className="px-5 py-12 text-center text-sm text-[#aaa]">Daftar pengguna gagal dimuat. Coba lagi.</p>
              : users.length === 0 ? <p className="px-5 py-12 text-center text-sm text-[#888]">Belum ada pengguna di daftar ini.</p>
                : users.map((person) => (
                  <button key={person.userID} type="button" onClick={() => { onClose(); navigate(person.userID === viewerUserId ? '/profile' : `/profile/${person.userID}`); }} className="flex w-full items-center gap-3 px-5 py-3 text-left transition-colors hover:bg-white/5">
                    <img src={person.picture || `https://ui-avatars.com/api/?background=555&color=fff&name=${encodeURIComponent(person.name || 'User')}`} alt="" className="h-11 w-11 rounded-full object-cover" loading="lazy" />
                    <span className="min-w-0"><span className="block truncate text-sm font-semibold text-white">{person.name}</span><span className="block truncate text-xs text-[#888]">@{person.username || 'user'}</span></span>
                  </button>
                ))}
        </div>
      </section>
    </div>
  );
}
