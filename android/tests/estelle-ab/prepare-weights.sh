#!/usr/bin/env bash
# Same official French files as the Linux recipe, compared to the Linux artifact's byte hashes.
set -euo pipefail
: "${1:?Dossier poids}" "${2:?Empreintes vérifiées du run Linux}"
d=$1; mkdir -p "$d"
source=https://huggingface.co/kyutai/pocket-tts-without-voice-cloning/resolve
fetch(){ curl -fsSL --retry 2 --connect-timeout 20 --max-time 240 "$source/$1" -o "$d/$2"; }
model='1e08e6a23401048648a9fdcfde2f89348215c2a7/languages/french/model.safetensors'
tok='8843db76457a91db32077edf8dfcd1c0e3e755fd/languages/french/tokenizer.json'
voice='a3055dcb533cf2ec90458008a01e7cef550bae2a/languages/french/embeddings/estelle.safetensors'
fetch "$model" model.safetensors
fetch "$tok" tokenizer.json
fetch "$voice" estelle.safetensors
expected=$(realpath "$2")
(cd "$d" && sha256sum --strict -c "$expected")
python3 - "$d" "$expected" "$source" "$model" "$tok" "$voice" <<'PY'
from pathlib import Path
import json, sys
p=Path(sys.argv[1]); base=sys.argv[3]
sources=sys.argv[4:]; names=('model.safetensors','tokenizer.json','estelle.safetensors')
hashes={n:s for s,n in (line.split() for line in Path(sys.argv[2]).read_text().splitlines())}
assert set(hashes)==set(names)
manifest={n:dict(octets=(p/n).stat().st_size, sha256=hashes[n], source=f'{base}/{u}') for n,u in zip(names,sources)}
(p/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n')
PY
