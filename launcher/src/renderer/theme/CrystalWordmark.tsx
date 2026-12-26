import React from 'react'
import { BlossomLogo } from './logoVariants'

/** The sign and the name next to it. */
export function CrystalWordmark({ size = 20, className = '' }: { size?: number; className?: string }) {
  return (
    <span
      role="img"
      aria-label="Blossom"
      className={`inline-flex items-center ${className}`}
      style={{ fontSize: size, lineHeight: 1, fontWeight: 600, letterSpacing: '-0.02em', gap: size * 0.5 }}
    >
      <BlossomLogo size={size * 1.4} />
      Blossom
    </span>
  )
}
