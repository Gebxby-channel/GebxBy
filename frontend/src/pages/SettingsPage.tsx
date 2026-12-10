import { Music, Palette, ScrollText } from 'lucide-react';
import { MUSIC_TRACKS } from '../utils/musicLibrary';
import type { ThemeMode } from '../types/forum';

interface SettingsPageProps {
    theme: ThemeMode;
    musicEnabled: boolean;
    musicTrackId: string;
    onThemeChange: (theme: ThemeMode) => void;
    onMusicEnabledChange: (enabled: boolean) => void;
    onMusicTrackChange: (trackId: string) => void;
}

export default function SettingsPage({
    theme,
    musicEnabled,
    musicTrackId,
    onThemeChange,
    onMusicEnabledChange,
    onMusicTrackChange,
}: SettingsPageProps) {
    return (
        <div className="space-y-8">
            <header className="border-l-4 border-[#ff1744] pl-6">
                <h1 className="font-mono text-3xl font-black uppercase tracking-widest text-white">Settings</h1>
                <p className="mt-1 font-mono text-xs uppercase tracking-tight text-[#666]">Policy // theme protocol // music channel</p>
            </header>

            <section className="border border-[#2a2a2a] bg-[#151515] p-5">
                <div className="mb-4 flex items-center gap-3 border-b border-[#2a2a2a] pb-3">
                    <ScrollText size={18} className="text-[#ff1744]" />
                    <h2 className="m-0 font-mono text-sm font-black uppercase tracking-widest text-white">Policy</h2>
                </div>
                <div className="space-y-3 font-sans text-sm leading-7 text-[#aaa]">
                    <p className="m-0">1. Gunakan forum untuk diskusi tulisan, teori, utas, dan arsip komunitas dengan tetap menghormati pengguna lain.</p>
                    <p className="m-0">2. Admin dan moderator dapat menghapus konten, komentar, memberi suspend sementara, dan mengirim pesan jika ada pelanggaran.</p>
                    <p className="m-0">3. Guest boleh membaca dan melihat kategori. Aksi menulis, vote, komentar, dan personalisasi memerlukan login.</p>
                    <p className="m-0">4. Konten yang diunggah harus sesuai dengan tema forum. Admin berhak menolak atau menghapus konten yang tidak relevan.</p>
                    <p className="m-0">5. Dilarang memposting konten yang mengandung SARA, pornografi, kekerasan, atau pelanggaran hak cipta. Pelanggaran akan ditindak tegas.</p>
                    <p className="m-0">6. Forum ini bebas biaya dan tidak untuk tujuan komersial. Dilarang mempromosikan produk, jasa, atau konten berbayar tanpa izin.</p>
                    <p className="m-0">7. Pengguna bertanggung jawab atas keamanan akun masing-masing. Forum tidak bertanggung jawab atas kerugian akibat kebocoran atau penyalahgunaan akun.</p>
                    <p className="m-0">8. Dengan menggunakan forum ini, pengguna dianggap telah membaca, memahami, dan menyetujui semua ketentuan di atas.</p>
                </div>
            </section>

            <section className="border border-[#2a2a2a] bg-[#151515] p-5">
                <div className="mb-4 flex items-center gap-3 border-b border-[#2a2a2a] pb-3">
                    <Palette size={18} className="text-[#ff1744]" />
                    <h2 className="m-0 font-mono text-sm font-black uppercase tracking-widest text-white">Theme Color</h2>
                </div>
                <div className="flex flex-wrap gap-3">
                    <ThemeButton active={theme === 'dark'} label="Black Default" onClick={() => onThemeChange('dark')} />
                    <ThemeButton active={theme === 'light'} label="White" onClick={() => onThemeChange('light')} />
                    <ThemeButton active={theme === 're4'} label="RE4" onClick={() => onThemeChange('re4')} />
                </div>
                {theme === 're4' && (
                    <div className="mt-4 flex flex-wrap gap-2" aria-label="Palet warna RE4">
                        {[
                            ['Latar', '#1D1E21'],
                            ['Kartu', '#3F4043'],
                            ['Panel', '#6F5C47'],
                            ['Tombol', '#D4B88A'],
                            ['Aksen', '#A19791'],
                            ['Tautan', '#4199DA'],
                            ['Latar kedua', '#3F3929'],
                            ['Aksen kedua', '#432720'],
                        ].map(([label, color]) => (
                            <span key={label} title={label + ': ' + color} className="h-6 w-6 border border-white/30" style={{ backgroundColor: color }} />
                        ))}
                    </div>
                )}
                <p className="mt-3 font-mono text-[9px] uppercase tracking-widest text-[#555]">
                   jika tak suka dengan kegelapan, ganti ke tema cahaya. Atau tetap di default untuk pengalaman yang lebih atmosferik dan nyaman di mata saat menulis dalam waktu lama.
                </p>
            </section>

            <section className="border border-[#2a2a2a] bg-[#151515] p-5">
                <div className="mb-4 flex items-center gap-3 border-b border-[#2a2a2a] pb-3">
                    <Music size={18} className="text-[#ff1744]" />
                    <h2 className="m-0 font-mono text-sm font-black uppercase tracking-widest text-white">Music</h2>
                </div>
                <div className="flex flex-col gap-3 md:flex-row md:items-center">
                    <label className="flex h-11 cursor-pointer items-center gap-3 border border-[#333] px-4 font-mono text-[10px] font-black uppercase tracking-widest text-[#aaa]">
                        <input
                            id="settings-music-enabled"
                            name="musicEnabled"
                            aria-label="Toggle background music"
                            type="checkbox"
                            checked={musicEnabled}
                            onChange={(event) => onMusicEnabledChange(event.target.checked)}
                            className="h-4 w-4 accent-[#ff1744]"
                        />
                        Music {musicEnabled ? 'On' : 'Off'}
                    </label>
                    <select
                        id="settings-music-track"
                        name="musicTrack"
                        aria-label="Music track"
                        value={musicTrackId}
                        onChange={(event) => onMusicTrackChange(event.target.value)}
                        disabled={MUSIC_TRACKS.length === 0}
                        className="h-11 min-w-[260px] border border-[#333] bg-[#101010] px-3 font-mono text-xs text-white outline-none focus:border-[#ff1744] disabled:opacity-45"
                    >
                        {MUSIC_TRACKS.length === 0 ? (
                            <option value="">No music files found</option>
                        ) : (
                            MUSIC_TRACKS.map(track => (
                                <option key={track.id} value={track.id}>{track.title}</option>
                            ))
                        )}
                    </select>
                </div>
                <p className="mt-3 font-mono text-[9px] uppercase tracking-widest text-[#555]">
                   buat suasana menulis jadi atmosferik dengan musik latar. Pilih track favoritmu atau matikan jika ingin fokus dalam keheningan.
                </p>
            </section>
        </div>
    );
}

function ThemeButton({ active, label, onClick }: { active: boolean; label: string; onClick: () => void }) {
    return (
        <button
            type="button"
            onClick={onClick}
            className={`h-11 border px-5 font-mono text-[10px] font-black uppercase tracking-widest transition-all ${
                active
                    ? 'border-[#ff1744] bg-[#ff1744] text-white'
                    : 'border-[#333] text-[#777] hover:border-[#ff1744] hover:text-white'
            }`}
        >
            {label}
        </button>
    );
}
