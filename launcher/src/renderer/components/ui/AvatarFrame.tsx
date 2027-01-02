import React, { useEffect, useState } from 'react'

/**
 * Frames around a player's face and effects over a profile. All drawn here; the profile only carries the id,
 * and an id this launcher doesn't know simply shows nothing.
 *
 * The face is the square from -50 to 50, the picture reaches to 72 on every side.
 */
const FACE = 'M-36-50H36A14 14 0 0 1 50-36V36A14 14 0 0 1 36 50H-36A14 14 0 0 1-50 36V-36A14 14 0 0 1-36-50Z'
const Edge = (p: React.SVGProps<SVGPathElement>) => <path d={FACE} fill="none" strokeWidth={6} {...p} />
const at = (x: number, y: number, turn = 0, scale = 1) => `translate(${x} ${y}) rotate(${turn}) scale(${scale})`
/** Each piece moves a little later than the one before. */
const late = (i: number, step = 0.37) => ({ animationDelay: `${-(i * step).toFixed(2)}s` })

const Blossom = ({ x, y, s = 1, turn = 0, i = 0 }: { x: number; y: number; s?: number; turn?: number; i?: number }) => (
  <g transform={at(x, y, turn, s)}><g className="frame-sway" style={late(i)}>
    {[0, 72, 144, 216, 288].map(a => <path key={a} transform={`rotate(${a})`} d="M0 0C-9-5-8-15-3-17L0-14 3-17C8-15 9-5 0 0Z" fill={a % 144 ? '#ffc2dd' : '#ffd9ea'} stroke="#f58ab8" strokeWidth={0.8} />)}
    <circle r={3} fill="#e0447f" /><circle r={1.3} fill="#ffe28a" />
  </g></g>
)
const Rose = ({ x, y, s = 1, i = 0 }: { x: number; y: number; s?: number; i?: number }) => (
  <g transform={at(x, y, 0, s)}><g className="frame-sway" style={late(i)}>
    <circle r={11} fill="#8f0f2b" />
    <path d="M-10-2C-8-12 6-13 10-4 5-8-4-8-10-2ZM10 1C9 11-5 13-10 4-4 8 5 7 10 1Z" fill="#d6214a" />
    <path d="M-5 0C-4-6 5-6 6 0 5 5-3 6-5 0Z" fill="#f2476c" /><path d="M-2 0C-1-3 3-2 3 0 2 3-1 3-2 0Z" fill="#8f0f2b" />
  </g></g>
)
const Star = ({ x, y, s = 1, i = 0, c = '#ffe9a0' }: { x: number; y: number; s?: number; i?: number; c?: string }) => (
  <g transform={at(x, y, 0, s)}><path className="frame-blink" style={late(i)} d="M0-10L2.4-2.4 10 0 2.4 2.4 0 10-2.4 2.4-10 0-2.4-2.4Z" fill={c} /></g>
)
const HEART = ['.##.##.', '#######', '#######', '.#####.', '..###..', '...#...']
const Heart = ({ x, y, s = 1, i = 0, c = '#ff3d7f' }: { x: number; y: number; s?: number; i?: number; c?: string }) => (
  <g transform={at(x, y, 0, s)}><g className="frame-beat" style={late(i)}>
    {HEART.flatMap((row, r) => [...row].map((k, n) => k === '#' && <rect key={`${r}${n}`} x={n * 3 - 10.5} y={r * 3 - 9} width={3.1} height={3.1} fill={r === 1 && n === 1 ? '#ffd0e0' : c} />))}
  </g></g>
)
const Flame = ({ x, y, s, i }: { x: number; y: number; s: number; i: number }) => (
  <g transform={at(x, y, 0, s)}><g className="frame-flame" style={late(i, 0.23)}>
    <path d="M0 4C-11 4-12-7-6-14-6-9-3-9-2-12-3-19 1-24 5-28 4-20 12-15 11-5 10 2 6 4 0 4Z" fill="#ff5a1f" />
    <path d="M0 4C-6 4-7-3-3-8-2-5 0-6 1-12 6-8 7-4 6-1 5 3 3 4 0 4Z" fill="#ffc53d" />
  </g></g>
)
const Shard = ({ x, y, turn, s, i }: { x: number; y: number; turn: number; s: number; i: number }) => (
  <g transform={at(x, y, turn, s)}><path d="M-6 0L-3-20 0-27 4-18 6 0Z" fill="#9fe3ff" /><path d="M0-27L4-18 6 0H0Z" fill="#5bb8ee" /><path className="frame-blink" style={late(i)} d="M-3-2L-1-18 0-18-1-2Z" fill="#fff" /></g>
)

