import React from 'react'
import { ArrowUpRight, WifiOff } from 'lucide-react'
import { Page, PageHeader, EmptyState } from '../ui/Page'
import { BlossomLogo } from '../../theme/logoVariants'
import { useReleases, relativeDate, plainNotes } from '../../hooks/useReleases'

const api = (window as any).crystal

export function News() {
  const { loading, ok, items } = useReleases()
  const [newest, ...older] = items

  return (
    <Page>
      <PageHeader title="Neuigkeiten" description="Was sich in jeder Blossom-Version geändert hat." />

      {loading && (
        <div className="space-y-6">
          {[0, 1, 2].map(i => (
            <div key={i} className="animate-pulse">
              <div className="h-3 w-20 rounded bg-crystal-border mb-2.5" />
              <div className="h-4 w-56 rounded bg-crystal-border mb-2" />
              <div className="h-3 w-80 max-w-full rounded bg-crystal-border/60" />
            </div>
          ))}
        </div>
      )}

      {!loading && !ok && (
        <EmptyState icon={<WifiOff size={22} strokeWidth={1.75} />} title="Neuigkeiten konnten nicht geladen werden">
          GitHub ist gerade nicht erreichbar. Prüf deine Internetverbindung und öffne die Seite später erneut.
        </EmptyState>
      )}

      {!loading && ok && items.length === 0 && (
        <EmptyState title="Noch keine Versionen veröffentlicht" />
      )}

      {!loading && newest && (
        <article className="relative overflow-hidden rounded-[26px] nexora-backdrop p-9 mb-10">
          <BlossomLogo size={380} className="absolute -right-20 -top-24 opacity-[0.13] rotate-12 pointer-events-none" />
          <div className="relative">
            <p className="text-[14px] text-crystal-text/70">Neueste Version, {relativeDate(newest.publishedAt)}</p>
            <h2 className="nexora-display mt-1 text-[46px] leading-[1.05] text-crystal-text text-balance">{newest.title}</h2>
            <Notes body={newest.body} large />
            <button onClick={() => api?.openExternal(newest.url)} className="mt-6 crystal-btn bg-white/10 hover:bg-white/20 text-crystal-text text-[13px]">
              Auf GitHub ansehen <ArrowUpRight size={14} />
            </button>
          </div>
        </article>
      )}

      {!loading && older.length > 0 && (
        <ol>
          {older.map((release, i) => (
            <li key={release.id} className="grid grid-cols-[116px_24px_minmax(0,1fr)]">
              <time dateTime={release.publishedAt} className="pt-0.5 text-right text-[13px] text-crystal-muted">{relativeDate(release.publishedAt)}</time>
              <span aria-hidden className="relative flex justify-center">
                {i < older.length - 1 && <span className="absolute top-4 bottom-[-4px] w-px bg-crystal-border" />}
                <span className="relative mt-[7px] w-2.5 h-2.5 rounded-full bg-crystal-accent" />
              </span>
              <div className="pb-9 pl-2">
                <h2 className="text-[18px] leading-tight font-bold text-crystal-text">{release.title}</h2>
                <Notes body={release.body} />
                <button onClick={() => api?.openExternal(release.url)} className="mt-2.5 inline-flex items-center gap-1 text-[13px] text-crystal-muted hover:text-crystal-text transition-colors">
                  {release.tag} auf GitHub <ArrowUpRight size={13} />
                </button>
              </div>
            </li>
          ))}
        </ol>
      )}
    </Page>
  )
}

/** Points of a release as a real list, everything else as text. */
function Notes({ body, large }: { body: string; large?: boolean }) {
  const lines = plainNotes(body)
  if (!lines.length) return null
  return (
    <div className={`mt-3 space-y-1.5 leading-relaxed max-w-[68ch] ${large ? 'text-[16px] text-crystal-text/85' : 'text-[14px] text-crystal-muted'}`}>
      {lines.map((line, i) => line.startsWith('• ')
        ? <p key={i} className="flex gap-2.5"><span aria-hidden className="mt-[0.62em] w-1.5 h-1.5 shrink-0 rounded-full bg-crystal-accent" />{line.slice(2)}</p>
        : <p key={i}>{line}</p>)}
    </div>
  )
}
