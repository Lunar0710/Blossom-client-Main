import React from 'react'

export type LogoVariantId = 'facet-hex' | 'crystal-monogram' | 'shard-mark' | 'twin-shard-duel'

/** One petal of the Blossom mark, pointing up from the middle of a 100x100 box. */
export const PETAL = 'M50 47C44 40 33 30 36 17C37 11 42 7 45.5 5L50 11.5L54.5 5C58 7 63 11 64 17C67 30 56 40 50 47Z'

/** The mark: five notched cherry petals. */
export function Blossom(props: React.SVGProps<SVGGElement>) {
  return (
    <g {...props}>
      {[0, 72, 144, 216, 288].map(a => <path key={a} d={PETAL} transform={`rotate(${a} 50 50)`} />)}
    </g>
  )
}

/** The sign: the white flower on a tile in the theme's colour. */
export function BlossomTile({ size }: { size: number }) {
  return (
    <svg width={size} height={size} viewBox="-50 -50 100 100" aria-hidden="true" className="block">
      <rect x="-50" y="-50" width="100" height="100" rx="25" fill="rgb(var(--c-accent))" />
      <g transform="translate(0 2.5) scale(.76)" fill="rgb(var(--c-mark, var(--c-on-accent, var(--c-bg))))">
        {[0, 72, 144, 216, 288].map(a => (
          <path key={a} transform={`rotate(${a}) translate(0 -4) scale(.93 .95)`} d="M0-6C-12-12-22-26-17-38C-13-49 13-49 17-38C22-26 12-12 0-6Z" />
        ))}
        <circle r="6.5" />
      </g>
    </svg>
  )
}

/**
 * The four app icons to choose from, in the colour of the current theme.
 *
 * The ids are the old ones on purpose: they are stored in the settings, and
 * renaming them would reset everyone's chosen icon.
 * scripts/make-installer-art.cjs draws the same shapes into the icon files.
 */
export function LogoMark({ variant, size = 20 }: { variant: LogoVariantId; size?: number }) {
  if (variant === 'facet-hex') return <BlossomTile size={size} />
  const accent = 'rgb(var(--c-accent))'
  return (
    <svg width={size} height={size} viewBox="0 0 100 100" aria-hidden="true">
      {variant === 'crystal-monogram' ? (
        <path fillRule="evenodd" fill={accent} d="M22 14H56C71 14 79 22 79 33C79 41 75 46 68 48.5C77 51 82 57 82 66C82 79 73 86 57 86H22ZM38 27V43H54C60 43 63 40 63 35C63 30 60 27 54 27ZM38 55V73H56C62 73 66 70 66 64C66 58 62 55 56 55Z" />
      ) : variant === 'shard-mark' ? (
        <path d={PETAL} fill={accent} transform="translate(50 50) rotate(35) scale(2) translate(-50 -26)" />
      ) : (
        <Blossom fill="none" stroke={accent} strokeWidth={4.5} strokeLinejoin="round" />
      )}
    </svg>
  )
}