interface Look { id: string; name: string; draw: () => React.ReactNode }

export const FRAMES: Look[] = [
  { id: 'petals', name: 'Kirschzweig', draw: () => <>
    <Edge stroke="#5d3a2e" strokeWidth={5} /><Edge stroke="#8a5a45" strokeWidth={1.6} strokeDasharray="14 9" />
    <path d="M-50-30C-62-36-64-46-60-56M46 50C56 56 62 52 66 44" fill="none" stroke="#5d3a2e" strokeWidth={4} strokeLinecap="round" />
    <Blossom x={-50} y={-46} s={1.25} /><Blossom x={-26} y={-55} s={0.8} turn={30} i={1} /><Blossom x={-57} y={-20} s={0.75} turn={12} i={2} />
    <Blossom x={51} y={47} s={1.15} turn={20} i={3} /><Blossom x={28} y={55} s={0.8} i={4} /><Blossom x={57} y={22} s={0.65} turn={44} i={5} />
    {[0, 1, 2].map(i => <g key={i} transform={at(-20 + i * 26, 0)}><path className="frame-fall" style={late(i, 1.4)} d="M0-50C-4-46-3-41 0-40 4-42 4-47 0-50Z" fill="#ffb3d3" /></g>)}
  </> },
  { id: 'flames', name: 'Flammen', draw: () => <>
    <Edge stroke="#a32508" /><Edge stroke="#ff8a2b" strokeWidth={2} />
    {[-46, -30, -14, 2, 18, 34, 48].map((x, i) => <Flame key={x} x={x} y={56 - Math.abs(x) * 0.06} s={i % 2 ? 0.95 : 0.72} i={i} />)}
    {[[-54, 34, 0.8], [-54, 12, 0.6], [54, 34, 0.8], [54, 10, 0.6], [-53, -8, 0.42], [53, -10, 0.42]].map(([x, y, s], i) => <Flame key={i} x={x} y={y} s={s} i={i + 7} />)}
    {[0, 1, 2, 3].map(i => <circle key={i} className="frame-rise" style={late(i, 0.7)} cx={-48 + i * 32} cy={-30} r={1.8} fill="#ffc53d" />)}
  </> },
  { id: 'frost', name: 'Frost', draw: () => <>
    <Edge stroke="#3f8fc9" /><Edge stroke="#d6f4ff" strokeWidth={2} />
    {[[-48, -44, -45, 0.9], [-34, -50, -14, 0.65], [-51, -28, -78, 0.6], [48, -44, 45, 0.9], [34, -50, 14, 0.65], [51, -28, 78, 0.6]].map(([x, y, t, s], i) => <Shard key={i} x={x} y={y} turn={t} s={s} i={i} />)}
    {[-40, -24, -9, 8, 22, 39].map((x, i) => <Shard key={x} x={x} y={48} turn={180} s={[0.75, 0.5, 0.85, 0.55, 0.8, 0.6][i]} i={i + 6} />)}
  </> },
  { id: 'roses', name: 'Dornenrosen', draw: () => <>
    <Edge stroke="#1f5a33" strokeWidth={5} /><Edge stroke="#4aa564" strokeWidth={2} strokeDasharray="22 12" />
    {[[-14, -51, 0], [22, -51, 0], [-51, 4, -90], [51, -8, 90], [-22, 51, 180], [14, 51, 180], [51, 18, 90], [-51, -18, -90]].map(([x, y, t], i) => <path key={i} transform={at(x, y, t)} d="M-4 0L1-9 4 0Z" fill="#1f5a33" />)}
    {[[-30, -56, 20], [57, 28, 100], [34, 57, 190], [-57, -26, 280]].map(([x, y, t], i) => <path key={i} transform={at(x, y, t)} d="M0 0C-8-4-8-13 0-17 8-13 8-4 0 0Z" fill="#3c9355" />)}
    <Rose x={-48} y={-47} s={1.15} /><Rose x={49} y={48} s={1.15} i={1} /><Rose x={49} y={-50} s={0.7} i={2} /><Rose x={-50} y={50} s={0.7} i={3} />
  </> },
  { id: 'neon', name: 'Neon', draw: () => <>
    <Edge stroke="#ff2fb3" strokeWidth={11} opacity={0.22} /><Edge stroke="#ff2fb3" strokeWidth={5} />
    <Edge className="frame-run" stroke="#3df2ff" strokeWidth={5} strokeDasharray="90 286" strokeLinecap="round" />
    <Edge className="frame-run" style={{ animationDelay: '-2s' }} stroke="#fff" strokeWidth={2} strokeDasharray="30 346" strokeLinecap="round" />
  </> },
  { id: 'cat', name: 'Katze', draw: () => <>
    {[-1, 1].map(k => <g key={k} transform={`scale(${k} 1)`}><g className="frame-ear"><path d="M14-49C18-66 30-72 40-70 48-60 50-48 48-38Z" fill="#33262f" /><path d="M22-51C25-60 32-64 37-62 42-56 43-49 42-44Z" fill="#ff9ec4" /></g></g>)}
    <Edge stroke="#33262f" strokeWidth={7} />
    {[-24, 24].map(x => <g key={x} transform={at(x, 51)}><rect x={-13} y={-9} width={26} height={18} rx={9} fill="#33262f" /><ellipse cy={3} rx={5.5} ry={4} fill="#ff9ec4" />{[-7, 0, 7].map(d => <circle key={d} cx={d} cy={d ? -3 : -5} r={2.2} fill="#ff9ec4" />)}</g>)}
    <circle cx={0} cy={-52} r={6} fill="#ffcc4d" /><path d="M-3-52H3M0-52V-48" stroke="#7a5410" strokeWidth={1.4} />
  </> },
  { id: 'crown', name: 'Königlich', draw: () => <>
    <Edge stroke="#8a5a0c" strokeWidth={8} /><Edge stroke="#ffd257" strokeWidth={4} /><Edge stroke="#fff3c4" strokeWidth={1.2} strokeDasharray="40 30" />
    <path d="M-27-47L-32-68-15-58 0-72 15-58 32-68 27-47Z" fill="#ffd257" stroke="#8a5a0c" strokeWidth={2} strokeLinejoin="round" />
    <path d="M-26-50H26" stroke="#c98a1c" strokeWidth={4} /><circle cy={-58} r={4} fill="#e8315b" />{[-16, 16].map(x => <circle key={x} cx={x} cy={-54} r={2.6} fill="#3db2ff" />)}
    {[[-50, 50], [50, 50]].map(([x, y]) => <path key={x} transform={at(x, y)} d="M0-10L10 0 0 10-10 0Z" fill="#ffd257" stroke="#8a5a0c" strokeWidth={2} />)}
    <Star x={-50} y={-44} s={0.7} c="#fff" /><Star x={48} y={-30} s={0.6} i={3} c="#fff" /><Star x={30} y={52} s={0.5} i={5} c="#fff" />
  </> },
  { id: 'stars', name: 'Sternennacht', draw: () => <>
    <Edge stroke="#1c1f55" strokeWidth={8} /><Edge stroke="#7f86ff" strokeWidth={2} />
    <path transform={at(-49, -48, -20)} d="M6-16A17 17 0 1 0 16 8 14 14 0 0 1 6-16Z" fill="#ffeeb0" />
    {[[-10, -54, 0.7], [20, -51, 1], [50, -46, 0.6], [55, -12, 0.9], [51, 24, 0.55], [44, 52, 1.15], [10, 53, 0.6], [-22, 55, 0.9], [-52, 40, 0.65], [-55, 6, 0.85]].map(([x, y, s], i) => <Star key={i} x={x} y={y} s={s} i={i} c={i % 3 ? '#ffeeb0' : '#c4c8ff'} />)}
  </> },
  { id: 'hearts', name: 'Pixelherzen', draw: () => <>
    <Edge stroke="#7a1238" strokeWidth={7} /><Edge stroke="#ff7fab" strokeWidth={3} strokeDasharray="6 5" />
    <Heart x={-49} y={-48} s={1.15} /><Heart x={50} y={49} s={1.25} i={2} /><Heart x={50} y={-52} s={0.65} i={4} c="#ff8fb6" /><Heart x={-52} y={51} s={0.7} i={5} c="#ff8fb6" /><Heart x={-56} y={2} s={0.5} i={1} c="#ffb3cd" /><Heart x={57} y={-4} s={0.5} i={3} c="#ffb3cd" />
  </> },
  { id: 'devil', name: 'Teufel', draw: () => <>
    <path className="frame-sway" d="M44 46C66 56 70 34 60 22" fill="none" stroke="#7d0f1c" strokeWidth={5} strokeLinecap="round" /><path d="M60 10L69 25 60 21 51 26Z" fill="#d11f33" />
    <Edge stroke="#4a0710" strokeWidth={7} /><Edge stroke="#d11f33" strokeWidth={2.4} />
    {[-1, 1].map(k => <g key={k} transform={`scale(${k} 1)`}><path d="M20-48C20-62 30-66 34-72 46-66 48-52 44-42Z" fill="#a3142a" /><path d="M34-72C46-66 48-52 44-42L38-44C42-54 40-64 34-72Z" fill="#e23a4e" /></g>)}
    {[-28, 0, 28].map((x, i) => <circle key={x} className="frame-rise" style={late(i, 0.8)} cx={x} cy={46} r={2} fill="#ff5a4a" />)}
  </> },
  { id: 'slime', name: 'Schleim', draw: () => <>
    <Edge stroke="#3f9a45" strokeWidth={9} />
    <path d="M-54-34C-56-54-40-56-30-54H30C44-56 56-52 54-34 52-24 48-28 47-38 40-30 36-44 28-42 22-40 24-22 17-22 10-22 14-42 6-43-2-44-2-34-8-34-14-34-12-44-20-43-30-42-24-12-33-12-42-12-38-34-45-40-48-26-53-24-54-34Z" fill="#6fd06a" />
    <path d="M-44-50C-34-52-20-51-10-51" stroke="#d6ffd0" strokeWidth={3} strokeLinecap="round" />
    {[-33, 17].map((x, i) => <circle key={x} className="frame-drip" style={late(i, 1.3)} cx={x} cy={i ? -18 : -8} r={3.4} fill="#6fd06a" />)}
    <circle cx={-46} cy={48} r={9} fill="#6fd06a" /><circle cx={-49} cy={45} r={2.5} fill="#d6ffd0" /><circle cx={42} cy={51} r={6} fill="#6fd06a" />
  </> },
  { id: 'glitch', name: 'Glitch', draw: () => <>
    <Edge className="frame-glitch" stroke="#21e6ff" strokeWidth={4} /><Edge className="frame-glitch" style={{ animationDelay: '-.9s', animationDirection: 'reverse' }} stroke="#ff2b6b" strokeWidth={4} /><Edge stroke="#f4f4ff" strokeWidth={2.4} />
    {[[-66, -36, 22, 5], [44, -20, 24, 4], [-62, 18, 16, 4], [40, 34, 28, 6], [-30, -60, 20, 4], [4, 54, 26, 5]].map(([x, y, w, h], i) => <rect key={i} className="frame-blink" style={late(i, 0.5)} x={x} y={y} width={w} height={h} fill={i % 2 ? '#ff2b6b' : '#21e6ff'} />)}
  </> },
  { id: 'fox', name: 'Fuchs', draw: () => <>
    <path className="frame-sway" d="M46 44C70 50 76 20 58 6 60 22 50 26 46 34Z" fill="#f08a3c" /><path d="M58 6C66 12 69 20 68 27 64 20 60 17 57 15Z" fill="#fff3e4" />
    {[-1, 1].map(k => <g key={k} transform={`scale(${k} 1)`}><g className="frame-ear"><path d="M12-48L36-72 48-38Z" fill="#f08a3c" strokeLinejoin="round" stroke="#f08a3c" strokeWidth={4} /><path d="M22-49L35-63 42-42Z" fill="#4a2417" /></g></g>)}
    <Edge stroke="#d96f24" strokeWidth={7} /><Edge stroke="#ffd2a1" strokeWidth={1.6} />
  </> },
  { id: 'bunny', name: 'Hase', draw: () => <>
    {[-1, 1].map(k => <g key={k} transform={`translate(${k * 22} -48) rotate(${k * 9})`}><g className="frame-ear"><path d="M-10 4C-14-14-8-26 0-26 8-26 14-14 10 4Z" fill="#fff" stroke="#e6cfe0" strokeWidth={1.4} /><path d="M-5 2C-7-10-4-19 0-19 4-19 7-10 5 2Z" fill="#ffb3d3" /></g></g>)}
    <Edge stroke="#fff" strokeWidth={7} /><Edge stroke="#ffb3d3" strokeWidth={1.8} strokeDasharray="5 6" /><circle cx={50} cy={48} r={9} fill="#fff" /><circle cx={47} cy={45} r={5} fill="#ffeef6" />
  </> },
  { id: 'headset', name: 'Headset', draw: () => <>
    <path d="M-54 6C-60-46-34-66 0-66S60-46 54 6" fill="none" stroke="#23222c" strokeWidth={9} strokeLinecap="round" /><path d="M-54 6C-60-46-34-66 0-66S60-46 54 6" fill="none" stroke="#ff4fab" strokeWidth={2} />
    {[-1, 1].map(k => <g key={k} transform={`translate(${k * 55} 8)`}><rect x={-9} y={-20} width={18} height={40} rx={8} fill="#23222c" /><rect className="frame-blink" x={-3} y={-12} width={6} height={24} rx={3} fill="#ff4fab" /></g>)}
    <path d="M-55 28C-54 50-40 60-22 59" fill="none" stroke="#23222c" strokeWidth={4} /><circle cx={-18} cy={59} r={6} fill="#23222c" /><circle cx={-18} cy={59} r={2.4} fill="#3df2ff" className="frame-blink" />
  </> },
  { id: 'storm', name: 'Gewitter', draw: () => <>
    <Edge stroke="#1f2440" strokeWidth={8} /><Edge className="frame-run" stroke="#7fd4ff" strokeWidth={3} strokeDasharray="50 44" />
    {[[-44, -50, 1], [40, -54, 0.8]].map(([x, y, s], i) => <g key={i} transform={at(x, y, 0, s)}><path d="M-20 8A9 9 0 0 1-15-9 13 13 0 0 1 9-10 9 9 0 0 1 19 8Z" fill="#6b7296" /><path d="M-13-4A10 10 0 0 1 4-8" stroke="#a9b2d8" strokeWidth={2.4} fill="none" strokeLinecap="round" /></g>)}
    {[[-47, -30, 0], [43, -34, 1], [52, 30, 2], [-52, 36, 3]].map(([x, y, i]) => <path key={i} className="frame-blink" style={late(i, 0.8)} transform={at(x, y, i * 8 - 10)} d="M3-10L-7 5H0L-3 18 9 1H2L7-10Z" fill="#ffe25c" />)}
  </> },
  { id: 'mushroom', name: 'Pilzwald', draw: () => <>
    <Edge stroke="#4b3524" strokeWidth={6} /><Edge stroke="#6fae4b" strokeWidth={3} strokeDasharray="30 12" />
    {[[-42, 50, 1.15, '#e0433f'], [-20, 54, 0.7, '#b98352'], [44, 48, 1, '#e0433f'], [22, 55, 0.62, '#e0433f'], [-52, -44, 0.7, '#b98352']].map(([x, y, s, c], i) => <g key={i} transform={at(x as number, y as number, i * 5 - 9, s as number)}><path d="M-4 0H4L5 12H-5Z" fill="#f3e4cc" /><path d="M-15 1C-14-16 14-16 15 1Z" fill={c as string} />{[[-6, -6, 2.4], [4, -8, 2], [8, -2, 1.7]].map(([a, b, r], k) => <circle key={k} cx={a} cy={b} r={r} fill="#fff3e4" />)}</g>)}
    {[0, 1, 2, 3, 4].map(i => <circle key={i} className="frame-rise" style={late(i, 0.6)} cx={-50 + i * 25} cy={20 - i * 9} r={1.7} fill="#d9ff8a" />)}
  </> },
  { id: 'wings', name: 'Engel', draw: () => <>
    {[-1, 1].map(k => <g key={k} transform={`scale(${k} 1)`}><g className="frame-ear"><path d="M46-6C54-34 66-40 72-34 72-26 70-22 67-18 72-16 72-8 66-4 70 0 66 10 58 10 56 18 50 20 46 18Z" fill="#fff" stroke="#cfd9f2" strokeWidth={1.4} /><path d="M52-6C58-16 63-20 67-18M52 4C58-2 62-5 66-4" stroke="#cfd9f2" strokeWidth={1.4} fill="none" /></g></g>)}
    <Edge stroke="#fff" strokeWidth={6} /><Edge stroke="#ffe08a" strokeWidth={1.8} /><g className="frame-sway"><ellipse cy={-63} rx={24} ry={6} fill="none" stroke="#ffd257" strokeWidth={4} /><ellipse cy={-64} rx={24} ry={6} fill="none" stroke="#fff3c4" strokeWidth={1.2} /></g>
  </> },
]

