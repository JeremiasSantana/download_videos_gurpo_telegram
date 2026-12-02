#!/usr/bin/env bash
# Copia o núcleo (uteis/) e a frente web (web/) da raiz do repo
# pra dentro do app Android (src/main/python), pra build LOCAL.
# No GitHub Actions essa cópia é um passo do workflow.
# As cópias são geradas (estão no .gitignore) — o fonte de verdade
# continua sendo a raiz do repo. Rode a partir de qualquer pasta:
set -e

AQUI="$(cd "$(dirname "$0")" && pwd)"
RAIZ="$(dirname "$AQUI")"
DESTINO="$AQUI/app/src/main/python"

rm -rf "$DESTINO/uteis" "$DESTINO/web"
cp -r "$RAIZ/uteis" "$DESTINO/uteis"
cp -r "$RAIZ/web" "$DESTINO/web"
find "$DESTINO/uteis" "$DESTINO/web" -name "__pycache__" -type d -exec rm -rf {} + 2>/dev/null || true
rm -f "$DESTINO/web/README.md"

# Gera os ícones do app a partir da logo (se houver Python+Pillow).
if [ -f "$AQUI/logo-fonte.b64" ]; then
    base64 -d "$AQUI/logo-fonte.b64" > /tmp/logo-baixador.png
    if python3 -c "import PIL" 2>/dev/null; then
        python3 "$AQUI/gerar-icones.py" /tmp/logo-baixador.png
    else
        echo "AVISO: Pillow não encontrado — ícones não gerados."
    fi
fi

# Restaura a chave de assinatura fixa (se ainda não existir).
if [ ! -f "$AQUI/app/debug.keystore" ] && [ -f "$AQUI/debug.keystore.b64" ]; then
    base64 -d "$AQUI/debug.keystore.b64" > "$AQUI/app/debug.keystore"
    echo "Chave de assinatura restaurada: $AQUI/app/debug.keystore"
fi

echo "Fontes copiados: $DESTINO/uteis e $DESTINO/web"
