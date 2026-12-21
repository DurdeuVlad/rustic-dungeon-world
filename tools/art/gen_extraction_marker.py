import sys; 
from PIL import Image
def hx(h): h=h.lstrip('#'); return tuple(int(h[i:i+2],16) for i in (0,2,4))+(255,)
# Extraction marker: dark steel frame, glowing green pad, white up-chevrons (leave the dungeon here)
K={'o':'#1b1d22','f':'#3c4048','F':'#565b66','h':'#767c88','g':'#1f7a3a','G':'#35b956','L':'#7cf29a','W':'#e9fff0','d':'#145227'}
rows=[
'oooooooooooooooo',
'ohhhhhhhhhhhhhFo',
'ohFFFFFFFFFFFFfo',
'ohFdddddddddddfo',
'ohFdgggWWgggdFfo'.replace('F','F'),
'ohFdggWLLWggdFfo',
'ohFdgWLGGLWgdFfo',
'ohFdWLGggGLWdFfo',
'ohFdgggWWgggdFfo',
'ohFdggWLLWggdFfo',
'ohFdgWLGGLWgdFfo',
'ohFdWLGggGLWdFfo',
'ohFdGgggggggGdfo',
'ohFddddddddddFfo',
'oFfffffffffffffo',
'oooooooooooooooo',
]
img=Image.new('RGBA',(16,16))
for y,r in enumerate(rows):
    assert len(r)==16,(y,len(r))
    for x,c in enumerate(r): img.putpixel((x,y),hx(K[c]))
img.save(__import__('sys').argv[1] if len(__import__('sys').argv)>1 else 'extraction_marker.png')
# tiled 3x3 preview
