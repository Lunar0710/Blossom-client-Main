// The game's emotes (Emote.java) as TypeScript, so the launcher's figure moves exactly like in game.
// Run after changing an emote: node scripts/emotes.cjs
const fs = require('fs'), path = require('path')
const java = fs.readFileSync(path.join(__dirname, '../../client/src/main/java/dev/crystal/client/emote/Emote.java'), 'utf8').replace(/\r/g, '')
const sounds = fs.readFileSync(path.join(__dirname, '../../client/src/main/java/dev/crystal/client/emote/EmoteSounds.java'), 'utf8')
const ts = code => code
  .replace(/\bin\b/g, 'inn') // a word of its own in TypeScript
  .replace(/\(float\) ?/g, '').replace(/\(int\) (\w+)/g, 'Math.trunc($1)').replace(/\(int\) \(/g, 'Math.trunc(')
  .replace(/\bint\[\] (\w+) = \{([^}]*)\}/g, 'let $1 = [$2]')
  .replace(/Math\.floorMod\(([^,]+), (\d+)\)/g, '((($1) % $2) + $2) % $2')
  .replace(/(\d(?:\.\d+)?)f\b/g, '$1').replace(/\b(?:float|int|boolean) (?=\w+ = )/g, 'let ')
const out = []
for (const [, id, seconds, looping, body, props] of java.matchAll(/\n    (\w+)\("[^"]+", ([\d.]+)f, (true|false)\) \{\n        @Override void pose\(Rig r, float t\) \{\n([\s\S]*?)\n        \}\n(?:        @Override void props\(Props h, float t\) \{\n([\s\S]*?)\n        \}\n)?    \}[,;]/g)) {
  out.push(`  ${id}: { seconds: ${seconds}, looping: ${looping}, pose(r, t) {\n${ts(body).replace(/^ {8}/gm, '')}\n  }${props ? `, props(h, t) {\n${ts(props).replace(/^ {8}/gm, '')}\n  }` : ''} },`)
}
const helper = name => { const [, args, line, block] = new RegExp(`static float ${name}\\(([^)]*)\\) \\{(?:(.*)\\}|([\\s\\S]*?)\\n    \\})\\n`).exec(java); return `const ${name} = (${args.replace(/float (\w+)/g, '$1: number')}): number => {${ts(line ?? block)} }` }
const all = (java.match(/@Override void pose/g) || []).length
if (!out.length || out.length !== all) throw new Error(`${out.length} of ${all} emotes read`)
fs.writeFileSync(path.join(__dirname, '../src/renderer/data/emotes.generated.ts'), `// Written by scripts/emotes.cjs from the game's Emote.java. Don't edit.
/* eslint-disable */
import type { Props, Rig } from './emoteRig'

const PI = Math.PI
${['sin', 'ease', 'snap', 'lerp', 'jab', 'robot'].map(helper).join('\n')}

export const EMOTE_MOVES: Record<string, { seconds: number; looping: boolean; pose(r: Rig, t: number): void; props?(h: Props, t: number): void }> = {
${out.join('\n')}
}

/** The ones that can be heard in game. */
export const EMOTES_WITH_SOUND = new Set<string>(${JSON.stringify([...sounds.matchAll(/\bon\(Emote\.(\w+)/g)].map(m => m[1]))})
`)
console.log(out.length, 'emotes')
