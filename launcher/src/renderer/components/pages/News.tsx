import React from 'react'
import { ArrowUpRight, WifiOff } from 'lucide-react'
import { Page, PageHeader, EmptyState } from '../ui/Page'
import { useReleases, relativeDate, plainNotes } from '../../hooks/useReleases'

const api = (window as any).crystal

export function News() {
  const { loading, ok, items } = useReleases()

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

      {!loading && items.length > 0 && (
        <ol className="space-y-3">
          {items.map((release, index) => (
            <li key={release.id} className={index === 0 ? 'relative overflow-hidden rounded-[20px] nexora-backdrop p-8 mb-8' : 'crystal-card px-6 py-5'}>
              <div className="flex items-baseline justify-between gap-6">
                <h2 className={`nexora-display text-crystal-text ${index === 0 ? 'text-[34px] leading-tight' : 'text-[18px]'}`}>{release.title}</h2>
                <span className="shrink-0 text-[14px] text-crystal-muted">{relativeDate(release.publishedAt)}</span>
              </div>
              {release.body.trim() && (
                <div className={`mt-2 space-y-1 leading-relaxed max-w-[68ch] ${index === 0 ? 'text-[15px] text-crystal-text/85' : 'text-[14px] text-crystal-muted'}`}>
                  {plainNotes(release.body).map((line, i) => <p key={i}>{line}</p>)}
                </div>
              )}
              <button
                onClick={() => api?.openExternal(release.url)}
                className="mt-3 inline-flex items-center gap-1 text-[13px] text-crystal-muted hover:text-crystal-text transition-colors"
              >
                {release.tag} auf GitHub <ArrowUpRight size={13} />
              </button>
            </li>
          ))}
        </ol>
      )}
    </Page>
  )
}