/** Lays a frame around whatever square it holds. Small ones in lists stand still until the mouse is on them. */
export function AvatarFrame({ frame, discord, children, className = '', live }: { frame?: string | null; /** A decoration from Discord, which goes before our own frames. */ discord?: string | null; children: React.ReactNode; className?: string; live?: boolean }) {
  const [over, setOver] = useState(false)
  // Discord makes these for round faces.
  if (discord) return (
    <span className={`relative inline-block shrink-0 ${className}`} onMouseEnter={() => setOver(true)} onMouseLeave={() => setOver(false)}>
      <span className="block rounded-full overflow-hidden">{children}</span>
      <img src={`https://cdn.discordapp.com/avatar-decoration-presets/${discord}.png?size=160&passthrough=${!!live || over}`} alt="" draggable={false} className="absolute left-[-10%] top-[-10%] w-[120%] h-[120%] max-w-none pointer-events-none" />
    </span>
  )
  const look = frame ? FRAMES.find(f => f.id === frame) : null
  return (
    <span className={`relative inline-block shrink-0 ${className}`}>
      {children}
      {look && <svg viewBox="-72 -72 144 144" aria-hidden="true" className={`${live ? '' : 'frame-still'} absolute left-[-22%] top-[-22%] w-[144%] h-[144%] max-w-none pointer-events-none overflow-visible`}>{look.draw()}</svg>}
    </span>
  )
}

