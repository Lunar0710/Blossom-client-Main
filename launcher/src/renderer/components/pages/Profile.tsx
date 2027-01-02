import React, { useEffect, useState, type FormEvent } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { ArrowLeft, Ban, Copy, Lock, MailPlus, MessageCircle, Pencil, RefreshCw, Search, Share2, Trash2, UserPlus } from 'lucide-react'
import { Page, PageHeader, Section, Field, Switch } from '../ui/Page'
import { ProfileCardPicture } from '../ui/ProfileCardPicture'
import { PlayerHead } from '../ui/PlayerHead'
import { AvatarFrame, ProfileEffect, FRAMES, EFFECTS, rememberFrame } from '../ui/AvatarFrame'
import { BANNERS, PLATES, NAME_STYLES, ProfileBanner, ProfileFace, NamePlate, StyledName, ServerTag, DiscordBadges, Note, discordPart, discordSince, day, type DiscordCard, type Part, type ProfileStyle } from '../ui/ProfileLooks'
import { RankBadge } from '../ui/RankBadge'
import { ProfileCardDialog } from '../ui/ProfileCardDialog'
import { JoinButton, STATUS_DOT, doing } from '../ui/FriendStatus'
import { useFriends } from '../../hooks/useFriends'
import { useOwnLook } from '../../hooks/useOwnLook'
import { notify } from '../../store/notificationStore'
import { DEFAULT_CARD, formatPlaytime, localCard, type SavedCard } from '../../data/profileCard'
import { LINK_KINDS, linkName, type LinkKind } from '../../data/profileLinks'
import { type RankId } from '../../data/ranks'

const api = (window as any).crystal
const MAX_BIO = 160

interface ProfileData extends ProfileStyle {
  bio: string; links: Record<string, string>; version: string | null; ownVersion: boolean
  showTime: boolean; playtimeMs: number; sessions: number; open: boolean
  discord: DiscordCard | null
  card?: SavedCard | null
}
type Style = ProfileStyle
interface Answer {
  ok?: boolean; error?: string; uuid?: string; name?: string; rank?: RankId | null; friend?: boolean
  status?: 'game' | 'launcher' | 'offline'; profile?: ProfileData | null; hidden?: boolean; team?: boolean; both?: string[]
}
const EMPTY: ProfileData = { bio: '', links: {}, version: null, ownVersion: false, showTime: true, playtimeMs: 0, sessions: 0, open: false, frame: null, effect: null, colors: null, banner: null, plate: null, nameStyle: null, show: ['name', 'avatar', 'banner', 'frame', 'plate', 'tag', 'badges'], note: '', emoji: null, pronouns: '', discord: null }

const Logo = ({ kind }: { kind: LinkKind }) => (
  <svg viewBox="0 0 24 24" width={17} height={17} fill={kind.color} aria-hidden="true" className="shrink-0"><path d={kind.logo} /></svg>
)

