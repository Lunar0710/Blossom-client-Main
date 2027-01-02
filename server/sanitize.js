'use strict'
/**
 * Everything a client sends about its looks, reduced to what is allowed.
 * The same limits the launcher applies when it writes loadout.json
 * (ipc.ts, cosmetics:syncLoadout), and rank checks on top, so a modified
 * client can neither send oversized shapes nor wear perks it doesn't have.
 */
const CAPES = require('./cape-ranks.json')
const { meetsRank, hasPerks } = require('./ranks')

const SLOTS = ['hat', 'bandana', 'mask', 'wings', 'backpack', 'aura', 'pet']
const ANCHORS = ['head', 'body', 'wing', 'pet']
const EMOTES = ['WAVE', 'CHEER', 'CLAP', 'DANCE', 'BOW', 'FACEPALM', 'POINT', 'SALUTE', 'SHRUG', 'THINK', 'LAUGH', 'SIT', 'TWIRL', 'SIX_SEVEN', 'DAB', 'FLOSS', 'GRIDDY', 'ROBOT', 'DISCO', 'GUITAR', 'HEADBANG', 'JACKS', 'PUSHUPS', 'SLEEP', 'CRY', 'CHICKEN', 'BACKFLIP', 'HANDSTAND', 'HEART', 'BOXING', 'KICK', 'ZOMBIE', 'PENGUIN', 'HELICOPTER', 'T_POSE', 'FLEX', 'NINJA', 'SUPERHERO', 'SWIM', 'MEDITATE', 'MOONWALK', 'CARTWHEEL', 'PLANE', 'CONDUCTOR', 'DRUMS', 'SNEEZE', 'SHIVER', 'RAGE', 'KISS', 'BEG', 'NOPE', 'NOD', 'WINDMILL', 'ARCHER', 'GOLF', 'HOOPS', 'HULA', 'SNOW_ANGEL', 'LASSO', 'MONKEY', 'SURF', 'FAINT', 'SCUBA', 'ORANGE', 'RIDER', 'SPRINKLER', 'SHUFFLE', 'LOSER', 'MACARENA', 'BREAKDANCE', 'TWIST', 'JUMP_ROPE', 'SQUATS', 'SPLITS', 'SELFIE', 'ENERGY', 'MATRIX', 'SAMURAI', 'BALLET', 'CRAB', 'CANCAN', 'BOWLING', 'SKATE', 'CATWALK', 'TSUNDERE', 'BLOOM', 'VAPE', 'PEACE', 'NEKO', 'TIPTOE', 'SKIP', 'SWAGGER', 'STAGGER', 'TREX', 'CONGA', 'SLOWMO', 'ROCKET', 'SPARKLER', 'FIREWORK', 'COFFEE', 'POPCORN', 'PHONE', 'KARAOKE', 'JUGGLE', 'AURA', 'KAZOTSKY', 'CHEF_KISS', 'PROPOSE', 'SNOWBALL', 'UMBRELLA', 'VIOLIN', 'MIC_DROP', 'TOAST', 'THRONE', 'FISHING', 'PAINT', 'LASER', 'HOMERUN', 'PIZZA', 'BOOMBOX', 'CARPET', 'READ', 'GRILL', 'YOYO', 'MAGIC', 'WEIGHTS', 'YANDERE', 'KUUDERE', 'DANDERE', 'DEREDERE', 'LOVE_LETTER', 'CHUUNI', 'OJOU', 'MAGICAL', 'MOE', 'SULK', 'IDOL_FAN', 'SENPAI', 'MINE', 'GAMER', 'CAMPFIRE', 'DJ', 'RAMEN', 'BUBBLE_TEA', 'BALLOONS', 'TNT', 'FROZEN', 'GRAVE', 'PANDA', 'PIANO', 'MONEY', 'DETECTIVE', 'TOTEM', 'BONES', 'CRYSTAL', 'HIMEDERE', 'MAID', 'BATH', 'BOX', 'TROMBONE', 'AIRHORN', 'FART', 'BURP', 'GOAT', 'VILLAGER', 'CREEPER', 'BRUH', 'CRICKETS', 'RIMSHOT', 'JUMPSCARE', 'SUS', 'GRASS', 'CLOWN', 'LAG', 'NPC', 'BRAIN', 'STONKS', 'DUCK', 'BANANA', 'TOILET', 'MEWING', 'CAT_VIBE', 'BONK', 'TABLE_FLIP', 'DRAMA', 'GHOST', 'ASCEND', 'POTATO', 'WORM', 'SPEEN', 'RAINCLOUD', 'COPIUM', 'SALT', 'CART', 'ROOMBA', 'CACTUS', 'MICROWAVE', 'ALARM', 'GOOSE', 'GG', 'UFO', 'MIME', 'STAIRS', 'CANNON', 'TRAIN', 'JETPACK', 'LOOTBOX', 'PUPPET', 'PEARL', 'SLIME', 'PHOENIX', 'ANGEL', 'VENDING', 'TREASURE', 'SNOWMAN', 'REVERSE', 'BLACK_HOLE', 'SHARK', 'TORNADO']
// 3D model cosmetics: a model id and its colour variant (a texture in the
// game's jar). Games that don't know a model draw the boxes sent with it.
const MODEL_ID = /^[a-z0-9_]{1,40}$/
const ITEM_ID = /^[a-z0-9-]{1,40}$/
const MAX_BOXES = 64