const PIECES: Record<string, { name: string; colors: string[]; path: string; up?: boolean }> = {
  petals: { name: 'Kirschblüten', colors: ['#ffc2dd', '#ff9cc6', '#ffe1ee'], path: 'M0-8C-7-3-6 5 0 8 6 5 7-3 0-8Z' },
  snow: { name: 'Schnee', colors: ['#ffffff', '#d6f0ff'], path: 'M-5 0A5 5 0 1 0 5 0 5 5 0 1 0-5 0Z' },
  hearts: { name: 'Herzen', colors: ['#ff4f8b', '#ff9dbf'], path: 'M0 8C-12-1-8-9-3-8-1-8 0-5 0-5 0-5 1-8 3-8 8-9 12-1 0 8Z', up: true },
  embers: { name: 'Funken', colors: ['#ffb02e', '#ff6a2b', '#ffe08a'], path: 'M0-4L4 0 0 4-4 0Z', up: true },
  stars: { name: 'Sterne', colors: ['#ffe9a0', '#ffffff', '#c4c8ff'], path: 'M0-9L2-2 9 0 2 2 0 9-2 2-9 0-2-2Z' },
  leaves: { name: 'Herbstlaub', colors: ['#e0762c', '#c9452b', '#f0b03c'], path: 'M0-9C6-6 7 1 1 8L0 10-1 8C-7 1-6-6 0-9Z' },
  bubbles: { name: 'Blasen', colors: ['#bdf1ff88', '#ffffff66', '#7fd4ff88'], path: 'M-8 0A8 8 0 1 0 8 0 8 8 0 1 0-8 0ZM-5-1A5 5 0 0 1-1-5L0-4A4 4 0 0 0-4 0Z', up: true },
  confetti: { name: 'Konfetti', colors: ['#ff4fab', '#3df2ff', '#ffd257', '#8a5cff', '#4fd18b'], path: 'M-3-6H3V6H-3Z' },
  rain: { name: 'Regen', colors: ['#8fc9ff', '#c9e6ff'], path: 'M-.7-9H.7V9H-.7Z' },
  blocks: { name: 'Blockregen', colors: ['#6fbf4a', '#8a5a36', '#9a9aa4', '#58d3e0'], path: 'M-6-6H6V6H-6Z' },
}
export const EFFECTS = Object.entries(PIECES).map(([id, p]) => ({ id, name: p.name }))

