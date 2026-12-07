#!/usr/bin/env bash
# Envoie une photo de plat a Groq pour verifier la cle et le modele.
# Usage : ./scripts/test-groq.sh chemin/vers/photo.jpg
set -euo pipefail

photo="${1:?Usage : $0 photo.jpg}"
[ -f "$photo" ] || { echo "Photo introuvable : $photo" >&2; exit 1; }

# La variable d'environnement est prioritaire, sinon on lit backend/.env
env_file="$(dirname "$0")/../backend/.env"
key="${GROQ_API_KEY:-}"
if [ -z "$key" ] && [ -f "$env_file" ]; then
  key="$(sed -n 's/^GROQ_API_KEY=//p' "$env_file" | tr -d '\r"'"'")"
fi
[ -n "$key" ] || { echo "Cle absente (GROQ_API_KEY ou backend/.env)" >&2; exit 1; }

# La cle passe par un descripteur de fichier : elle n'apparait pas dans la liste des processus
python3 - "$photo" "${GROQ_MODEL:-qwen/qwen3.8-27b}" <<'PY' |
import base64, json, mimetypes, sys

photo, model = sys.argv[1], sys.argv[2]
mime = mimetypes.guess_type(photo)[0] or "image/jpeg"
with open(photo, "rb") as f:
    data = base64.b64encode(f.read()).decode()
print(json.dumps({"model": model, "messages": [{"role": "user", "content": [
    {"type": "text", "text": "Nomme ce plat, liste ses ingredients et estime glucides, lipides, proteines et calories. Reponds en francais."},
    {"type": "image_url", "image_url": {"url": f"data:{mime};base64,{data}"}},
]}]}))
PY
curl -sS -m 90 https://api.groq.com/openai/v1/chat/completions \
  -H @<(printf 'Authorization: Bearer %s\n' "$key") \
  -H 'Content-Type: application/json' \
  --data-binary @- \
  -w '\nCode HTTP : %{http_code}\n'