/** A player's page: yours at /profile (with editing), anyone else's at /profile/<name>. */
export function Profile() {
  const { who } = useParams()
  const navigate = useNavigate()
  const [me, setMe] = useState<{ username: string; type?: string } | null>(null)
  const [answer, setAnswer] = useState<Answer | null>(null)
  const [skin, setSkin] = useState<{ url: string | null; slim: boolean }>({ url: null, slim: false })
  const [stats, setStats] = useState<{ playtimeMs: number; sessions: number; version: string | null } | null>(null)
  const [edit, setEdit] = useState(false)
  const [card, setCard] = useState(false)
  // While editing, the card above shows what you are trying on.
  const [draft, setDraft] = useState<Style | null>(null)
  const [search, setSearch] = useState('')
  const [again, setAgain] = useState(0)

  useEffect(() => {
    api?.getProfile().then((p: { username: string; type?: string } | null) => setMe(p))
    api?.getStatsSummary?.().then((s: any) => s && setStats({ playtimeMs: s.playtimeMs, sessions: s.sessions, version: s.byVersion?.[0]?.name ?? null }))
  }, [])

  const own = !who || who.toLowerCase() === me?.username.toLowerCase()
  const look = useOwnLook(own)
  const { friends } = useFriends()

  useEffect(() => {
    let alive = true
    setAnswer(null); setEdit(false); setDraft(null)
    Promise.resolve(own ? api?.profileOwn?.() : api?.profileOf?.(who)).then((a: Answer) => { if (alive) setAnswer(a ?? { error: 'Keine Antwort vom Server.' }) })
      .catch(() => { if (alive) setAnswer({ error: 'Keine Antwort vom Server.' }) })
    return () => { alive = false }
  }, [who, own, again])

  const name = own ? me?.username ?? null : answer?.name ?? who ?? null
  useEffect(() => {
    let alive = true
    setSkin({ url: null, slim: false })
    if (name) api?.fetchSkin(name).then((r: { success: boolean; dataUrl?: string; slim?: boolean } | null) => { if (alive && r?.success) setSkin({ url: r.dataUrl ?? null, slim: !!r.slim }) })
    return () => { alive = false }
  }, [name])

  const saved = answer?.profile ?? null
  const cardLook = own ? (card ? null : localCard()) ?? DEFAULT_CARD : saved?.card ?? DEFAULT_CARD
  // A card made before it was part of the profile: others get it now, without the line typed only for a picture.
  useEffect(() => { if (own && saved && !saved.card && localStorage.getItem('cardStyle')) Promise.resolve(api?.profileCard?.({ ...localCard(), line: '' })).catch(() => {}) }, [own, saved])
  // Your own numbers show even before anything was saved, or while the server is away.
  const shown: ProfileData = own && !saved ? { ...EMPTY, playtimeMs: stats?.playtimeMs ?? 0, sessions: stats?.sessions ?? 0, version: stats?.version ?? null }
    : own && saved ? { ...saved, playtimeMs: Math.max(saved.playtimeMs, stats?.playtimeMs ?? 0), sessions: Math.max(saved.sessions, stats?.sessions ?? 0) }
      : saved ?? EMPTY
  const worn: ProfileData = { ...EMPTY, ...shown, ...draft }
  const dcName = discordPart(worn, 'name'), dcTag = discordPart(worn, 'tag')?.tag, dcBadges = discordPart(worn, 'badges')
  useEffect(() => { if (own && me && answer?.ok) rememberFrame(me.username, answer.profile?.frame ?? null) }, [own, me, answer])
  // The friends list knows it live, the server's answer only how it was when the page opened.
  const friend = own ? undefined : friends.find(f => f.uuid === answer?.uuid) ?? (answer?.friend && answer.status ? { uuid: answer.uuid!, status: answer.status, server: null } : undefined)
  const known = own || !!saved
  const links = LINK_KINDS.filter(k => shown.links[k.id])
  const offline = own && me?.type === 'offline'

  function find(e: FormEvent) {
    e.preventDefault()
    const n = search.trim()
    if (!/^\w{1,16}$/.test(n)) return notify({ type: 'error', message: 'Das ist kein Minecraft-Name.' })
    setSearch('')
    navigate(`/profile/${n}`)
  }

  async function openLink(kind: LinkKind) {
    const value = shown.links[kind.id]
    if (kind.id !== 'discord_name') { api?.profileOpen(kind.id, value); return }
    await navigator.clipboard.writeText(value)
    notify({ type: 'success', message: 'Discord-Name kopiert' })
  }

  async function empty() {
    if (!answer?.uuid || !window.confirm('Text und Links dieses Profils entfernen?')) return
    const r: Answer = await api?.profileClear(answer.uuid)
    if (r?.ok) setAgain(n => n + 1)
    else notify({ type: 'error', message: r?.error ?? 'Keine Antwort vom Server.' })
  }

  return (
    <Page>
      <PageHeader
        title={own ? 'Dein Profil' : 'Profil'}
        description={own ? 'So sehen dich deine Freunde in Blossom.' : undefined}
        actions={<>
          <form onSubmit={find} className="relative">
            <Search size={14} className="absolute left-3 top-1/2 -translate-y-1/2 text-crystal-muted pointer-events-none" />
            <input value={search} onChange={e => setSearch(e.target.value)} maxLength={16} placeholder="Spieler suchen" aria-label="Spieler suchen" spellCheck={false}
              className="crystal-input w-[190px] !pl-9 text-[13px]" />
          </form>
          {!own && <button onClick={() => navigate('/profile')} className="crystal-btn-ghost text-[13px]"><ArrowLeft size={14} /> Dein Profil</button>}
        </>}
      />

      <div className="crystal-card relative flex flex-wrap overflow-hidden"
        style={worn.colors ? { background: `linear-gradient(150deg, ${worn.colors[0]}73, ${worn.colors[1]}59 70%), rgb(var(--c-card))` } : undefined}>
        <ProfileEffect effect={worn.effect} />
        {name && <ProfileCardPicture look={cardLook} figure={look} skinDataUrl={skin.url} slim={skin.slim}
          data={{ username: name, rank: answer?.rank ?? null, capeUrl: look.capeUrl ?? null, capeName: look.capeName ?? null, version: shown.version,
            playtimeMs: known && shown.showTime ? shown.playtimeMs : null, sessions: known && shown.showTime ? shown.sessions : null }} />}
        <div className="relative flex-1 min-w-[320px] flex flex-col" style={worn.colors ? { '--c-muted': '222 216 224' } as React.CSSProperties : undefined}>
        <ProfileBanner of={worn} className="h-[72px]" />
        <div className="flex-1 p-7 flex flex-col gap-6">
          <div className={`flex items-center gap-7 ${worn.frame || discordPart(worn, 'frame') ? 'pl-3.5 pt-3.5' : ''}`}>
          <ProfileFace name={name} of={worn} size={76} />
          <div className="min-w-0">
            <div className="flex items-center gap-3 flex-wrap">
              <h2 className="nexora-display text-[32px] leading-tight break-all"><StyledName name={name ?? '…'} rank={answer?.rank} style={worn.nameStyle} /></h2>
              <RankBadge rank={answer?.rank} size="md" />
              {dcTag && <ServerTag tag={dcTag} />}
              {dcBadges && <DiscordBadges of={dcBadges} />}
            </div>
            {(dcName || worn.pronouns) && <p translate="no" className="mt-1 text-[14px] text-crystal-muted">{[dcName && (dcName.user ? `${dcName.name} (@${dcName.user})` : dcName.name), worn.pronouns].filter(Boolean).join(', ')}</p>}
            <Note of={worn} className="mt-2 max-w-full px-3 py-1.5 rounded-[10px] bg-black/25 text-[14px] text-crystal-text" />
            {friend && <p className={`mt-1.5 flex items-center gap-2 text-[14px] ${friend.status === 'game' ? 'text-crystal-success' : 'text-crystal-muted'}`}><span aria-hidden="true" className={`h-2.5 w-2.5 shrink-0 rounded-full ${STATUS_DOT[friend.status]}`} />{doing(friend)}</p>}
            {/* Someone's own words stay as they wrote them. */}
            {shown.bio && <p translate="no" className="mt-3 text-[15px] text-crystal-text max-w-[56ch] break-words">{shown.bio}</p>}
          </div>
          </div>

          {answer?.error && (
            <div className="flex items-center gap-3 text-[14px] text-crystal-muted">
              <span>{offline ? 'Ein Profil für andere gibt es nur mit einem Microsoft-Konto.' : answer.error}</span>
              {!offline && <button onClick={() => setAgain(n => n + 1)} className="crystal-btn-ghost text-[13px]"><RefreshCw size={13} /> Erneut</button>}
            </div>
          )}
          {answer?.hidden && <p className="flex items-center gap-2 text-[14px] text-crystal-muted"><Lock size={15} /> Dieses Profil sehen nur Freunde.</p>}
          {answer?.ok && !own && !answer.hidden && !saved && <p className="text-[14px] text-crystal-muted max-w-[56ch]">{`${name} hat noch kein Profil angelegt. Sobald es eins gibt, siehst du hier Spielzeit, Lieblingsversion und Links.`}</p>}

          {(own || saved) && (
            <dl className="flex flex-wrap gap-x-10 gap-y-4">
              {shown.showTime && !cardLook.show.includes('playtime') && <Fact label="Spielzeit" value={formatPlaytime(shown.playtimeMs)} />}
              {shown.showTime && !cardLook.show.includes('sessions') && <Fact label="Spielrunden" value={String(shown.sessions)} />}
              {!(shown.version && cardLook.show.includes('version')) && <Fact label="Lieblingsversion" value={shown.version ?? 'Noch keine'} />}
              {dcName && <Fact label="Auf Discord seit" value={day(discordSince(dcName.id))} />}
              {dcName?.joined && <Fact label="Im Blossom-Discord seit" value={day(dcName.joined)} />}
            </dl>
          )}

          {!!answer?.both?.length && (
            <div>
              <p className="text-[13px] text-crystal-muted">Gemeinsame Freunde</p>
              <div className="mt-2 flex flex-wrap gap-2">{answer.both.map(n => (
                <button key={n} onClick={() => navigate(`/profile/${n}`)} className="inline-flex items-center gap-2 h-9 pl-1.5 pr-3 rounded-[10px] bg-white/[0.05] text-[13px] text-crystal-text hover:bg-white/[0.1]"><PlayerHead name={n} size={24} className="!rounded-[7px]" /><span translate="no">{n}</span></button>
              ))}</div>
            </div>
          )}

          {links.length > 0 && (
            <div className="flex flex-wrap gap-2">
              {links.map(k => (
                <button key={k.id} onClick={() => openLink(k)} title={k.label}
                  className="inline-flex items-center gap-2 h-9 px-3 rounded-[10px] bg-white/[0.05] text-[13px] text-crystal-text hover:bg-white/[0.1]">
                  <Logo kind={k} />
                  <span translate="no" className="max-w-[180px] truncate">{k.id === 'discord' ? 'Discord' : shown.links[k.id]}</span>
                  {k.id === 'discord_name' && <Copy size={12} className="text-crystal-muted" />}
                </button>
              ))}
            </div>
          )}

          <div className="mt-auto flex flex-wrap gap-2">
            {friend && <JoinButton of={friend} className="crystal-btn-primary text-[13px]" />}
            {friend && <button onClick={() => navigate(`/friends?chat=${friend.uuid}`)} className="crystal-btn-ghost text-[13px]"><MessageCircle size={14} /> Nachricht</button>}
            {friend && friend.status !== 'offline' && <button onClick={() => { api?.socialSend({ t: 'invite', to: friend.uuid }); navigate(`/friends?chat=${friend.uuid}`) }}
              className="crystal-btn-ghost text-[13px]" title="Auf den Server einladen, auf dem du gerade spielst"><MailPlus size={14} /> Einladen</button>}
            {answer?.ok && !own && !friend && name && <button onClick={() => { api?.socialSend({ t: 'friend-add', name }); navigate('/friends') }} className="crystal-btn-primary text-[13px]"><UserPlus size={14} /> Freund hinzufügen</button>}
            {own && answer?.ok && !edit && <button onClick={() => setEdit(true)} className="crystal-btn-primary text-[13px]"><Pencil size={14} /> {saved ? 'Bearbeiten' : 'Profil anlegen'}</button>}
            {own && name && <button onClick={() => setCard(true)} className="crystal-btn-ghost text-[13px]"><Share2 size={14} /> Karte ändern oder teilen</button>}
            {answer?.team && saved && <button onClick={empty} className="crystal-btn-ghost text-[13px]"><Trash2 size={14} /> Text und Links entfernen</button>}
          </div>
        </div>
        </div>
      </div>

      {own && edit && (
        <Editor start={{ ...EMPTY, ...saved }} rank={answer?.rank ?? null} onDiscord={p => setAnswer(a => ({ ...a, profile: p }))} name={me?.username ?? null} autoVersion={stats?.version ?? null} onStyle={setDraft} onCancel={() => { setEdit(false); setDraft(null) }}
          onSaved={p => { setAnswer(a => ({ ...a, profile: p })); setEdit(false); setDraft(null) }} />
      )}
      {card && name && (
        <ProfileCardDialog data={{ username: name, rank: answer?.rank ?? null, capeUrl: look.capeUrl ?? null, capeName: look.capeName ?? null, skinDataUrl: skin.url, slim: skin.slim, version: shown.version }}
          figure={look} onClose={() => setCard(false)} />
      )}
    </Page>
  )
}

