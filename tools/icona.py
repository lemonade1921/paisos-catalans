#!/usr/bin/env python3
"""
Genera la icona de l'app amb la silueta dels Països Catalans, a partir de geo.json:
la unió dels territoris (sense l'Alguer, que quedaria lluny, a Sardenya), simplificada
a la mida d'una icona.

Escriu:
  app/src/main/res/drawable/ic_launcher_foreground.xml   (silueta clara sobre el fons terracota)
  app/src/main/res/drawable/ic_launcher_monochrome.xml   (icones temàtiques d'Android 13+)
  docs/icon.svg                                         (icona del README)

Ús: python3 tools/icona.py [--geo app/src/main/assets/geo.json]
"""
import argparse
import json
import math
import os

from shapely.geometry import MultiPolygon, Polygon
from shapely.ops import unary_union
from shapely import affinity

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
Q = 10000            # mateixa quantització que build_data.py
EXCLOSOS = {"AL"}    # l'Alguer: massa lluny per a una icona
FONS = "#9A4521"
SILUETA = "#F1E48A"
VIEW = 108           # icona adaptativa: 108 × 108 dp
CAIXA = 54           # la silueta, en diagonal, cap dins del cercle segur de 66 dp (radi 33)
AREA_MINIMA = 0.004  # graus²: illots massa petits per veure's (Cabrera, Dragonera...)


def decodifica(anell):
    pts, x, y = [], 0, 0
    for i in range(0, len(anell), 2):
        if i == 0:
            x, y = anell[0], anell[1]
        else:
            x += anell[i]; y += anell[i + 1]
        pts.append((x / Q, y / Q))
    return pts


def silueta(geo):
    peces = []
    for t in geo["territoris"]:
        if t["id"] in EXCLOSOS:
            continue
        for anell in t["r"]:
            p = Polygon(decodifica(anell))
            if p.is_valid and p.area > 0:
                peces.append(p)
            elif not p.is_valid:
                peces.append(p.buffer(0))
    # Unió tancant les escletxes entre territoris veïns, i treient els forats
    u = unary_union([p.buffer(0.02) for p in peces]).buffer(-0.02)
    polis = list(u.geoms) if isinstance(u, MultiPolygon) else [u]
    polis = [Polygon(p.exterior) for p in polis if p.area >= AREA_MINIMA]
    return MultiPolygon(polis)


def projecta(mp):
    # Equirectangular centrada a la latitud mitjana; y cap avall (coordenades de pantalla)
    minx, miny, maxx, maxy = mp.bounds
    k = math.cos(math.radians((miny + maxy) / 2))
    mp = affinity.scale(mp, xfact=k, yfact=-1, origin=(0, 0))
    minx, miny, maxx, maxy = mp.bounds
    s = CAIXA / max(maxx - minx, maxy - miny)
    mp = affinity.translate(mp, -(minx + maxx) / 2, -(miny + maxy) / 2)
    mp = affinity.scale(mp, xfact=s, yfact=s, origin=(0, 0))
    return affinity.translate(mp, VIEW / 2, VIEW / 2)


def cami(mp):
    trossos = []
    for p in mp.geoms:
        c = list(p.exterior.coords)[:-1]
        trossos.append("M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in c) + " Z")
    return " ".join(trossos)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--geo", default=os.path.join(ROOT, "app", "src", "main", "assets", "geo.json"))
    args = ap.parse_args()
    geo = json.load(open(args.geo, encoding="utf-8"))

    mp = projecta(silueta(geo)).simplify(0.3, preserve_topology=True)
    d = cami(mp)

    def vector(color):
        return (
            '<?xml version="1.0" encoding="utf-8"?>\n'
            "<!-- Generat per tools/icona.py a partir dels límits d'OpenStreetMap. -->\n"
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    android:width="108dp"\n    android:height="108dp"\n'
            '    android:viewportWidth="108"\n    android:viewportHeight="108">\n'
            f'    <path\n        android:fillColor="{color}"\n        android:pathData="{d}" />\n'
            "</vector>\n"
        )

    drawable = os.path.join(ROOT, "app", "src", "main", "res", "drawable")
    open(os.path.join(drawable, "ic_launcher_foreground.xml"), "w").write(vector(SILUETA))
    open(os.path.join(drawable, "ic_launcher_monochrome.xml"), "w").write(vector("#000000"))

    os.makedirs(os.path.join(ROOT, "docs"), exist_ok=True)
    open(os.path.join(ROOT, "docs", "icon.svg"), "w").write(
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="18 18 72 72" width="192" height="192">\n'
        '<defs><clipPath id="m"><rect x="18" y="18" width="72" height="72" rx="18"/></clipPath></defs>\n'
        f'<g clip-path="url(#m)"><rect width="108" height="108" fill="{FONS}"/>\n'
        f'<path fill="{SILUETA}" d="{d}"/></g></svg>\n'
    )

    n = sum(len(p.exterior.coords) for p in mp.geoms)
    print(f"Icona: {len(mp.geoms)} peces, {n} punts, {len(d)} caràcters")
    if os.environ.get("GITHUB_ACTIONS"):
        # El camí, a trossos, perquè es pugui revisar des de fora sense baixar artefactes
        mida = 3500
        trossos = [d[i:i + mida] for i in range(0, len(d), mida)]
        for i, t in enumerate(trossos):
            print(f"::notice title=Icona {i + 1}/{len(trossos)}::{t}", flush=True)


if __name__ == "__main__":
    main()
