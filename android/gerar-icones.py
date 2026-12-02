#!/usr/bin/env python3
"""Gera os ícones do app a partir da logo do Jeremias.

Uso: python3 gerar-icones.py <caminho-da-logo.png>

A logo é a marca dele (cobra Python + engrenagem + avião do
Telegram). Como os PNGs gerados são binários, eles NÃO vão pro
Git: este script roda na compilação (passo do workflow no GitHub
Actions, ou dentro do preparar-fontes.sh localmente) e escreve
os ícones em app/src/main/res/.
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw

DENSIDADES = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}


def cor_media_das_bordas(imagem):
    largura, altura = imagem.size
    pontos = [
        imagem.getpixel((5, 5)),
        imagem.getpixel((largura - 6, 5)),
        imagem.getpixel((5, altura - 6)),
        imagem.getpixel((largura - 6, altura - 6)),
    ]
    canais = [0, 0, 0]
    for ponto in pontos:
        for indice in range(3):
            canais[indice] += ponto[indice] // len(pontos)
    return "#%02X%02X%02X" % (canais[0], canais[1], canais[2])


def icone_redondo(imagem):
    tamanho = imagem.size[0]
    mascara = Image.new("L", (tamanho, tamanho), 0)
    desenho = ImageDraw.Draw(mascara)
    desenho.ellipse((0, 0, tamanho, tamanho), fill=255)
    redondo = Image.new("RGBA", (tamanho, tamanho), (0, 0, 0, 0))
    redondo.paste(imagem, (0, 0))
    redondo.putalpha(mascara)
    return redondo


def main():
    caminho_logo = Path(sys.argv[1])
    raiz_res = Path(__file__).parent / "app" / "src" / "main" / "res"

    logo = Image.open(caminho_logo).convert("RGB")

    # A logo já é quadrada; se não fosse, corta o centro.
    largura, altura = logo.size
    lado = min(largura, altura)
    esquerda = (largura - lado) // 2
    topo = (altura - lado) // 2
    logo = logo.crop((esquerda, topo, esquerda + lado, topo + lado))

    cor_fundo = cor_media_das_bordas(logo)

    # Ícones legados (quadrado e redondo) em cada densidade.
    for densidade, tamanho in DENSIDADES.items():
        pasta = raiz_res / f"mipmap-{densidade}"
        pasta.mkdir(parents=True, exist_ok=True)
        versao = logo.resize((tamanho, tamanho), Image.LANCZOS)
        versao.save(pasta / "ic_launcher.png")
        icone_redondo(versao).save(pasta / "ic_launcher_round.png")

    # Camada da frente do ícone adaptável (Android 8+): tela de
    # 432px com a logo ocupando o centro (~76%), sobre a cor média
    # das bordas — assim a máscara do launcher (círculo, quadrado
    # arredondado...) só corta a borda lisa, nunca o desenho.
    tela = Image.new("RGB", (432, 432), cor_fundo)
    tamanho_logo = int(432 * 0.76)
    logo_frente = logo.resize((tamanho_logo, tamanho_logo), Image.LANCZOS)
    deslocamento = (432 - tamanho_logo) // 2
    tela.paste(logo_frente, (deslocamento, deslocamento))
    pasta_frente = raiz_res / "mipmap-xxxhdpi"
    tela.save(pasta_frente / "ic_launcher_foreground.png")

    # Fundo do ícone adaptável (cor sólida amostrada da logo).
    pasta_drawable = raiz_res / "drawable"
    pasta_drawable.mkdir(parents=True, exist_ok=True)
    fundo_xml = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<shape xmlns:android=\"http://schemas.android.com/apk/res/android\">\n"
        f'    <solid android:color="{cor_fundo}" />\n'
        "</shape>\n"
    )
    (pasta_drawable / "ic_launcher_background.xml").write_text(
        fundo_xml, encoding="utf-8"
    )

    # Definição do ícone adaptável.
    pasta_anydpi = raiz_res / "mipmap-anydpi-v26"
    pasta_anydpi.mkdir(parents=True, exist_ok=True)
    adaptavel_xml = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<adaptive-icon xmlns:android=\"http://schemas.android.com/apk/res/android\">\n"
        '    <background android:drawable="@drawable/ic_launcher_background" />\n'
        '    <foreground android:drawable="@mipmap/ic_launcher_foreground" />\n'
        "</adaptive-icon>\n"
    )
    (pasta_anydpi / "ic_launcher.xml").write_text(
        adaptavel_xml, encoding="utf-8"
    )
    (pasta_anydpi / "ic_launcher_round.xml").write_text(
        adaptavel_xml, encoding="utf-8"
    )

    print(f"Ícones gerados em {raiz_res} (fundo {cor_fundo})")


if __name__ == "__main__":
    main()