/** Falling or rising pieces over a whole box; the box needs `relative` and `overflow-hidden`. */
export function ProfileEffect({ effect }: { effect?: string | null }) {
  const kind = effect && Object.prototype.hasOwnProperty.call(PIECES, effect) ? PIECES[effect] : null
  if (!kind) return null
  return (
    <div aria-hidden="true" className="absolute inset-0 pointer-events-none overflow-hidden">
      {Array.from({ length: 26 }, (_, i) => {
        // Spread by the golden ratio: even, without looking like rows.
        const r = (i * 0.618034) % 1, q = (i * 0.754877) % 1
        return (
          <span key={i} className={kind.up ? 'effect-up' : 'effect-down'} style={{ left: `${r * 100}%`, animationDuration: `${7 + q * 7}s`, animationDelay: `${-q * 14 - r * 5}s` }}>
            <svg viewBox="-10 -10 20 20" width={8 + q * 12} height={8 + q * 12} style={{ opacity: 0.35 + r * 0.5 }}><path d={kind.path} fill={kind.colors[i % kind.colors.length]} /></svg>
          </span>
        )
      })}
    </div>
  )
}

/** Your own frame, remembered per account so the top bar has it before the server answers. */
const key = (name: string) => `frame:${name.toLowerCase()}`
export function rememberFrame(name: string, frame: string | null) {
  if ((localStorage.getItem(key(name)) ?? '') === (frame ?? '')) return
  localStorage.setItem(key(name), frame ?? '')
  window.dispatchEvent(new Event('own-frame'))
}
export function useOwnFrame(name: string | null): string | null {
  const [frame, setFrame] = useState<string | null>(null)
  useEffect(() => {
    const read = () => setFrame(name ? localStorage.getItem(key(name)) || null : null)
    read()
    window.addEventListener('own-frame', read)
    return () => window.removeEventListener('own-frame', read)
  }, [name])
  return frame
}
