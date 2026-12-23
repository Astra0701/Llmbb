#!/usr/bin/env bash
set -euo pipefail
ROOT="app/src/main/assets/models"
mkdir -p "$ROOT/det" "$ROOT/rec"
BASE="https://huggingface.co/vladadu/pp-ocrv5-arabic-mobile-onnx/resolve/main"
curl -fL --retry 3 "$BASE/PP-OCRv5_mobile_det.onnx?download=true" -o "$ROOT/det/inference.onnx"
curl -fL --retry 3 "$BASE/arabic_PP-OCRv5_mobile_rec.onnx?download=true" -o "$ROOT/rec/inference.onnx"
curl -fL --retry 3 "$BASE/arabic_PP-OCRv5_mobile_rec_dict.txt?download=true" -o /tmp/puregram-ocr-dict.txt
echo "c8d9b07063420ce5365c74e42532de48238feeeedcdb7a330b195708bc38a93f  $ROOT/det/inference.onnx" | sha256sum -c -
echo "4e2f4ae42104e1b272463966c56ddafa3c6ad98ce9d8c7ed765ce66666ea13e1  $ROOT/rec/inference.onnx" | sha256sum -c -
python3 - <<'PY'
from pathlib import Path
import json
src = Path("/tmp/puregram-ocr-dict.txt")
dst = Path("app/src/main/assets/models/rec/inference.yml")
chars = src.read_text(encoding="utf-8-sig").splitlines()
with dst.open("w", encoding="utf-8") as f:
    f.write("PostProcess:\n  name: CTCLabelDecode\n  character_dict:\n")
    for ch in chars:
        if ch != "":
            f.write("    - " + json.dumps(ch, ensure_ascii=False) + "\n")
if not chars:
    raise SystemExit("OCR character dictionary is empty")
print(f"Prepared Persian/Arabic OCR dictionary: {len(chars)} entries")
PY
