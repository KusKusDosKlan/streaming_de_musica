"""Verifica o formato usado pelo README e pelo guia de CI, sem baixar links."""
from pathlib import Path
import re
from urllib.parse import unquote

ROOT = Path(__file__).resolve().parents[2]
errors = []

for name in ("README.md", "docs/CI.md"):
    file = ROOT / name
    lines = file.read_text(encoding="utf-8").splitlines()
    anchors = set()
    links = []
    fence = False
    for number, line in enumerate(lines, 1):
        if line.startswith("```"):
            fence = not fence
            continue
        if fence:
            continue
        heading = re.match(r"^#{1,6} (.+)", line)
        if heading:
            slug = re.sub(r"[^\w -]", "", heading[1].lower()).replace(" ", "-")
            anchors.add(slug)
        if line.startswith("#") and not heading:
            errors.append(f"{name}:{number} falta espaço após #")
        for target in re.findall(r"\]\(([^)\s]+)\)", line):
            if not re.match(r"^[a-zA-Z][\w+.-]*:|^//", target):
                links.append((number, unquote(target)))
    if fence:
        errors.append(f"{name} tem bloco de código sem fechamento")
    for number, link in links:
        path, _, fragment = link.partition("#")
        if path:
            dest = (file.parent / path).resolve()
            valid = dest.is_relative_to(ROOT) and dest.exists()
        else:
            valid = fragment in anchors
        if not valid:
            errors.append(f"{name}:{number} destino não encontrado: {link}")
    print(f"{name}: {len(links)} links locais conferidos")

if errors:
    raise SystemExit("\n".join(errors))
