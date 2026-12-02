package com.jeremias.baixador

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Tela do app:
 * - Se ainda não há credenciais do Telegram salvas, mostra um
 *   formulário simples (ID_API e API_HASH) e salva no
 *   armazenamento privado do app.
 * - Depois, sobe o Python (backend web local) numa thread e
 *   abre a mesma página da versão web numa WebView.
 */
class MainActivity : Activity() {

    private val manipulador = Handler(Looper.getMainLooper())

    private val arquivoConfiguracao: File
        get() = File(filesDir, "configuracao.env")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (arquivoConfiguracao.exists()) {
            abrirBaixador()
        } else {
            mostrarFormularioCredenciais()
        }
    }

    private fun mostrarFormularioCredenciais() {
        val coluna = LinearLayout(this)
        coluna.orientation = LinearLayout.VERTICAL
        coluna.setPadding(48, 48, 48, 48)

        val titulo = TextView(this)
        titulo.text = "Baixador de Vídeos do Telegram"
        titulo.textSize = 20f
        coluna.addView(titulo)

        val explicacao = TextView(this)
        explicacao.text =
            "\nPrimeira vez: informe suas credenciais do Telegram " +
            "(pegue em my.telegram.org/apps). Elas ficam salvas " +
            "só neste celular, na área privada do app.\n"
        coluna.addView(explicacao)

        val campoId = EditText(this)
        campoId.hint = "ID_API (só números)"
        coluna.addView(campoId)

        val campoHash = EditText(this)
        campoHash.hint = "API_HASH"
        coluna.addView(campoHash)

        val botao = Button(this)
        botao.text = "Salvar e entrar"
        botao.setOnClickListener {
            val id = campoId.text.toString().trim()
            val hash = campoHash.text.toString().trim()
            if (id.isEmpty() || hash.isEmpty()) {
                explicacao.text = "\nPreencha os dois campos.\n"
                return@setOnClickListener
            }
            arquivoConfiguracao.writeText("ID_API=$id\nAPI_HASH=$hash\n")
            abrirBaixador()
        }
        coluna.addView(botao)

        setContentView(coluna)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun abrirBaixador() {
        val webView = WebView(this)
        webView.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.webViewClient = WebViewClient()
        setContentView(webView)

        iniciarPythonEServidor()

        // Espera o servidor local responder e só então abre a página.
        esperarServidor(webView, tentativas = 0)
    }

    private fun iniciarPythonEServidor() {
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(this))
        }

        val pastaDownloads = getExternalFilesDir("Download")
            ?: File(filesDir, "Download")

        thread(name = "servidor-python") {
            val python = Python.getInstance()
            val modulo = python.getModule("android_main")
            modulo.callAttr(
                "iniciar_servidor",
                filesDir.absolutePath,
                pastaDownloads.absolutePath,
                arquivoConfiguracao.absolutePath
            )
        }
    }

    private fun esperarServidor(webView: WebView, tentativas: Int) {
        thread(name = "espera-servidor") {
            val respondeu = try {
                val conexao = URL("http://127.0.0.1:8765/api/status")
                    .openConnection() as HttpURLConnection
                conexao.connectTimeout = 1000
                conexao.readTimeout = 1000
                conexao.responseCode > 0
            } catch (e: Exception) {
                false
            }

            manipulador.post {
                if (respondeu) {
                    webView.loadUrl("http://127.0.0.1:8765/")
                } else if (tentativas < 60) {
                    manipulador.postDelayed(
                        { esperarServidor(webView, tentativas + 1) },
                        500
                    )
                } else {
                    webView.loadData(
                        "<h2>O servidor local não respondeu.</h2>" +
                            "<p>Feche o app e abra de novo. Se continuar, " +
                            "apague os dados do app e informe as " +
                            "credenciais outra vez.</p>",
                        "text/html",
                        "UTF-8"
                    )
                }
            }
        }
    }
}
