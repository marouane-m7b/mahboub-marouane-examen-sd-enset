#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
if [[ ${1:-} == --watch ]]; then
  fingerprint() {
    find figures rapport.tex -type f -printf '%p %T@ %s\0' | sort -z | sha256sum
  }
  previous=''
  while true; do
    current=$(fingerprint)
    if [[ "$current" != "$previous" ]]; then
      ./compile.sh && previous=$current
    fi
    sleep 2
  done
fi
mkdir -p .build
python3 - <<'PY'
from pathlib import Path
import re
import shutil
out = Path('.build')
lines = []
escape = dict(zip('\\{}%$#&_^~', [r'\textbackslash{}',r'\{',r'\}',r'\%',r'\$',r'\#',r'\&',r'\_',r'\textasciicircum{}',r'\textasciitilde{}']))
for p in sorted(Path('figures').iterdir()):
    if not p.is_file() or p.suffix.lower() not in {'.png','.jpg','.jpeg','.pdf'}:
        continue
    dest = out / (f'image-{len(lines)}' + p.suffix.lower())
    shutil.copyfile(p, dest)
    caption = ''.join(escape.get(c,c) for c in p.stem.replace('_',' ').replace(chr(8217), chr(39)))
    number = re.match(r'^(\d{2}[a-z]?)_', p.stem)
    label = r'\label{capture:' + number[1] + '}' if number else ''
    lines.append(r'\begin{figure}[H]\centering\includegraphics[width=\linewidth,height=.67\textheight,keepaspectratio]{' + str(dest) + r'}\caption{' + caption + '}' + label + r'\end{figure}')
Path('captures.tex').write_text(('\\chapter*{Captures}\n' if lines else '') + '\n'.join(lines))
PY
if command -v pdflatex >/dev/null; then
  pdflatex -halt-on-error -interaction=nonstopmode -output-directory=.build rapport.tex
else
  engine=$(command -v tectonic || true)
  engine=${engine:-"$HOME/.cache/codex-runtimes/codex-primary-runtime/dependencies/bin/override/tectonic"}
  "$engine" --outdir .build rapport.tex
fi
cp .build/rapport.pdf Rapport-Mahboub-Marouane.pdf
