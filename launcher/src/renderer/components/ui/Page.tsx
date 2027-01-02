import React from 'react'
import { BlossomLogo } from '../../theme/logoVariants'

/** Standard page frame: one max width, one set of margins, used by every route. */
export function Page({ children, wide }: { children: React.ReactNode; wide?: boolean }) {
  return (
    <div className={`mx-auto px-8 pt-3 pb-14 ${wide ? 'max-w-[1400px]' : 'max-w-5xl'}`}>
      {children}
    </div>
  )
}

export function PageHeader({ title, description, actions }: {
  title: string
  description?: React.ReactNode
  actions?: React.ReactNode
}) {
  return (
    <header className="flex items-end justify-between gap-6 mb-7">
      <div className="min-w-0">
        <h1 className="nexora-display text-[38px] leading-[1.1] text-crystal-text">{title}</h1>
        {description && <p className="mt-2 text-[15px] text-crystal-muted max-w-[60ch]">{description}</p>}
      </div>
      {actions && <div className="flex items-center gap-2 shrink-0">{actions}</div>}
    </header>
  )
}

/** A titled group of related controls — a heading and a surface, nothing decorative. */
export function Section({ title, description, children, actions, words }: {
  title: string
  description?: React.ReactNode
  children: React.ReactNode
  actions?: React.ReactNode
  /** More words the settings search finds it by. */
  words?: string
}) {
  return (
    <section data-settings={words ?? ''} className="mb-8">
      <div className="flex items-baseline justify-between gap-4 mb-3 px-0.5">
        <div>
          <h2 className="nexora-display text-[19px] text-crystal-text">{title}</h2>
          {description && <p className="text-[14px] text-crystal-muted mt-1 max-w-[65ch]">{description}</p>}
        </div>
        {actions}
      </div>
      <div className="crystal-card divide-y divide-crystal-border">{children}</div>
    </section>
  )
}

/** One setting: label + optional hint on the left, control on the right. */
export function Field({ label, hint, children, stacked, words }: {
  label: string
  hint?: React.ReactNode
  children: React.ReactNode
  stacked?: boolean
  /** More words the settings search finds it by. */
  words?: string
}) {
  if (stacked) {
    return (
      <div data-setting={words ?? ''} className="px-5 py-4">
        <p className="text-[15px] font-medium text-crystal-text">{label}</p>
        {hint && <p className="text-[13px] text-crystal-muted mt-0.5 max-w-[65ch]">{hint}</p>}
        <div className="mt-2.5">{children}</div>
      </div>
    )
  }
  return (
    <div data-setting={words ?? ''} className="flex items-center justify-between gap-8 px-5 py-4">
      <div className="min-w-0">
        <p className="text-[15px] font-medium text-crystal-text">{label}</p>
        {hint && <p className="text-[13px] text-crystal-muted mt-0.5 max-w-[55ch]">{hint}</p>}
      </div>
      <div className="shrink-0">{children}</div>
    </div>
  )
}

export function Switch({ checked, onChange, label }: { checked: boolean; onChange: (v: boolean) => void; label?: string }) {
  return (
    <button
      role="switch"
      aria-checked={checked}
      aria-label={label}
      onClick={() => onChange(!checked)}
      className={`relative w-[42px] h-6 rounded-full nexora-ease ${checked ? 'bg-crystal-accent' : 'bg-crystal-border'}`}
    >
      {/* White, except where the accent itself is white (Void) and the knob would vanish. */}
      <span
        className={`absolute top-[3px] left-[3px] w-[18px] h-[18px] rounded-full nexora-ease ${checked ? 'translate-x-[18px]' : ''}`}
        style={{ background: checked ? 'rgb(var(--c-knob, 255 255 255))' : 'rgb(var(--c-muted))' }}
      />
    </button>
  )
}

export function EmptyState({ icon, title, children, action }: {
  icon?: React.ReactNode
  title: string
  children?: React.ReactNode
  action?: React.ReactNode
}) {
  return (
    <div className="flex flex-col items-center text-center px-6 py-16">
      <div className="relative mb-5 grid place-items-center">
        <BlossomLogo size={92} className="opacity-20" />
        {icon && <span className="absolute text-crystal-text [&>svg]:w-7 [&>svg]:h-7">{icon}</span>}
      </div>
      <p className="nexora-display text-[20px] text-crystal-text">{title}</p>
      {children && <div className="text-[14px] text-crystal-muted mt-1.5 max-w-[46ch]">{children}</div>}
      {action && <div className="mt-5">{action}</div>}
    </div>
  )
}
