import React from 'react'

/** One petal, pointing up from the middle (0/0). The installer draws the same one (setup/Setup.cs). */
export const PETAL = 'M0-6C-12-12-22-26-17-38C-13-49 13-49 17-38C22-26 12-12 0-6Z'

/** The logo: the flower from the installer, in the theme's colour. */
export function BlossomLogo({ size, className }: { size: number; className?: string }) {
  return (
    <svg width={size} height={size} viewBox="-50 -50 100 100" aria-hidden="true" className={`block ${className ?? ''}`} fill="rgb(var(--c-accent))">
      {[0, 72, 144, 216, 288].map(a => <path key={a} d={PETAL} transform={`rotate(${a}) translate(0 -4) scale(.93 .95)`} />)}
      <circle r="6.5" />
    </svg>
  )
}
