import React, { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { UserRound } from 'lucide-react'
import { STATUS_DOT, doing } from './FriendStatus'
import { useFriends } from '../../hooks/useFriends'
import { AvatarFrame, ProfileEffect } from './AvatarFrame'
import { PlayerHead } from './PlayerHead'
import { RankBadge } from './RankBadge'
import { nameColor, type RankId } from '../../data/ranks'
import { locale } from '@/i18n'

/**
 * What a profile can wear besides frames and effects: banners, name plates and name styles, all drawn here,
 * and what a player brings along from Discord. As with frames, an unknown id shows nothing.
 */
export interface DiscordCard {
  id: string; name: string; user: string | null; avatar: string | null; banner: string | null; color: string | null
  deco: string | null; plate: string | null; plateColor: string | null
  tag: { text: string; guild: string; badge: string } | null; flags: number; boost: boolean; joined: number | null
}
export type Part = 'name' | 'avatar' | 'banner' | 'frame' | 'plate' | 'tag' | 'badges'
export interface ProfileStyle {
  frame: string | null; effect: string | null; colors: [string, string] | null
  banner: string | null; plate: string | null; nameStyle: string | null; show: Part[]
  note: string; emoji: string | null; pronouns: string
}
export type Worn = Partial<ProfileStyle> & { discord?: DiscordCard | null }

/** The linked Discord profile, if this part of it is to be shown. */
export const discordPart = (p: Worn | null | undefined, part: Part) => (p?.discord && (p.show ?? []).includes(part) ? p.discord : null)

const CDN = 'https://cdn.discordapp.com'
const picture = (path: string, hash: string, size: number) => `${CDN}/${path}/${hash}.${hash.startsWith('a_') ? 'gif' : 'png'}?size=${size}`
export const discordAvatar = (d: DiscordCard, size = 160) => (d.avatar ? picture(`avatars/${d.id}`, d.avatar, size === 160 ? 256 : 64) : null)
export const discordBanner = (d: DiscordCard) => (d.banner ? picture(`banners/${d.id}`, d.banner, 1024) : null)
/** When a Discord account was made stands in its number. */
export const discordSince = (id: string) => Number(BigInt(id) >> 22n) + 1420070400000

// ------------------------------------------------------------------ banners
const spread = (n: number, seed = 0) => Array.from({ length: n }, (_, i) => ({ i, x: ((i + seed) * 0.618034) % 1, y: ((i + seed) * 0.754877) % 1, r: ((i + seed) * 0.569840) % 1 }))
const Sky = ({ id, stops }: { id: string; stops: string[] }) => (
  <><defs><linearGradient id={`bn-${id}`} x1="0" y1="0" x2="0" y2="1">{stops.map((c, i) => <stop key={i} offset={i / (stops.length - 1)} stopColor={c} />)}</linearGradient></defs><rect width="600" height="200" fill={`url(#bn-${id})`} /></>
)
const Stars = ({ n = 40, high = 0.6, c = '#fff' }: { n?: number; high?: number; c?: string }) => <>{spread(n).map(s => <circle key={s.i} className={s.i % 4 ? undefined : 'frame-blink'} style={{ animationDelay: `${-s.r * 3}s` }} cx={s.x * 600} cy={s.y * 200 * high} r={0.6 + s.r * 1.2} fill={c} opacity={0.35 + s.r * 0.6} />)}</>
const Hills = ({ y, wave, c, seed = 0 }: { y: number; wave: number; c: string; seed?: number }) => {
  let d = `M0 200V${y}`
  for (let x = 0; x < 600; x += 100) d += `C${x + 34} ${y - wave * Math.sin(x / 61 + seed)} ${x + 66} ${y - wave * Math.sin(x / 61 + 1.2 + seed)} ${x + 100} ${y}`
  return <path d={`${d}V200Z`} fill={c} />
}

export const BANNERS: { id: string; name: string; draw: () => React.ReactNode }[] = [
  { id: 'grove', name: 'Kirschhain', draw: () => <>
    <Sky id="grove" stops={['#1b0d2e', '#6d2257', '#ff86b3']} /><Stars n={36} high={0.5} /><circle cx="470" cy="62" r="30" fill="#ffe9d6" /><circle cx="458" cy="55" r="29" fill="#3b1642" opacity=".28" />
    <Hills y={140} wave={34} c="#5a1c4c" /><Hills y={162} wave={26} c="#34102f" seed={2} />
    {[[90, 168, 1], [205, 176, 0.72], [352, 172, 0.85], [536, 170, 1.05]].map(([x, y, s], k) => <g key={k} transform={`translate(${x} ${y}) scale(${s})`}><path d="M-5 14C-2-12-14-24-24-34L-20-37C-10-28-4-26-1-20 2-32 12-38 22-44L25-40C13-32 5-20 6 14Z" fill="#1d0819" />{[[-28, -44, 20], [-6, -58, 25], [20, -52, 22], [2, -38, 19], [34, -38, 14], [-40, -32, 13]].map(([a, b, r], n) => <circle key={n} cx={a} cy={b} r={r} fill={['#ff8fbd', '#ffb3d2', '#f56ba0'][n % 3]} />)}</g>)}
    {spread(16, 3).map(p => <ellipse key={p.i} cx={p.x * 600} cy={40 + p.y * 150} rx="3.4" ry="1.8" transform={`rotate(${p.r * 180} ${p.x * 600} ${40 + p.y * 150})`} fill="#ffd0e2" />)}
  </> },
  { id: 'peaks', name: 'Bergmorgen', draw: () => <>
    <Sky id="peaks" stops={['#2d4a86', '#e08a7a', '#ffd9a0']} /><circle cx="300" cy="122" r="34" fill="#fff3d6" />
    <path d="M0 150L70 84 118 122 190 46 262 118 318 76 392 138 452 62 528 124 600 80V200H0Z" fill="#5d5f93" /><path d="M190 46L214 70 200 78 188 68 172 82 165 72ZM452 62L476 82 460 90 448 80 434 92 428 84ZM318 76L336 91 318 98 302 92Z" fill="#fdeee4" />
    <path d="M0 172L90 124 160 162 250 112 340 166 430 128 520 168 600 132V200H0Z" fill="#363a68" /><path d="M0 200V178" />{spread(42).map(t => <path key={t.i} transform={`translate(${t.x * 600} ${200 - t.r * 6}) scale(${0.7 + t.y * 0.7})`} d="M0-34L8-16H4L11 0H-11L-4-16H-8Z" fill="#171a38" />)}
  </> },
  { id: 'grid', name: 'Neonstadt', draw: () => <>
    <Sky id="grid" stops={['#12032b', '#5b0f6b', '#ff4fab']} /><Stars n={30} high={0.4} /><circle cx="300" cy="104" r="52" fill="#ffcf5c" />{[92, 104, 116, 128, 140].map((y, i) => <rect key={y} x="240" y={y} width="120" height={2 + i * 1.4} fill="#a8258a" />)}
    {spread(26).map(b => <g key={b.i}><rect x={b.i * 23.4} y={132 - (Math.abs(b.i - 12.5) > 4 ? 20 + b.r * 58 : b.r * 10)} width="20" height="90" fill="#190430" />{[0, 1, 2].map(k => <rect key={k} x={b.i * 23.4 + 4 + (k % 2) * 7} y={126 - b.r * 34 + k * 9} width="4" height="4" fill={k % 2 ? '#3df2ff' : '#ff8fd0'} opacity={Math.abs(b.i - 12.5) > 4 ? 0.85 : 0} />)}</g>)}
    <rect y="138" width="600" height="62" fill="#14032b" />{[138, 143, 151, 163, 180].map(y => <path key={y} d={`M0 ${y}H600`} stroke="#ff4fd8" strokeWidth="1.4" />)}{Array.from({ length: 21 }, (_, i) => <path key={i} d={`M${300 + (i - 10) * 22} 138L${300 + (i - 10) * 92} 200`} stroke="#ff4fd8" strokeWidth="1.2" />)}
  </> },
  { id: 'aurora', name: 'Polarlicht', draw: () => <>
    <Sky id="aurora" stops={['#020617', '#0b2440', '#123a4e']} /><Stars n={60} high={0.75} />
    {[['#3dffb0', 60, 0], ['#7a5cff', 40, 1.4], ['#38c8ff', 78, 2.6]].map(([c, y, k], i) => <path key={i} className="banner-drift" style={{ animationDelay: `${-i * 3}s` }} d={`M-40 ${+y + 20}C100 ${+y - 50 + +k * 12} 200 ${+y + 50} 320 ${+y - 6}S540 ${+y - 40} 660 ${+y + 16}V${+y + 70}C540 ${+y + 20} 440 ${+y + 76} 320 ${+y + 48}S100 ${+y + 10}-40 ${+y + 74}Z`} fill={c as string} opacity=".3" />)}
    <Hills y={158} wave={22} c="#dff3ff" /><Hills y={176} wave={14} c="#a9d3ec" seed={1} />{spread(14, 5).map(t => <path key={t.i} transform={`translate(${t.x * 600} 186) scale(${0.7 + t.r * 0.6})`} d="M0-38L9-18H5L13 0H-13L-5-18H-9Z" fill="#0d2b3c" />)}
  </> },
  { id: 'ocean', name: 'Tiefsee', draw: () => <>
    <Sky id="ocean" stops={['#3fd0e0', '#0f6fa8', '#07274f']} />{[70, 190, 330, 470].map((x, i) => <path key={x} d={`M${x} 0H${x + 44}L${x + 4 - i * 14} 200H${x - 74 - i * 14}Z`} fill="#fff" opacity=".08" />)}
    {[[130, 70, 1, 1], [178, 92, 0.7, 1], [440, 58, -1.1, 1.1], [398, 84, -0.6, 0.6], [300, 110, 0.8, 0.8]].map(([x, y, s, t], i) => <g key={i} transform={`translate(${x} ${y}) scale(${s} ${t})`}><path d="M-16 0C-6-12 10-11 18 0 10 11-6 12-16 0L-28-9V9Z" fill={['#ffb02e', '#ff6a5c', '#ffe08a'][i % 3]} /><circle cx="10" cy="-2" r="2" fill="#07274f" /></g>)}
    <Hills y={178} wave={16} c="#e0c58c" />{[40, 100, 236, 372, 505, 560].map((x, i) => <path key={x} d={`M${x} 192C${x - 12} 170 ${x + 10} 160 ${x - 2} ${132 + i * 4}M${x + 12} 192C${x + 22} 176 ${x + 4} 168 ${x + 14} ${150 + i * 3}`} stroke={i % 2 ? '#ff7fa8' : '#3fbf7a'} strokeWidth="7" strokeLinecap="round" fill="none" />)}
    {spread(18, 2).map(b => <circle key={b.i} className="frame-rise" style={{ animationDelay: `${-b.r * 3}s` }} cx={b.x * 600} cy={60 + b.y * 130} r={1.5 + b.r * 3} fill="none" stroke="#fff" />)}
  </> },
  { id: 'ender', name: 'Ende', draw: () => <>
    <Sky id="ender" stops={['#07030f', '#1b0d33', '#35205c']} /><Stars n={70} high={0.9} c="#d9b8ff" />
    {[[150, 128, 120], [420, 104, 150], [560, 160, 70], [20, 168, 60]].map(([x, y, w], i) => <g key={i} transform={`translate(${x} ${y})`}><path d={`M${-w / 2} 0H${w / 2}L${w * 0.34} 18 ${w * 0.12} 26 0 44 ${-w * 0.2} 24 ${-w * 0.4} 16Z`} fill="#8f8f63" /><path d={`M${-w / 2} 0H${w / 2}L${w * 0.42} 8H${-w * 0.42}Z`} fill="#dfe0a4" /></g>)}
    {[[126, 128, 52], [172, 128, 34], [388, 104, 62], [452, 104, 44]].map(([x, y, h], i) => <g key={i}><rect x={x - 6} y={y - h} width="12" height={h} fill="#150b26" /><path className="frame-blink" style={{ animationDelay: `${-i}s` }} d={`M${x} ${y - h - 20}L${x + 8} ${y - h - 11} ${x} ${y - h - 2} ${x - 8} ${y - h - 11}Z`} fill="#ff8ff0" /></g>)}
  </> },
  { id: 'lava', name: 'Lavasee', draw: () => <>
    <Sky id="lava" stops={['#1a0305', '#5c0d0a', '#c43a12']} /><path d="M0 0H600V30L560 62 540 34 486 80 462 30 400 48 372 26 310 72 288 30 220 44 196 28 140 84 112 32 60 56 30 28 0 48Z" fill="#240507" />
    {[142, 484].map(x => <path key={x} d={`M${x - 6} 76H${x + 6}V170H${x - 6}Z`} fill="#ffb02e" />)}<path d="M0 158C80 146 140 170 220 158S380 146 450 158 560 168 600 156V200H0Z" fill="#ff7a1f" /><path d="M0 176C90 166 170 186 270 174S470 170 600 180V200H0Z" fill="#ffc53d" />
    <path d="M240 162L268 128 300 146 330 120 372 164Z" fill="#2c070a" />{spread(24, 4).map(e => <circle key={e.i} className="frame-rise" style={{ animationDelay: `${-e.r * 3}s` }} cx={e.x * 600} cy={80 + e.y * 90} r={1 + e.r * 2} fill="#ffd27a" />)}
  </> },
  { id: 'meadow', name: 'Blockwiese', draw: () => <>
    <Sky id="meadow" stops={['#58a9ff', '#a7d8ff', '#e3f5ff']} /><rect x="478" y="26" width="38" height="38" fill="#fff3a8" />
    {[[60, 40], [250, 24], [380, 56]].map(([x, y]) => <path key={x} d={`M${x} ${y}h24v-10h40v10h28v14h-92z`} fill="#fff" />)}
    {Array.from({ length: 30 }, (_, i) => { const h = 130 + Math.round((Math.sin(i / 2.7) * 18 + Math.sin(i / 1.3) * 7) / 10) * 10; return <g key={i}><rect x={i * 20} y={h} width="20.5" height="80" fill="#8a5a36" /><rect x={i * 20} y={h} width="20.5" height="9" fill="#5fbf4a" /><rect x={i * 20 + (i * 7) % 14} y={h + 22 + (i * 5) % 20} width="5" height="5" fill="#6d4427" />{i % 4 === 1 && <path d={`M${i * 20 + 9} ${h}v-8h3v8zM${i * 20 + 6} ${h - 14}h9v7h-9z`} fill={i % 8 === 1 ? '#ff5f7a' : '#ffd84f'} />}</g> })}
    {[[108, 122], [470, 124]].map(([x, y]) => <g key={x}><rect x={x} y={y - 30} width="12" height="40" fill="#6b4526" /><path d={`M${x - 24} ${y - 52}h60v26h-60zM${x - 12} ${y - 68}h36v18h-36z`} fill="#3f9a3a" /></g>)}
  </> },
]

/** The strip over a profile: from Discord if the player wants that, else one of ours, else in Discord's colour.
 * {@code bare}: a player without a profile yet, who gets the cherry grove instead of an empty strip. */
export function ProfileBanner({ of, bare, className = '' }: { of: Worn; bare?: boolean; className?: string }) {
  const [broken, setBroken] = useState(false)
  const dc = discordPart(of, 'banner'), url = dc && !broken ? discordBanner(dc) : null
  useEffect(() => setBroken(false), [dc?.banner])
  const own = BANNERS.find(b => b.id === (bare ? 'grove' : of.banner))
  if (url) return <img src={url} alt="" draggable={false} onError={() => setBroken(true)} className={`block w-full object-cover ${className}`} />
  if (own) return <svg viewBox="0 0 600 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true" className={`block w-full ${className}`}>{own.draw()}</svg>
  return dc?.color ? <div aria-hidden="true" className={className} style={{ background: `linear-gradient(120deg, ${dc.color}, color-mix(in srgb, ${dc.color} 45%, #000))` }} /> : null
}

// ------------------------------------------------------------------ name plates
const PETAL = 'M0-8C-7-3-6 5 0 8 6 5 7-3 0-8Z'
export const PLATES: { id: string; name: string; from: string; to: string; draw: () => React.ReactNode }[] = [
  { id: 'petals', name: 'Blüten', from: '#3b0f2b', to: '#d94f8f', draw: () => spread(13, 1).map(p => <path key={p.i} transform={`translate(${90 + p.x * 130} ${p.y * 44}) rotate(${p.r * 300}) scale(${0.5 + p.r * 0.8})`} d={PETAL} fill={p.i % 2 ? '#ffc2dd' : '#ff93bf'} />) },
  { id: 'night', name: 'Sternenhimmel', from: '#0c1033', to: '#3d3f9e', draw: () => <><path transform="translate(188 22) rotate(-20)" d="M5-15A16 16 0 1 0 15 7 13 13 0 0 1 5-15Z" fill="#ffeeb0" />{spread(20).map(s => <circle key={s.i} className="frame-blink" style={{ animationDelay: `${-s.r * 3}s` }} cx={60 + s.x * 160} cy={s.y * 44} r={0.6 + s.r} fill="#fff" />)}</> },
  { id: 'ember', name: 'Glut', from: '#2a0606', to: '#e0521c', draw: () => <><path d="M90 44C96 26 104 34 108 22 116 30 120 26 124 12 134 26 140 24 146 8 154 26 162 22 168 14 176 28 186 16 192 6 200 22 210 20 220 10V44Z" fill="#ff8a2b" /><path d="M120 44C126 34 132 38 138 28 146 38 154 30 162 28 170 38 180 34 188 24 196 36 208 32 220 26V44Z" fill="#ffd257" /></> },
  { id: 'wave', name: 'Welle', from: '#052a45', to: '#1fa3c4', draw: () => <><path d="M60 44C90 20 110 40 130 28S170 6 220 20V44Z" fill="#4fd3e8" opacity=".6" /><path d="M90 44C120 30 140 44 160 34S200 24 220 32V44Z" fill="#c9f7ff" opacity=".8" />{[150, 176, 204].map((x, i) => <circle key={x} cx={x} cy={10 + i * 3} r={2 + i} fill="none" stroke="#e5fbff" />)}</> },
  { id: 'gold', name: 'Gold', from: '#2e1c04', to: '#c98a1c', draw: () => <>{[0, 1, 2, 3].map(i => <path key={i} d={`M${110 + i * 30} 44L${134 + i * 30} 0H${144 + i * 30}L${120 + i * 30} 44Z`} fill="#ffe08a" opacity={0.2 + i * 0.12} />)}<path transform="translate(190 24)" d="M-16 9L-19-9-8-2 0-13 8-2 19-9 16 9Z" fill="#ffe08a" stroke="#7a5410" /></> },
  { id: 'slime', name: 'Schleim', from: '#0c2a12', to: '#3f9a45', draw: () => <><path d="M100 0C104 18 112 18 114 6 118 0 122 30 130 28 138 26 134 6 142 8 150 10 146 20 154 20 162 20 160 4 168 6 178 8 172 38 182 38 192 38 188 8 196 8 206 10 204 22 212 20L220 0Z" fill="#8fe884" /><circle cx="130" cy="38" r="3" fill="#8fe884" /></> },
  { id: 'pixel', name: 'Pixelblöcke', from: '#17131f', to: '#4a3f63', draw: () => spread(34, 2).map(b => <rect key={b.i} x={80 + Math.floor(b.x * 14) * 10} y={Math.floor(b.y * 4.4) * 10} width="10" height="10" fill={['#ff4fab', '#8a5cff', '#3df2ff', '#ffffff'][b.i % 4]} opacity={0.12 + b.x * 0.5} />) },
  { id: 'cat', name: 'Pfoten', from: '#2a1a26', to: '#a8708f', draw: () => [[110, 30, -20], [142, 12, 14], [170, 32, -8], [200, 14, 22]].map(([x, y, t], i) => <g key={i} transform={`translate(${x} ${y}) rotate(${t})`} fill="#ffd9e8" opacity={0.45 + i * 0.15}><ellipse cy="3" rx="6" ry="5" />{[-7, -2.5, 2.5, 7].map((d, k) => <circle key={d} cx={d} cy={k % 3 ? -6 : -3} r="2.2" />)}</g>) },
]

/** Behind a name in a list; the row needs `relative` and `overflow-hidden`. Discord's own only moves under the mouse. */
export function NamePlate({ plate, discord }: { plate?: string | null; discord?: string | null }) {
  const video = useRef<HTMLVideoElement>(null), [over, setOver] = useState(false)
  const own = PLATES.find(p => p.id === plate)
  useEffect(() => {
    const row = video.current?.parentElement
    if (!row) return
    const go = () => { setOver(true); video.current?.play().catch(() => {}) }, stop = () => { setOver(false); video.current?.pause() }
    row.addEventListener('mouseenter', go); row.addEventListener('mouseleave', stop)
    return () => { row.removeEventListener('mouseenter', go); row.removeEventListener('mouseleave', stop) }
  }, [discord])
  if (discord) {
    const at = `${CDN}/assets/collectibles/${discord}`
    return <video ref={video} aria-hidden="true" muted loop playsInline preload="none" poster={`${at}static.png`} src={`${at}asset.webm`} className={`absolute inset-0 w-full h-full object-cover object-right pointer-events-none ${over ? 'opacity-90' : 'opacity-70'}`} />
  }
  if (!own) return null
  return (
    <span aria-hidden="true" className="absolute inset-0 pointer-events-none" style={{ background: `linear-gradient(90deg, ${own.from}, ${own.to})` }}>
      <svg viewBox="0 0 220 44" preserveAspectRatio="xMaxYMid slice" className="frame-still absolute inset-0 w-full h-full">{own.draw()}</svg>
      <span className="absolute inset-0 bg-gradient-to-r from-black/55 to-transparent" />
    </span>
  )
}

// ------------------------------------------------------------------ names, tags, badges
export const NAME_STYLES = [
  { id: 'blossom', name: 'Blossom' }, { id: 'gold', name: 'Gold' }, { id: 'ice', name: 'Eis' }, { id: 'fire', name: 'Feuer' }, { id: 'rainbow', name: 'Regenbogen' },
  { id: 'neon', name: 'Neon' }, { id: 'toxic', name: 'Gift' }, { id: 'glitch', name: 'Glitch' }, { id: 'outline', name: 'Umriss' }, { id: 'pop', name: 'Comic' },
]
export function StyledName({ name, rank, style, className = '' }: { name: string | null; rank?: RankId | null; style?: string | null; className?: string }) {
  const known = NAME_STYLES.some(s => s.id === style)
  return <span translate="no" className={`${known ? `name-look name-${style}` : ''} ${className}`} style={known ? undefined : { color: nameColor(rank ?? null) }}>{name}</span>
}

export const ServerTag = ({ tag }: { tag: NonNullable<DiscordCard['tag']> }) => (
  <span translate="no" title="Server-Tag von Discord" className="inline-flex shrink-0 items-center gap-1 h-[18px] px-1.5 rounded-[5px] bg-black/35 text-[11px] font-semibold text-white">
    <img src={`${CDN}/guild-tag-badges/${tag.guild}/${tag.badge}.png?size=32`} alt="" width={13} height={13} draggable={false} onError={e => { e.currentTarget.style.display = 'none' }} />{tag.text}
  </span>
)

/** Discord's public badges by their bit. Signs of our own, not Discord's pictures. */
const BADGES: [number, string, string, string][] = [
  [1, 'Discord-Team', '#5865f2', 'M0-8L7-4V3C7 7 3 9 0 10-3 9-7 7-7 3V-4Z'], [2, 'Discord-Partner', '#4f87ff', 'M-8-1C-5-7 0-6 0-3 0-6 5-7 8-1 8 5 0 9 0 9 0 9-8 5-8-1Z'], [4, 'HypeSquad Events', '#ffb52e', 'M0-9L2-2 9 0 2 2 0 9-2 2-9 0-2-2Z'],
  [8, 'Bug-Jäger', '#4fd18b', 'M-5-3A5 5 0 0 1 5-3L8-6 9-4 6-1V1H9V3H6A6 6 0 0 1-6 3H-9V1H-6V-1L-9-4-8-6Z'], [64, 'HypeSquad Bravery', '#a36bf2', 'M0-9L8 0 0 9-8 0Z'], [128, 'HypeSquad Brilliance', '#f5735b', 'M0-9L8 6H-8Z'], [256, 'HypeSquad Balance', '#45dcc0', 'M-7-7H7V7H-7Z'],
  [512, 'Früher Unterstützer', '#ff8fd0', 'M0 8C-12-1-8-9-3-8-1-8 0-5 0-5 0-5 1-8 3-8 8-9 12-1 0 8Z'], [16384, 'Bug-Jäger Gold', '#ffd257', 'M-5-3A5 5 0 0 1 5-3L8-6 9-4 6-1V1H9V3H6A6 6 0 0 1-6 3H-9V1H-6V-1L-9-4-8-6Z'],
  [131072, 'Früher Bot-Entwickler', '#7f8dff', 'M-3-7L-9 0-3 7-1 5-5 0-1-5ZM3-7L9 0 3 7 1 5 5 0 1-5Z'], [262144, 'Zertifizierter Moderator', '#5b9dff', 'M0-8L7-4V3C7 7 3 9 0 10-3 9-7 7-7 3V-4Z'], [4194304, 'Aktiver Entwickler', '#3dba6f', 'M-3-7L-9 0-3 7-1 5-5 0-1-5ZM3-7L9 0 3 7 1 5 5 0 1-5Z'],
]
export function DiscordBadges({ of }: { of: DiscordCard }) {
  const all = BADGES.filter(b => of.flags & b[0]).map(b => b.slice(1) as [string, string, string])
  if (of.boost) all.push(['Boostet den Blossom-Discord', '#ff73fa', 'M0-10L6-4V4L0 10-6 4V-4ZM0-5L-3-2V2L0 5 3 2V-2Z'])
  if (!all.length) return null
  return <span className="inline-flex items-center gap-1 h-6 px-1.5 rounded-[7px] bg-black/30">{all.map(([name, color, d]) => <svg key={name} viewBox="-11 -11 22 22" width={16} height={16} role="img" aria-label={name}><title>{name}</title><path d={d} fill={color} fillRule="evenodd" /></svg>)}</span>
}

export const Note = ({ of, className = '' }: { of: Worn; className?: string }) => (of.note || of.emoji ? (
  <span translate="no" className={`inline-flex items-center gap-1.5 min-w-0 ${className}`}>{of.emoji && <span className="shrink-0">{of.emoji}</span>}{of.note && <span className="truncate">{of.note}</span>}</span>
) : null)

/** The face of a profile: from Discord with the Minecraft head small beside it, or the head alone. */
export function ProfileFace({ name, of, size }: { name: string | null; of: Worn; size: number }) {
  const [broken, setBroken] = useState(false)
  const dc = discordPart(of, 'avatar'), url = dc && !broken ? discordAvatar(dc) : null
  useEffect(() => setBroken(false), [dc?.avatar])
  const round = { borderRadius: Math.round(size * 0.27) }
  return (
    <span className="relative inline-block shrink-0">
      <AvatarFrame frame={of.frame} discord={discordPart(of, 'frame')?.deco} live>
        {url ? <img src={url} alt="" width={size} height={size} draggable={false} onError={() => setBroken(true)} className="block object-cover bg-crystal-card" style={{ ...round, width: size, height: size }} />
          : <PlayerHead name={name} size={size} className={size > 60 ? '!rounded-[21px]' : '!rounded-[15px]'} />}
      </AvatarFrame>
      {url && <span className="absolute -right-1.5 -bottom-1.5 rounded-[9px] ring-[3px] ring-black/50"><PlayerHead name={name} size={Math.round(size * 0.34)} className="!rounded-[8px]" /></span>}
    </span>
  )
}

const api = (window as any).crystal
export const day = (at: number) => new Date(at).toLocaleDateString(locale(), { day: 'numeric', month: 'long', year: 'numeric' })

/** The small profile that opens over a friend's face, with a note only you can read. */
export function MiniProfile({ name, onClose }: { name: string; onClose: () => void }) {
  const [answer, setAnswer] = useState<any>(null), box = useRef<HTMLDivElement>(null), navigate = useNavigate()
  const key = `note:${name.toLowerCase()}`
  const [mine, setMine] = useState(() => localStorage.getItem(key) ?? '')
  useEffect(() => { let alive = true; Promise.resolve(api?.profileOf?.(name)).then(a => { if (alive) setAnswer(a ?? {}) }).catch(() => { if (alive) setAnswer({}) }); return () => { alive = false } }, [name])
  useEffect(() => {
    const out = (e: MouseEvent) => { if (!box.current?.contains(e.target as Node) && !box.current?.previousElementSibling?.contains(e.target as Node)) onClose() }, esc = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose() }
    // From the next click on: the one that opened it is still on its way.
    const late = setTimeout(() => document.addEventListener('mousedown', out)); document.addEventListener('keydown', esc)
    box.current?.focus()
    return () => { clearTimeout(late); document.removeEventListener('mousedown', out); document.removeEventListener('keydown', esc) }
  }, [])
  const p: Worn & { bio?: string } = answer?.profile ?? {}, dc = discordPart(p, 'name'), tag = discordPart(p, 'tag')?.tag, badges = discordPart(p, 'badges')
  const bare = !!answer?.ok && !answer.hidden && !answer.profile, friend = useFriends().friends.find(f => f.name?.toLowerCase() === name.toLowerCase())
  const write = (v: string) => { setMine(v); if (v.trim()) localStorage.setItem(key, v); else localStorage.removeItem(key) }
  return (
    <div ref={box} tabIndex={-1} role="dialog" aria-label={name} className="absolute z-30 left-3 top-[60px] w-[320px] rounded-[16px] overflow-hidden bg-crystal-panel ring-1 ring-white/15 shadow-[0_18px_50px_rgba(0,0,0,.7)] outline-none"
      style={p.colors ? { background: `linear-gradient(170deg, ${p.colors[0]}80, ${p.colors[1]}66), rgb(var(--c-panel))` } : undefined}>
      <ProfileEffect effect={p.effect} />
      <ProfileBanner of={p} bare={bare} className="h-[96px]" />
      <div className="relative p-4">
        <div className={`flex items-end gap-4 pl-1.5 ${bare || p.banner || discordPart(p, 'banner') ? '-mt-12' : 'pt-1.5'}`}><ProfileFace name={name} of={p} size={56} /><div className="pb-0.5"><RankBadge rank={answer?.rank} size="md" /></div></div>
        <div className="mt-4 flex items-center gap-2 flex-wrap"><StyledName name={name} rank={answer?.rank} style={p.nameStyle} className="text-[19px] font-semibold break-all" />{tag && <ServerTag tag={tag} />}{badges && <DiscordBadges of={badges} />}</div>
        {(dc || p.pronouns) && <p translate="no" className="text-[13px] text-crystal-text/75">{[dc && (dc.user ? `${dc.name} (@${dc.user})` : dc.name), p.pronouns].filter(Boolean).join(', ')}</p>}
        {friend && <p className="mt-1 flex items-center gap-2 text-[13px] text-crystal-text/75"><span aria-hidden="true" className={`h-2 w-2 shrink-0 rounded-full ${STATUS_DOT[friend.status]}`} /><span className="truncate">{doing(friend)}</span></p>}
        <Note of={p} className="mt-2 max-w-full text-[13px] text-crystal-text" />
        {p.bio && <p translate="no" className="mt-2 text-[13px] text-crystal-text break-words">{p.bio}</p>}
        {answer?.both?.length > 0 && <div className="mt-3 flex items-center gap-2 text-[12.5px] text-crystal-text/75"><span className="flex -space-x-1.5">{answer.both.slice(0, 4).map((n: string) => <PlayerHead key={n} name={n} size={20} className="!rounded-[6px] ring-2 ring-black/40" />)}</span><span>{answer.both.length === 1 ? '1 gemeinsamer Freund' : `${answer.both.length} gemeinsame Freunde`}</span></div>}
        <label className="block mt-3"><span className="text-[12px] text-crystal-text/75">Notiz (nur für dich)</span>
          <textarea value={mine} onChange={e => write(e.target.value)} maxLength={200} rows={2} className="crystal-input mt-1 w-full resize-none text-[12.5px]" /></label>
        <button onClick={() => navigate(`/profile/${name}`)} className="crystal-btn-primary mt-3 w-full justify-center text-[13px]"><UserRound size={14} /> Ganzes Profil</button>
      </div>
    </div>
  )
}
