import sys
petal='M0,-4 C-26,-20 -40,-52 -24,-79 C-18,-90 -8,-92 -2,-84 L0,-77 L2,-84 C8,-92 18,-90 24,-79 C40,-52 26,-20 0,-4 Z'
defs='<radialGradient id="g" gradientUnits="userSpaceOnUse" cx="0" cy="0" r="92"><stop offset="0" stop-color="#8c6a7a"/><stop offset=".3" stop-color="#d8b4c4"/><stop offset=".75" stop-color="#fff0f6"/><stop offset="1" stop-color="#fff"/></radialGradient>'
one=f'<path d="{petal}" fill="url(#g)" stroke="#a87f92" stroke-opacity=".6" stroke-width="1.6"/><path d="M0,-32 L0,-64 M-7,-34 L-13,-58 M7,-34 L13,-58" stroke="#c295a8" stroke-width="1.6" fill="none" opacity=".55"/>'
st=''.join(f'<g transform="rotate({a})"><path d="M0,-4 L0,-{l}" stroke="#fff" stroke-width="2.4"/><circle cy="-{l}" r="4.4" fill="#fff"/></g>' for a,l in zip(range(12,360,36),[32,24]*5))
def svg(box,b): return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{box}" width="600" height="600"><defs>{defs}</defs>{b}</svg>\n'
open(sys.argv[1]+'/flower.svg','w').write(svg('-96 -96 192 192',''.join(f'<g transform="rotate({a})">{one}</g>' for a in range(0,360,72))+f'<circle r="8" fill="#8c5a72"/>{st}'))
open(sys.argv[1]+'/loose_petal.svg','w').write(svg('-48 -95 96 96',one))