const isHex = v => typeof v === 'string' && /^#[0-9a-fA-F]{6}$/.test(v)
const num = (v, limit) => (typeof v === 'number' && Number.isFinite(v) ? Math.max(-limit, Math.min(limit, v)) : 0)

/**
 * A built-in cape id the player may wear, or null. Uploaded capes are never
 * passed on: only Crystal's own designs are shown to other players.
 * `gifts` are the ids the player was given one by one (cleanGifts).
 */
function cleanCape(id, rank, gifts = []) {
  if (typeof id !== 'string' || !Object.prototype.hasOwnProperty.call(CAPES, id)) return null
  const cape = CAPES[id]
  if (!cape.rank) return id
  if (cape.exact) return rank === 'owner' || rank === cape.rank ? id : null
  return meetsRank(rank, cape.rank) || gifts.includes(`cape:${id}`) ? id : null
}

const MAX_GIFTS = 300
/**
 * Cosmetics given to one player by name, whatever their rank: item ids, capes as "cape:<id>".
 * Null when the list isn't one. The capes that show a team rank can't be given: they belong to it.
 */
function cleanGifts(raw) {
  if (!Array.isArray(raw) || raw.length > MAX_GIFTS) return null
  const ok = raw.every(id => {
    if (typeof id !== 'string') return false
    if (!id.startsWith('cape:')) return ITEM_ID.test(id)
    const cape = id.slice(5)
    return Object.prototype.hasOwnProperty.call(CAPES, cape) && !CAPES[cape].exact
  })
  return ok ? [...new Set(raw)] : null
}

function cleanLoadout(items, rank) {
  const clean = {}
  if (!items || typeof items !== 'object') return clean
  for (const slot of SLOTS) {
    const item = items[slot]
    if (!item || typeof item !== 'object' || !isHex(item.color)) continue
    if (item.plusOnly && !hasPerks(rank)) continue
    const boxes = (Array.isArray(item.boxes) ? item.boxes : []).slice(0, MAX_BOXES).flatMap(raw => {
      if (!raw || !isHex(raw.color)) return []
      return [{
        x: num(raw.x, 32), y: num(raw.y, 32), z: num(raw.z, 32),
        w: Math.abs(num(raw.w, 32)), h: Math.abs(num(raw.h, 32)), d: Math.abs(num(raw.d, 32)),
        rz: num(raw.rz, 7), color: raw.color, glow: !!raw.glow,
      }]
    })
    clean[slot] = {
      color: item.color,
      secondary: isHex(item.secondary) ? item.secondary : null,
      variant: typeof item.variant === 'string' ? item.variant.slice(0, 32) : null,
      plusOnly: !!item.plusOnly,
      anchor: ANCHORS.includes(item.anchor) ? item.anchor : null,
      boxes,
    }
    if (typeof item.model === 'string' && MODEL_ID.test(item.model)) {
      clean[slot].model = item.model
      clean[slot].skin = typeof item.skin === 'string' && MODEL_ID.test(item.skin) ? item.skin : 'default'
    }
    if (typeof item.id === 'string' && ITEM_ID.test(item.id)) clean[slot].id = item.id
  }
  return clean
}

module.exports = { cleanCape, cleanLoadout, cleanGifts, EMOTES }
