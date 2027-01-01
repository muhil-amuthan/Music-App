"""Regenerate Isai's original launcher and in-app logo assets."""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1] / "muhilmusic/src/main/res"
S = 1024

def icon(round_mask=False):
    im = Image.new("RGBA", (S,S), (0,0,0,0))
    d = ImageDraw.Draw(im)
    # Midnight vinyl tile with a gold soundwave that forms a forward arrow.
    if round_mask:
        d.ellipse((0,0,S-1,S-1), fill="#0C1423")
    else:
        d.rounded_rectangle((0,0,S-1,S-1), radius=228, fill="#0C1423")
    d.ellipse((176,176,848,848),outline="#293345",width=13)
    # waveform bars and play-chevron, generous optical padding
    d.rounded_rectangle((270,424,346,600),radius=38,fill="#F0C56D")
    d.rounded_rectangle((392,330,468,694),radius=38,fill="#F7D786")
    d.polygon([(515,330),(768,512),(515,694)],fill="#E7AD4A")
    return im

for density,size in {"mdpi":48,"hdpi":72,"xhdpi":96,"xxhdpi":144,"xxxhdpi":192}.items():
    folder=ROOT/f"mipmap-{density}"
    for name,round_mask in [("ic_launcher.png",False),("ic_launcher_round.png",True)]:
        icon(round_mask).resize((size,size),Image.Resampling.LANCZOS).save(folder/name,optimize=True)
icon().resize((512,512),Image.Resampling.LANCZOS).save(ROOT/"drawable/isai_logo.png",optimize=True)
