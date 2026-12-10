import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Edit2, ImagePlus } from 'lucide-react';
import api, { cachedGet, invalidateApiCache, isRequestCanceled } from '../lib/api';
import type { ContentItem, CurrentUser, FeedPayload, UserRelationsPreviewPayload } from '../types/forum';
import type { ProfileCardItem } from '../types/forum';
import ContentCard from '../components/ContentCard';
import ProfileCardRenderer from '../components/ProfileCardRenderer';
import ProfileOverviewHeader from '../components/ProfileOverviewHeader';
import ProfileRelationsDialog, { type ProfileRelationTab } from '../components/ProfileRelationsDialog';
import { useFeedback } from '../components/feedback';
import { Modal, Button as UiButton } from '../components/ui';
import logo from '../assets/S.T.A.R.S._logo.webp';

type ProfileStats = { writings: number; drafts: number; up: number; comments: number; views: number };

export default function ProfilePage({ user, setUser }: { user: CurrentUser; setUser: (user: CurrentUser) => void }) {
  const feedback = useFeedback();
  const navigate = useNavigate();
  const [items, setItems] = useState<ContentItem[]>([]);
  const [page, setPage] = useState(0);
  const [hasMore, setHasMore] = useState(false);
  const [loading, setLoading] = useState(true);
  const [stats, setStats] = useState<ProfileStats>({ writings: 0, drafts: 0, up: 0, comments: 0, views: 0 });
  const [followerCount, setFollowerCount] = useState(0);
  const [followingCount, setFollowingCount] = useState(user.followingUserIds?.length ?? 0);
  const [editOpen, setEditOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [name, setName] = useState(user.name || '');
  const [username, setUsername] = useState(user.username || '');
  const [picture, setPicture] = useState(user.picture || '');
  const [relationsTab, setRelationsTab] = useState<ProfileRelationTab | null>(null);
  const [profileCards, setProfileCards] = useState<ProfileCardItem[]>([]);
  const [cardId, setCardId] = useState(user.activeProfileCard?.id || 'DEFAULT:STARS');
  const [cardName, setCardName] = useState(user.activeProfileCard?.displayName || user.name || '');
  const [cardPhoto, setCardPhoto] = useState(user.activeProfileCard?.displayPhoto || user.picture || '');
  const [cardLoading, setCardLoading] = useState(false);
  const [cardSaving, setCardSaving] = useState(false);
  const [cardEditorOpen, setCardEditorOpen] = useState(false);

  const loadPosts = useCallback(async (nextPage = 0, force = false, signal?: AbortSignal) => {
    setLoading(true);
    try {
      const response = await cachedGet<FeedPayload>(`/content/by-user/${user.userID}/page`, {
        signal,
        params: { page: nextPage, limit: 3, sort: 'newest', includeDrafts: false },
      }, { scope: user.userID, ttlMs: 30_000, force });
      const published = response.items.filter((item) => item.status !== 'DRAFT');
      setItems((current) => nextPage === 0
        ? published
        : [...current, ...published.filter((item) => !current.some((existing) => existing.idContent === item.idContent))]);
      setPage(response.page);
      setHasMore(response.hasMore);
    } finally {
      setLoading(false);
    }
  }, [user.userID]);

  const loadOverview = useCallback(async (signal?: AbortSignal) => {
    const [summary, relations] = await Promise.all([
      cachedGet<ProfileStats>('/content/my/profile-stats', { signal }, { scope: user.userID, ttlMs: 60_000 }),
      cachedGet<UserRelationsPreviewPayload>(`/api/user/${user.userID}/relations-preview`, { signal }, { scope: user.userID, ttlMs: 60_000 }),
    ]);
    setStats(summary);
    setFollowerCount(relations.followerCount ?? relations.followers?.length ?? 0);
    setFollowingCount(relations.followingCount ?? relations.following?.length ?? user.followingUserIds?.length ?? 0);
  }, [user.followingUserIds, user.userID]);

  useEffect(() => {
    const controller = new AbortController();
    void loadPosts(0, false, controller.signal).catch((error) => {
      if (!isRequestCanceled(error)) feedback.toast('Tulisan profil gagal dimuat.', 'error');
    });
    void loadOverview(controller.signal).catch((error) => {
      if (!isRequestCanceled(error)) feedback.toast('Ringkasan profil gagal dimuat.', 'error');
    });
    return () => controller.abort();
  }, [feedback, loadOverview, loadPosts]);

  useEffect(() => {
    setName(user.name || '');
    setUsername(user.username || '');
    setPicture(user.picture || '');
    setFollowingCount(user.followingUserIds?.length ?? 0);
  }, [user]);

  const saveProfile = async () => {
    setSaving(true);
    try {
      const response = await api.put<CurrentUser>('/api/user/update', {
        name: name.trim(),
        username: username.trim().replace(/^@/, ''),
        picture,
      });
      setUser(response.data);
      setName(response.data.name || '');
      setUsername(response.data.username || '');
      setPicture(response.data.picture || '');
      invalidateApiCache(`/api/user/${user.userID}`);
      invalidateApiCache(`/api/user/${user.username}`);
      invalidateApiCache(`/content/by-user/${user.userID}`);
      invalidateApiCache('/content/my/profile-stats');
      setEditOpen(false);
      feedback.toast('Profil berhasil diperbarui.', 'success');
    } catch (error) {
      const message = getErrorMessage(error);
      feedback.toast(message, 'error');
    } finally {
      setSaving(false);
    }
  };

  const selectPhoto = (file?: File) => {
    if (!file) return;
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
      feedback.toast('Gunakan gambar JPG, PNG, atau WebP.', 'error');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => setPicture(String(reader.result || ''));
    reader.readAsDataURL(file);
  };

  const selectCardPhoto = (file?: File) => {
    if (!file) return;
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
      feedback.toast('Gunakan gambar JPG, PNG, atau WebP.', 'error');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => setCardPhoto(String(reader.result || ''));
    reader.readAsDataURL(file);
  };

  const loadProfileCards = async () => {
    setCardLoading(true);
    try {
      const response = await api.get<ProfileCardItem[]>('/api/profile-cards/mine');
      const cards = Array.isArray(response.data) ? response.data : [];
      setProfileCards(cards);
      const activeId = user.activeProfileCard?.id || 'DEFAULT:STARS';
      setCardId(activeId);
      const active = cards.find((card) => card.id === activeId) ?? user.activeProfileCard;
      setCardName(active?.displayName || user.name || '');
      setCardPhoto(active?.displayPhoto || user.picture || '');
    } catch {
      feedback.toast('Daftar kartu profil gagal dimuat.', 'error');
    } finally {
      setCardLoading(false);
    }
  };

  const saveCard = async () => {
    setCardSaving(true);
    try {
      if (cardId !== 'DEFAULT:STARS') {
        await api.put(`/api/profile-cards/${cardId}/customize`, {
          displayName: cardName.trim(),
          displayPhoto: cardPhoto,
        });
      }
      const response = await api.put<CurrentUser>('/api/profile-cards/active', { cardId });
      setUser(response.data);
      const refreshed = await api.get<ProfileCardItem[]>('/api/profile-cards/mine');
      setProfileCards(Array.isArray(refreshed.data) ? refreshed.data : []);
      feedback.toast('Kartu profil berhasil diperbarui.', 'success');
    } catch (error) {
      feedback.toast(getErrorMessage(error), 'error');
    } finally {
      setCardSaving(false);
    }
  };

  const activeCard = user.activeProfileCard;
  const identityCard = activeCard?.custom && activeCard.backgroundImage
    ? <ProfileCardRenderer user={user} card={activeCard} />
    : <DefaultIdentityCard user={user} />;

  return (
    <main className="min-h-screen bg-black font-sans text-white">
      <div className="mx-auto max-w-[1450px] overflow-hidden border-x border-[#222]">
        <ProfileOverviewHeader
          profile={user}
          identityCard={identityCard}
          badges={user.badges}
          metrics={[
            { label: 'Following', value: followingCount, onClick: () => setRelationsTab('following') },
            { label: 'Followers', value: followerCount, onClick: () => setRelationsTab('followers') },
            { label: 'Writings', value: stats.writings },
            { label: 'Views', value: stats.views },
            { label: 'Badges', value: user.badges?.length ?? 0 },
          ]}
          action={(
            <button type="button" onClick={() => setEditOpen(true)} className="inline-flex h-11 items-center gap-2 rounded-xl bg-[#ff1744] px-4 font-sans text-sm font-semibold text-white shadow-[3px_3px_0_#555] transition hover:bg-white hover:text-[#ff1744]">
              <Edit2 size={16} /> Edit Profil
            </button>
          )}
        />

        <section className="mx-auto max-w-[1050px] px-3 py-6 sm:px-6">
          <div className="mb-4 flex items-center justify-between border-b border-[#222] pb-3">
            <h2 className="m-0 text-lg font-bold">Tulisan</h2>
            <button type="button" onClick={() => navigate('/write')} className="text-sm font-semibold text-[#ff1744] hover:underline">Tulis</button>
          </div>
          {items.map((item) => <ContentCard key={item.idContent} art={item} user={user} />)}
          {loading && items.length === 0 && <div className="space-y-3 py-8" aria-label="Memuat tulisan"><div className="h-24 animate-pulse rounded-2xl bg-[#151515]" /><div className="h-24 animate-pulse rounded-2xl bg-[#151515]" /></div>}
          {!loading && items.length === 0 && <p className="border-b border-[#222] py-14 text-center text-sm text-[#777]">Belum ada tulisan yang diterbitkan.</p>}
          {hasMore && <button type="button" disabled={loading} onClick={() => void loadPosts(page + 1)} className="mx-auto mt-5 block rounded-full border border-[#333] px-6 py-3 text-sm text-[#bbb] hover:border-[#ff1744] hover:text-white disabled:opacity-50">{loading ? 'Memuat…' : 'Muat 3 tulisan lagi'}</button>}
        </section>
      </div>

      {editOpen && (
        <Modal
          title="Edit profil"
          description="Perbarui nama, nama pengguna, dan foto profil."
          onClose={() => setEditOpen(false)}
          footer={<><UiButton onClick={() => setEditOpen(false)} disabled={saving}>Batal</UiButton><UiButton onClick={() => void saveProfile()} disabled={saving || !name.trim() || !username.trim()} variant="danger">{saving ? 'Menyimpan…' : 'Simpan'}</UiButton></>}
        >
          <div className="space-y-4">
            <label className="block text-sm text-[#aaa]">Nama pengguna
              <input value={name} onChange={(event) => setName(event.target.value)} maxLength={80} className="mt-2 h-11 w-full rounded-lg border border-[#333] bg-[#101010] px-3 text-white outline-none focus:border-[#ff1744]" />
            </label>
            <label className="block text-sm text-[#aaa]">@nama pengguna
              <div className="mt-2 flex h-11 items-center rounded-lg border border-[#333] bg-[#101010] px-3 focus-within:border-[#ff1744]"><span className="text-[#777]">@</span><input value={username} onChange={(event) => setUsername(event.target.value.replace(/^@/, ''))} maxLength={24} autoCapitalize="none" className="h-full min-w-0 flex-1 bg-transparent pl-1 text-white outline-none" /></div>
              <span className="mt-1 block text-xs text-[#777]">3–24 karakter: huruf, angka, titik, atau garis bawah.</span>
            </label>
            <div className="flex items-center gap-3">
              <img src={picture || avatarFor(name)} alt="" className="h-14 w-14 rounded-full object-cover" />
              <label className="inline-flex cursor-pointer items-center gap-2 rounded-full border border-[#333] px-4 py-2 text-sm text-[#bbb] hover:border-[#ff1744] hover:text-white"><ImagePlus size={16} /> Ganti foto<input type="file" accept="image/jpeg,image/png,image/webp" className="sr-only" onChange={(event) => { selectPhoto(event.target.files?.[0]); event.currentTarget.value = ''; }} /></label>
            </div>
            <section className="border-t border-[#333] pt-4">
              <div className="mb-3 flex items-center justify-between gap-3">
                <div><h3 className="m-0 text-sm font-semibold text-white">Kartu profil</h3><p className="m-0 mt-1 text-xs text-[#888]">Pilih kartu dan sesuaikan nama/foto yang tercetak.</p></div>
                <button type="button" onClick={() => { setCardEditorOpen((open) => !open); if (!cardEditorOpen) void loadProfileCards(); }} className="rounded-full border border-[#333] px-3 py-2 text-xs font-semibold text-[#bbb] hover:border-[#ff1744] hover:text-white">{cardEditorOpen ? 'Tutup' : 'Edit kartu'}</button>
              </div>
              {cardEditorOpen && <div className="space-y-3 rounded-xl bg-[#151515] p-3">
                {cardLoading ? <p className="m-0 text-sm text-[#999]">Memuat kartu…</p> : <>
                  <label className="block text-xs text-[#aaa]">Kartu aktif
                    <select value={cardId} onChange={(event) => { const nextId = event.target.value; setCardId(nextId); const selected = profileCards.find((card) => card.id === nextId); setCardName(selected?.displayName || user.name || ''); setCardPhoto(selected?.displayPhoto || user.picture || ''); }} className="mt-1 h-10 w-full rounded-lg border border-[#333] bg-[#101010] px-3 text-sm text-white">
                      {profileCards.map((card) => <option key={card.id} value={card.id}>{card.name}{card.id === 'DEFAULT:STARS' ? ' (default)' : ''}</option>)}
                    </select>
                  </label>
                  {cardId !== 'DEFAULT:STARS' && <>
                    <label className="block text-xs text-[#aaa]">Nama pada kartu<input value={cardName} onChange={(event) => setCardName(event.target.value)} maxLength={80} className="mt-1 h-10 w-full rounded-lg border border-[#333] bg-[#101010] px-3 text-sm text-white" /></label>
                    <div className="flex flex-wrap items-center gap-2"><button type="button" onClick={() => setCardPhoto(picture || user.picture || '')} className="rounded-full border border-[#333] px-3 py-2 text-xs text-[#bbb] hover:border-[#ff1744]">Gunakan foto profil</button><label className="cursor-pointer rounded-full border border-[#333] px-3 py-2 text-xs text-[#bbb] hover:border-[#ff1744]">Pilih foto kartu<input type="file" accept="image/jpeg,image/png,image/webp" className="sr-only" onChange={(event) => { selectCardPhoto(event.target.files?.[0]); event.currentTarget.value = ''; }} /></label></div>
                    {profileCards.find((card) => card.id === cardId)?.backgroundImage && <ProfileCardRenderer user={{ ...user, name, picture }} card={{ ...profileCards.find((card) => card.id === cardId)!, displayName: cardName, displayPhoto: cardPhoto }} />}
                  </>}
                  <button type="button" onClick={() => void saveCard()} disabled={cardSaving} className="rounded-full bg-[#ff1744] px-4 py-2 text-sm font-semibold text-white disabled:opacity-50">{cardSaving ? 'Menyimpan…' : 'Simpan kartu'}</button>
                </>}
              </div>}
            </section>
          </div>
        </Modal>
      )}
      {relationsTab && <ProfileRelationsDialog userId={user.userID} viewerUserId={user.userID} initialTab={relationsTab} onClose={() => setRelationsTab(null)} />}
    </main>
  );
}

function DefaultIdentityCard({ user }: { user: CurrentUser }) {
  return (
    <div className="flex aspect-[1.65/1] w-full overflow-hidden rounded-lg border border-[#ddd] bg-white text-[#1a3a63]">
      <div className="flex w-[27%] flex-col items-center justify-center bg-[#1a3a63] p-2 text-center text-white">
        <img src={logo} alt="" className="w-[70%] object-contain" />
        <span className="mt-2 text-[6px] font-bold uppercase leading-tight sm:text-[8px]">Special Tactics and Rescue Service</span>
      </div>
      <div className="flex min-w-0 flex-1 flex-col justify-between p-3 sm:p-5">
        <div><p className="m-0 text-lg font-black leading-none sm:text-3xl">FBI</p><p className="m-0 mt-1 text-[7px] font-bold sm:text-[10px]">CENTRAL ARCHIVE DEPARTMENT</p></div>
        <div className="flex min-w-0 items-end gap-3">
          <img src={user.picture || avatarFor(user.name)} alt="" className="h-14 w-12 flex-shrink-0 object-cover sm:h-20 sm:w-16" />
          <div className="min-w-0"><p className="m-0 truncate text-xs font-black uppercase sm:text-base">{user.name}</p><p className="m-0 truncate text-[8px] font-bold sm:text-xs">@{user.username}</p><p className="m-0 mt-1 text-[7px] uppercase text-[#59708e] sm:text-[9px]">Authorized Member</p></div>
        </div>
      </div>
    </div>
  );
}

function avatarFor(name?: string) {
  return `https://ui-avatars.com/api/?background=555&color=fff&name=${encodeURIComponent(name || 'User')}`;
}

function getErrorMessage(error: unknown) {
  if (typeof error === 'object' && error !== null && 'response' in error) {
    const response = (error as { response?: { data?: unknown } }).response;
    const data = response?.data;
    if (typeof data === 'string' && data.trim()) return data;
    if (typeof data === 'object' && data !== null && 'message' in data) {
      const message = (data as { message?: unknown }).message;
      if (typeof message === 'string' && message.trim()) return message;
    }
  }
  return 'Gagal menyimpan profil. Periksa apakah @nama pengguna tersedia.';
}
