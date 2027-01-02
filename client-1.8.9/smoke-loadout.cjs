// The test on GitHub: puts something on as the launcher would. node smoke-loadout.cjs <root>
const fs = require('fs'), path = require('path')
const root = process.argv[2], assets = path.join(__dirname, '../client/src/main/resources/assets/crystal')
const item = (model, more) => ({ color: '#FF4FA3', secondary: '#FFD1E6', variant: null, plusOnly: true, anchor: '', boxes: [], model, skin: JSON.parse(fs.readFileSync(path.join(assets, 'cosmetics/models', model + '.json'))).variants[0], ...more })
fs.mkdirSync(path.join(root, 'cosmetics'), { recursive: true })
fs.mkdirSync(path.join(root, 'config'), { recursive: true })
fs.writeFileSync(path.join(root, 'cosmetics/loadout.json'), JSON.stringify({
  hat: item('cherry_wreath'), wings: item('cherry_wings'), pet: item('pet_bee'),
  aura: { color: '#FF4FA3', secondary: '#FFD1E6', variant: 'petals', plusOnly: true, boxes: [], model: 'au_blossom', skin: 'default' }
}))
fs.writeFileSync(path.join(root, 'config/profile.json'), '{"perks":true}')
// A cape of two frames, drawn here: a stripe that jumps from the top to the bottom.
const zlib = require('zlib'), rows = []
for (let y = 0; y < 64; y++) {
  const row = [0]
  for (let x = 0; x < 64; x++) row.push(...((y % 32 - 1) >> 3 === (y < 32 ? 0 : 1) ? [255, 209, 230, 255] : x % 11 < 6 ? [255, 79, 163, 255] : [122, 60, 255, 255]))
  rows.push(Buffer.from(row))
}
const chunk = (name, data) => {
  const body = Buffer.concat([Buffer.from(name), data]), out = Buffer.alloc(8 + body.length)
  let crc = -1
  for (const b of body) { crc ^= b; for (let k = 0; k < 8; k++) crc = crc >>> 1 ^ (crc & 1 ? 0xEDB88320 : 0) }
  out.writeUInt32BE(data.length, 0); body.copy(out, 4); out.writeUInt32BE(~crc >>> 0, 4 + body.length)
  return out
}
const head = Buffer.alloc(13); head.writeUInt32BE(64, 0); head.writeUInt32BE(64, 4); head[8] = 8; head[9] = 6
fs.writeFileSync(path.join(root, 'cosmetics/equipped_cape.png'), Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', head), chunk('IDAT', zlib.deflateSync(Buffer.concat(rows))), chunk('IEND', Buffer.alloc(0))]))
fs.writeFileSync(path.join(root, 'cosmetics/equipped_cape.json'), '{"frames":2,"fps":2}')
