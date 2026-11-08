#!/usr/bin/env bash
# Valida o ambiente do Docker Compose pela API: login, CSRF, CORS e foto no MinIO.
# Uso: docker compose up -d --build --wait && bash scripts/validar-docker.sh
set -euo pipefail

BASE="${BASE:-http://localhost:8080}"
set -a
# shellcheck disable=SC1091
source <(tr -d '\r' < .env)
set +a

TEMP="$(mktemp -d)"
trap 'rm -rf "$TEMP"' EXIT
COOKIES="$TEMP/cookies.txt"

verificar() {
  local descricao="$1" esperado="$2" obtido="$3"
  if [ "$esperado" != "$obtido" ]; then
    echo "FALHOU: $descricao (esperado $esperado, obtido $obtido)"
    exit 1
  fi
  echo "ok: $descricao"
}

status() {
  curl -s -o "$TEMP/corpo" -w '%{http_code}' -b "$COOKIES" -c "$COOKIES" "$@"
}

csrf() {
  awk '$6 == "XSRF-TOKEN" { print $7 }' "$COOKIES"
}

# No Git Bash, o curl nativo do Windows não entende /tmp dentro de "-F campo=@arquivo".
caminho_local() {
  if command -v cygpath > /dev/null; then cygpath -m "$1"; else echo "$1"; fi
}

verificar "sessão de visitante" 200 "$(status "$BASE/api/auth/sessao")"

verificar "login com Origin da própria página" 200 "$(status -X POST "$BASE/api/auth/login" \
  -H 'Content-Type: application/json' \
  -H "Origin: $BASE" \
  -H "X-XSRF-TOKEN: $(csrf)" \
  -d "{\"email\":\"$ADMIN_EMAIL\",\"senha\":\"$ADMIN_SENHA\"}")"

verificar "escrita sem token CSRF é recusada" 403 "$(status -X POST "$BASE/api/abrigos" \
  -H 'Content-Type: application/json' -d '{"nome":"Sem CSRF"}')"

verificar "site de terceiro é recusado pelo CORS" 403 "$(status -X POST "$BASE/api/auth/login" \
  -H 'Content-Type: application/json' \
  -H 'Origin: http://site-de-terceiro.example' \
  -H "X-XSRF-TOKEN: $(csrf)" \
  -d '{"email":"a@a.com","senha":"12345678"}')"

verificar "criação de abrigo no PostgreSQL" 201 "$(status -X POST "$BASE/api/abrigos" \
  -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $(csrf)" \
  -d "{\"nome\":\"Abrigo de teste $(date +%s)\"}")"
ID_ABRIGO="$(sed -E 's/.*"idAbrigo":([0-9]+).*/\1/' "$TEMP/corpo")"

verificar "criação de animal" 201 "$(status -X POST "$BASE/api/animais" \
  -H 'Content-Type: application/json' -H "X-XSRF-TOKEN: $(csrf)" \
  -d "{\"nome\":\"Foto\",\"especie\":\"Gato\",\"idade\":1,\"idAbrigo\":$ID_ABRIGO}")"
ID_ANIMAL="$(sed -E 's/^\{"id":([0-9]+).*/\1/' "$TEMP/corpo")"

base64 -d > "$TEMP/foto.png" <<'PNG'
iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==
PNG

verificar "upload da foto no MinIO" 200 "$(status -X POST "$BASE/api/animais/$ID_ANIMAL/foto" \
  -H "X-XSRF-TOKEN: $(csrf)" -F "foto=@$(caminho_local "$TEMP/foto.png");type=image/png")"

verificar "leitura da foto" 200 "$(status "$BASE/api/animais/$ID_ANIMAL/foto")"
cmp -s "$TEMP/corpo" "$TEMP/foto.png" || { echo "FALHOU: a foto lida difere da enviada"; exit 1; }
echo "ok: foto lida igual à enviada"

verificar "remoção da foto" 200 "$(status -X DELETE "$BASE/api/animais/$ID_ANIMAL/foto" -H "X-XSRF-TOKEN: $(csrf)")"
verificar "foto removida" 404 "$(status "$BASE/api/animais/$ID_ANIMAL/foto")"

verificar "logout" 204 "$(status -X POST "$BASE/api/auth/logout" -H "X-XSRF-TOKEN: $(csrf)")"
verificar "rota protegida sem sessão" 401 "$(status "$BASE/api/adocoes")"

echo "Ambiente validado."
