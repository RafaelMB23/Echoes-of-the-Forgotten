#!/usr/bin/env python3
"""Decodifica assets_b64/*.b64 para os arquivos reais do projeto.

Motivo: o push da integracao GitHub aceita apenas texto UTF-8, entao as
imagens/audio viajam como base64 e sao restaurados aqui (local e no CI).
Uso: python3 tools/decode_assets.py
"""
import base64
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "assets_b64")
count = 0
for dirpath, _dirs, files in os.walk(SRC):
    for name in files:
        if not name.endswith(".b64"):
            continue
        src = os.path.join(dirpath, name)
        rel = os.path.relpath(src, SRC)[: -len(".b64")]
        dst = os.path.join(ROOT, rel)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        with open(src, "rb") as fh:
            data = base64.b64decode(fh.read())
        with open(dst, "wb") as fh:
            fh.write(data)
        count += 1
        print("decoded", rel, len(data))
print(f"{count} assets restaurados")
sys.exit(0 if count else 1)
