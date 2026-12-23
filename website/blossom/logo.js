// The BLOSSOM lettering as pixel art with depth, drawn on a canvas. The small sign is mark.svg.
const L = { B: ['#####.', '##..##', '##..##', '#####.', '##..##', '##..##', '#####.'], L: ['##....', '##....', '##....', '##....', '##....', '##....', '######'],
  O: ['######', '##..##', '##..##', '##..##', '##..##', '##..##', '######'],
  S: ['######', '##....', '##....', '######', '....##', '....##', '######'], M: ['##....##', '###..###', '########', '##.##.##', '##....##', '##....##', '##....##'] }
export function logo(canvas, word = 'BLOSSOM', px = 14) {
  const cells = []; let x = 0
  for (const c of word) { L[c].forEach((r, j) => [...r].forEach((k, i) => k !== '.' && cells.push([x + i, j]))); x += L[c][0].length + 1 }
  const w = x - 1, deep = Math.round(px * 1.7), pad = px, d = devicePixelRatio > 1 ? 2 : 1
  canvas.width = (w * px + pad * 2) * d; canvas.height = (7 * px + deep + pad * 2) * d
  canvas.style.width = canvas.width / d + 'px'
  const c = canvas.getContext('2d'), mid = pad + w * px / 2; c.scale(d, d)
  const cell = (z, fill, grow = 0) => { const k = 1 - z / deep * 0.05; c.fillStyle = fill
    for (const [i, j] of cells) c.fillRect(mid + (pad + i * px - mid) * k - grow, pad + j * px * k + z - grow, px * k + grow * 2 + .5, px * k + grow * 2 + .5) }
  for (let z = deep; z >= 0; z--) cell(z, '#1a0410', px * .28)
  for (let z = deep; z > 0; z--) cell(z, z > deep * .55 ? '#6d0c46' : '#96125f')
  for (const [i, j] of cells) {
    const X = pad + i * px, Y = pad + j * px, top = !cells.some(q => q[0] === i && q[1] === j - 1)
    c.fillStyle = ['#ff7cc3', '#ff6dbb', '#ff5fb3', '#ff51ab', '#ff45a4', '#fb3b9c', '#f23294'][j]
    c.fillRect(X, Y, px + .5, px + .5)
    if (top) { c.fillStyle = 'rgba(255,255,255,.45)'; c.fillRect(X, Y, px + .5, px * .22) }
  }
}