const COLORS: [string, string][] = [['#ff4fab', '#5a1040'], ['#ff7a3d', '#a3122f'], ['#ffd257', '#a3560c'], ['#4fd18b', '#0f4f5a'], ['#4fb8ff', '#2a2f9e'], ['#a36bf2', '#3a1163'], ['#ff9ec4', '#8fd8ff'], ['#e6e6ee', '#3c3c4a']]

const Fact = ({ label, value }: { label: string; value: string }) => (
  <div>
    <dt className="text-[13px] text-crystal-muted">{label}</dt>
    <dd className="mt-0.5 text-[20px] font-semibold text-crystal-text tabular">{value}</dd>
  </div>
)

const PARTS: [Part, string, (d: DiscordCard) => boolean][] = [
  ['name', 'Name und seit wann', () => true], ['avatar', 'Bild', d => !!d.avatar], ['banner', 'Banner', d => !!d.banner || !!d.color], ['frame', 'Avatar-Deko', d => !!d.deco],
  ['plate', 'Namensschild', d => !!d.plate], ['tag', 'Server-Tag', d => !!d.tag], ['badges', 'Abzeichen', d => d.flags > 0 || d.boost],
]
const EMOJIS = ['🌸', '🎮', '⚔️', '🏹', '🛡️', '⛏️', '💎', '🔥', '❄️', '⚡', '🌙', '⭐', '🍒', '🍕', '🎧', '📚', '😴', '😎', '😂', '🥺', '💀', '👑', '🐱', '🦊']
const pick = (on: boolean) => `rounded-[12px] text-[12.5px] ${on ? 'bg-crystal-accent/[0.18] text-crystal-text' : 'bg-white/[0.03] text-crystal-muted hover:bg-white/[0.07] hover:text-crystal-text'}`

