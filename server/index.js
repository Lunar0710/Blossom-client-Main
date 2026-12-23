// POST {key, pc}: the first PC that uses a key gets it for good. Answers {ok} or {ok: false, why: "key" | "expired" | "other"}.
import { DurableObject } from 'cloudflare:workers'

const SIZES = { 2: 14, 3: 13 } // signed bytes per key version, see keys.py
const bytes = hex => Uint8Array.from(hex.match(/../g), x => parseInt(x, 16))
const say = (body, status = 200) => Response.json(body, { status })

export class Key extends DurableObject {
  // One object per key, and it handles one call at a time: two PCs cannot both be first.
  async claim(pc) {
    const owner = await this.ctx.storage.get('pc')
    if (!owner) await this.ctx.storage.put('pc', pc)
    return !owner || owner === pc
  }
}

export default {
  async fetch(request, env) {
    if (request.method !== 'POST') return say({ ok: true })
    let raw, pc
    try {
      const body = await request.json()
      pc = body.pc
      raw = Uint8Array.from(atob(body.key.replace(/^MH-/, '').replace(/-/g, '+').replace(/_/g, '/')), c => c.charCodeAt(0))
    } catch { return say({ ok: false, why: 'key' }, 400) }
    const size = SIZES[raw[0]]
    if (!size || raw.length !== size + 64 || !/^[A-Z2-7]{4}-[A-Z2-7]{4}$/.test(pc)) return say({ ok: false, why: 'key' }, 400)
    const data = raw.slice(0, size)
    const owner = await crypto.subtle.importKey('raw', bytes(env.PUBLIC), 'Ed25519', false, ['verify'])
    if (!await crypto.subtle.verify('Ed25519', owner, raw.slice(size), data)) return say({ ok: false, why: 'key' }, 400)
    const end = new DataView(data.buffer).getUint32(1)
    if (end && end * 1000 <= Date.now()) return say({ ok: false, why: 'expired' })
    const id = [...data].map(b => b.toString(16).padStart(2, '0')).join('')
    return await env.KEY.get(env.KEY.idFromName(id)).claim(pc) ? say({ ok: true }) : say({ ok: false, why: 'other' })
  }
}
