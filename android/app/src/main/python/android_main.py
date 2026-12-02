"""Ponte Android do Baixador de Vídeos do Telegram.

Roda dentro do APK (Chaquopy). Quem chama é o MainActivity.kt,
passando as pastas do app no celular. Aqui a gente:

1. Lê as credenciais do Telegram do arquivo de configuração
   que fica no armazenamento privado do app (nunca no código).
2. Aponta o núcleo pra pastas do celular: sessão do Telethon
   na pasta privada e vídeos na pasta de downloads do app.
3. Sobe o MESMO backend da versão web (web.app) em 127.0.0.1,
   e a tela do app (WebView) abre essa página.

Nada do núcleo (uteis/) nem da web (web/) foi alterado: as
diferenças de ambiente entram só por variáveis de ambiente.
"""

import os
import pathlib
import sys


def _ler_arquivo_configuracao(caminho_arquivo):
    """Lê um arquivo simples de CHAVE=valor e devolve um dict."""
    valores = {}

    arquivo = pathlib.Path(caminho_arquivo)
    texto = arquivo.read_text(encoding="utf-8")

    for linha in texto.splitlines():
        linha_limpa = linha.strip()

        if not linha_limpa:
            continue

        if linha_limpa.startswith("#"):
            continue

        if "=" not in linha_limpa:
            continue

        partes = linha_limpa.split("=", 1)
        chave = partes[0].strip()
        valor = partes[1].strip()
        valores[chave] = valor

    return valores


def iniciar_servidor(pasta_privada, pasta_downloads, caminho_configuracao):
    """Configura o ambiente e sobe o backend web em 127.0.0.1:8765."""
    valores = _ler_arquivo_configuracao(caminho_configuracao)

    api_id = valores.get("ID_API", "")
    api_hash = valores.get("API_HASH", "")

    if not api_id or not api_hash:
        raise ValueError(
            "Faltam ID_API/API_HASH no arquivo de configuração do app."
        )

    pasta_sessao = pathlib.Path(pasta_privada) / "sessao"
    pasta_sessao.mkdir(parents=True, exist_ok=True)

    pasta_videos = pathlib.Path(pasta_downloads)
    pasta_videos.mkdir(parents=True, exist_ok=True)

    caminho_sessao = pasta_sessao / "captura_videos"

    os.environ["ID_API"] = api_id
    os.environ["API_HASH"] = api_hash
    os.environ["NOME_SESSAO"] = str(caminho_sessao)
    os.environ["PASTA_VIDEOS"] = str(pasta_videos)

    # Garante que uteis/ e web/ (que ficam ao lado deste arquivo
    # dentro do APK) sejam encontrados, mesmo depois da troca
    # de pasta abaixo.
    pasta_deste_arquivo = str(pathlib.Path(__file__).resolve().parent)

    if pasta_deste_arquivo not in sys.path:
        sys.path.insert(0, pasta_deste_arquivo)

    # O núcleo procura o .env a partir da pasta atual; a pasta
    # privada do app é o lugar seguro pra isso no celular.
    os.chdir(str(pasta_privada))

    import uvicorn

    from web.app import app

    config = uvicorn.Config(
        app,
        host="127.0.0.1",
        port=8765,
        log_level="warning",
    )
    servidor = uvicorn.Server(config)
    servidor.run()