function Editor({ start, rank, onDiscord, name, autoVersion, onStyle, onCancel, onSaved }: { start: ProfileData; rank: RankId | null; onDiscord: (p: ProfileData) => void; name: string | null; autoVersion: string | null; onStyle: (s: Style) => void; onCancel: () => void; onSaved: (p: ProfileData) => void }) {
  const [bio, setBio] = useState(start.bio)
  const [links, setLinks] = useState<Record<string, string>>(start.links)
  const [ownVersion, setOwnVersion] = useState(start.ownVersion)
  const [version, setVersion] = useState(start.version ?? '')
  const [showTime, setShowTime] = useState(start.showTime)
  const [open, setOpen] = useState(start.open)
  const [busy, setBusy] = useState(false)
  const [style, setStyle] = useState<Style>(() => { const { frame, effect, colors, banner, plate, nameStyle, show, note, emoji, pronouns } = start; return { frame, effect, colors, banner, plate, nameStyle, show, note, emoji, pronouns } })
  const [linking, setLinking] = useState(false)
  const dc = start.discord
  useEffect(() => onStyle(style), [style])

  const wrong = LINK_KINDS.filter(k => links[k.id]?.trim() && !linkName(k, links[k.id]))
  const badVersion = ownVersion && !/^[A-Za-z0-9][A-Za-z0-9. _-]{0,23}$/.test(version.trim())

  async function link(on: boolean) {
    setLinking(true)
    const r: Answer | null = await Promise.resolve(api?.profileDiscord(on)).catch(() => null)
    setLinking(false)
    if (!r?.ok || !r.profile) return notify({ type: 'error', message: r?.error ?? 'Keine Antwort vom Server.' })
    onDiscord(r.profile)
    notify({ type: 'success', message: on ? 'Dein Discord-Profil ist drin' : 'Discord-Profil entfernt' })
  }

  async function save() {
    setBusy(true)
    const names = Object.fromEntries(LINK_KINDS.map(k => [k.id, linkName(k, links[k.id] ?? '')]).filter(([, v]) => v))
    const r: Answer | null = await Promise.resolve(api?.profileSave({ card: localCard(), bio, links: names, ownVersion, version: ownVersion ? version.trim() : null, showTime, open, ...style })).catch(() => null)
    setBusy(false)
    if (!r?.ok || !r.profile) return notify({ type: 'error', message: r?.error ?? 'Keine Antwort vom Server.' })
    notify({ type: 'success', message: 'Profil gespeichert' })
    onSaved(r.profile)
  }

  return (
    <div className="mt-8">
      <Section title="Discord" description="Bild, Banner, Avatar-Deko, Namensschild, Server-Tag und Abzeichen kommen direkt von deinem Discord-Profil und bleiben aktuell. Wer dein Blossom-Profil sieht, sieht dann auch dein Discord-Konto.">
        <Field label={dc ? 'Verbunden' : 'Discord-Profil übernehmen'} hint={dc ? (dc.user ? `@${dc.user}` : dc.name) : 'Genommen wird das Konto, mit dem du dich für Early Access angemeldet hast.'}>
          <div className="flex gap-2">
            {dc && <button onClick={() => link(false)} disabled={linking} className="crystal-btn-ghost text-[13px] disabled:opacity-50">Entfernen</button>}
            <button onClick={() => link(true)} disabled={linking} className="crystal-btn-primary text-[13px] disabled:opacity-50">{linking ? 'Einen Moment…' : dc ? 'Neu laden' : 'Übernehmen'}</button>
          </div>
        </Field>
        {dc && (
          <Field label="Das zeigen" stacked>
            <div className="flex flex-wrap gap-2" role="group" aria-label="Das zeigen">
              {PARTS.filter(([, , has]) => has(dc)).map(([id, label]) => { const on = style.show.includes(id); return (
                <button key={id} aria-pressed={on} onClick={() => setStyle(s => ({ ...s, show: on ? s.show.filter(x => x !== id) : [...s.show, id] }))} className={`h-9 px-3.5 ${pick(on)}`}>{label}</button>
              ) })}
            </div>
          </Field>
        )}
      </Section>

      <Section title="Aussehen" description="Den Rahmen sehen deine Freunde auch in ihrer Freundesliste.">
        <Field label="Rahmen" stacked>
          <div className="grid grid-cols-[repeat(auto-fill,minmax(104px,1fr))] gap-2" role="group" aria-label="Rahmen">
            {[null, ...FRAMES].map(f => (
              <button key={f?.id ?? 'none'} onClick={() => setStyle(s => ({ ...s, frame: f?.id ?? null }))} aria-pressed={style.frame === (f?.id ?? null)}
                className={`flex flex-col items-center gap-3 pt-5 pb-2.5 rounded-[12px] text-[12.5px] ${style.frame === (f?.id ?? null) ? 'bg-crystal-accent/[0.18] text-crystal-text' : 'bg-white/[0.03] text-crystal-muted hover:bg-white/[0.07] hover:text-crystal-text'}`}>
                <AvatarFrame frame={f?.id}><PlayerHead name={name} size={48} className="!rounded-[13px]" /></AvatarFrame>
                {f?.name ?? 'Ohne'}
              </button>
            ))}
          </div>
        </Field>
        <Field label="Banner" stacked>
          <div className="grid grid-cols-[repeat(auto-fill,minmax(168px,1fr))] gap-2" role="group" aria-label="Banner">
            {[null, ...BANNERS].map(b => { const on = style.banner === (b?.id ?? null); return (
              <button key={b?.id ?? 'none'} onClick={() => setStyle(s => ({ ...s, banner: b?.id ?? null }))} aria-pressed={on} className={`p-1.5 pb-2 ${pick(on)}`}>
                {b ? <svg viewBox="0 0 600 200" preserveAspectRatio="xMidYMid slice" aria-hidden="true" className="frame-still block w-full h-[58px] rounded-[8px] mb-1.5">{b.draw()}</svg> : <span className="grid place-items-center h-[58px] mb-1.5 rounded-[8px] bg-white/[0.04]"><Ban size={16} /></span>}
                {b?.name ?? 'Ohne'}
              </button>
            ) })}
          </div>
        </Field>
        <Field label="Namensschild" hint="Liegt in der Freundesliste hinter deinem Namen." stacked>
          <div className="grid grid-cols-[repeat(auto-fill,minmax(190px,1fr))] gap-2" role="group" aria-label="Namensschild">
            {[null, ...PLATES].map(b => { const on = style.plate === (b?.id ?? null); return (
              <button key={b?.id ?? 'none'} onClick={() => setStyle(s => ({ ...s, plate: b?.id ?? null }))} aria-pressed={on} title={b?.name ?? 'Ohne'}
                className={`relative overflow-hidden flex items-center gap-2.5 h-[48px] px-2.5 rounded-[12px] text-left ${on ? 'ring-2 ring-crystal-accent' : 'hover:ring-2 hover:ring-white/20'} ${b ? '' : 'bg-white/[0.04]'}`}>
                <NamePlate plate={b?.id} />
                <PlayerHead name={name} size={28} className="relative !rounded-[8px]" />
                <span className="relative min-w-0"><span className="block truncate text-[13px] font-medium"><StyledName name={name} rank={rank} style={style.nameStyle} /></span><span className="block text-[11.5px] text-white/75">{b?.name ?? 'Ohne'}</span></span>
              </button>
            ) })}
          </div>
        </Field>
        <Field label="Namens-Effekt" hint="Ohne steht dein Name in der Farbe deines Rangs da." stacked>
          <div className="grid grid-cols-[repeat(auto-fill,minmax(150px,1fr))] gap-2" role="group" aria-label="Namens-Effekt">
            {[null, ...NAME_STYLES].map(b => { const on = style.nameStyle === (b?.id ?? null); return (
              <button key={b?.id ?? 'none'} onClick={() => setStyle(s => ({ ...s, nameStyle: b?.id ?? null }))} aria-pressed={on} className={`px-3 py-2.5 min-w-0 ${pick(on)}`}>
                <StyledName name={name} rank={rank} style={b?.id} className="block truncate text-[16px] font-semibold" /><span className="block mt-0.5">{b?.name ?? 'Ohne'}</span>
              </button>
            ) })}
          </div>
        </Field>
        <Field label="Farben" stacked>
          <div className="flex flex-wrap items-center gap-2">
            {[null, ...COLORS].map((c, i) => {
              const on = c ? style.colors?.join() === c.join() : !style.colors
              return (
                <button key={i} onClick={() => setStyle(s => ({ ...s, colors: c }))} aria-pressed={on} aria-label={c ? `Farbverlauf ${i}` : 'Ohne'}
                  className={`w-9 h-9 rounded-[10px] ${on ? 'ring-2 ring-white/80' : 'hover:ring-2 hover:ring-white/30'} ${c ? '' : 'bg-white/[0.06] text-crystal-muted grid place-items-center'}`}
                  style={c ? { background: `linear-gradient(150deg, ${c[0]}, ${c[1]})` } : undefined}>{!c && <Ban size={15} />}</button>
              )
            })}
            <span className="ml-2 text-[13px] text-crystal-muted">Eigene</span>
            {[0, 1].map(n => (
              <input key={n} type="color" aria-label={n ? 'Zweite Farbe' : 'Erste Farbe'} value={(style.colors ?? COLORS[0])[n]}
                onChange={e => { const v = e.target.value; setStyle(s => { const c: [string, string] = [...(s.colors ?? COLORS[0])]; c[n] = v; return { ...s, colors: c } }) }}
                className="w-9 h-9 p-0 border-0 bg-transparent cursor-pointer" />
            ))}
          </div>
        </Field>
        <Field label="Effekt" stacked>
          <div className="flex flex-wrap gap-2" role="group" aria-label="Effekt">
            {[null, ...EFFECTS].map(f => (
              <button key={f?.id ?? 'none'} onClick={() => setStyle(s => ({ ...s, effect: f?.id ?? null }))} aria-pressed={style.effect === (f?.id ?? null)}
                className={`h-9 px-3.5 rounded-[10px] text-[13px] ${style.effect === (f?.id ?? null) ? 'bg-crystal-accent/[0.18] text-crystal-text' : 'bg-white/[0.03] text-crystal-muted hover:text-crystal-text'}`}>{f?.name ?? 'Ohne'}</button>
            ))}
          </div>
        </Field>
      </Section>

      <Section title="Über dich">
        <Field label="Status" hint="Steht in der Freundesliste unter deinem Namen." stacked>
          <div className="flex gap-2">
            <span className="grid place-items-center w-11 shrink-0 rounded-[10px] bg-white/[0.05] text-[18px]" aria-hidden="true">{style.emoji ?? ''}</span>
            <input value={style.note} onChange={e => { const v = e.target.value; setStyle(s => ({ ...s, note: v })) }} maxLength={60} aria-label="Status" placeholder="Heute nur Crystal PvP" className="crystal-input flex-1 text-[14px]" />
          </div>
          <div className="mt-2 flex flex-wrap gap-1" role="group" aria-label="Emoji">
            {[null, ...EMOJIS].map(x => <button key={x ?? 'none'} onClick={() => setStyle(s => ({ ...s, emoji: x }))} aria-pressed={style.emoji === x} aria-label={x ?? 'Ohne'} className={`w-9 h-9 grid place-items-center !text-[17px] ${pick(style.emoji === x)}`}>{x ?? <Ban size={14} />}</button>)}
          </div>
        </Field>
        <Field label="Pronomen"><input value={style.pronouns} onChange={e => { const v = e.target.value; setStyle(s => ({ ...s, pronouns: v })) }} maxLength={24} aria-label="Pronomen" className="crystal-input w-[180px] text-[13px]" /></Field>
        <Field label="Text" hint="Ein oder zwei Sätze, die unter deinem Namen stehen." stacked>
          <textarea value={bio} onChange={e => setBio(e.target.value)} maxLength={MAX_BIO} rows={2} aria-label="Text" className="crystal-input w-full resize-none text-[14px]" />
          <p className="mt-1 text-[12px] text-crystal-muted text-right tabular">{bio.length}/{MAX_BIO}</p>
        </Field>
        <Field label="Eigene Lieblingsversion" hint={autoVersion ? `Sonst steht dort die Version, die du am meisten spielst: ${autoVersion}` : 'Sonst steht dort die Version, die du am meisten spielst.'}>
          <div className="flex items-center gap-3">
            {ownVersion && <input value={version} onChange={e => setVersion(e.target.value)} maxLength={24} placeholder="1.8.9" aria-label="Lieblingsversion" aria-invalid={badVersion} className="crystal-input w-[130px] text-[13px]" />}
            <Switch checked={ownVersion} onChange={setOwnVersion} label="Eigene Lieblingsversion" />
          </div>
        </Field>
      </Section>

      <Section title="Deine Links" description="Name oder ganze Adresse einfügen. Leere Felder tauchen im Profil nicht auf.">
        <div className="grid sm:grid-cols-2 gap-x-6 gap-y-4 p-5">
          {LINK_KINDS.map(k => {
            const bad = wrong.includes(k)
            return (
              <label key={k.id} className="block">
                <span className="flex items-center gap-2 mb-1.5 text-[13px] font-medium text-crystal-text"><Logo kind={k} /> {k.label}</span>
                <input value={links[k.id] ?? ''} onChange={e => setLinks(l => ({ ...l, [k.id]: e.target.value }))} placeholder={k.example} maxLength={120} spellCheck={false} aria-invalid={bad}
                  className="crystal-input w-full text-[13px]" />
                {bad && <span className="block mt-1 text-[12px] text-red-400">{`Das passt nicht zu ${k.label}.`}</span>}
              </label>
            )
          })}
        </div>
      </Section>

      <Section title="Wer sieht was">
        <Field label="Spielzeit zeigen"><Switch checked={showTime} onChange={setShowTime} label="Spielzeit zeigen" /></Field>
        <Field label="Für alle sichtbar" hint="Aus: nur deine Freunde und das Blossom-Team sehen dein Profil. An: jeder mit Blossom kann es über deinen Namen finden.">
          <Switch checked={open} onChange={setOpen} label="Für alle sichtbar" />
        </Field>
      </Section>

      <div className="flex justify-end gap-2">
        <button onClick={onCancel} className="crystal-btn-ghost text-[13px]">Abbrechen</button>
        <button onClick={save} disabled={busy || wrong.length > 0 || badVersion} className="crystal-btn-primary text-[13px] disabled:opacity-50">{busy ? 'Speichert…' : 'Speichern'}</button>
      </div>
    </div>
  )
}
