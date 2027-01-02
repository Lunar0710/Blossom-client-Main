/**
 * The addresses behind the links of a profile. A profile only carries the name on each site (server/profile.js
 * checks it the same way), so a link can never lead anywhere but to these sites.
 */
const SITES: Record<string, [rule: RegExp, address: (name: string) => string]> = {
  discord: [/^[A-Za-z0-9-]{2,32}$/, n => `https://discord.gg/${n}`],
  youtube: [/^[A-Za-z0-9._-]{3,30}$/, n => `https://www.youtube.com/@${n}`],
  tiktok: [/^[A-Za-z0-9._]{2,24}$/, n => `https://www.tiktok.com/@${n}`],
  twitch: [/^[A-Za-z0-9_]{3,25}$/, n => `https://www.twitch.tv/${n}`],
  instagram: [/^[A-Za-z0-9._]{1,30}$/, n => `https://www.instagram.com/${n}`],
  x: [/^[A-Za-z0-9_]{1,15}$/, n => `https://x.com/${n}`],
  github: [/^[A-Za-z0-9-]{1,39}$/, n => `https://github.com/${n}`],
}

export function profileAddress(kind: unknown, name: unknown): string | null {
  const site = typeof kind === 'string' && Object.prototype.hasOwnProperty.call(SITES, kind) ? SITES[kind] : null
  return site && typeof name === 'string' && site[0].test(name) ? site[1](name) : null
}
