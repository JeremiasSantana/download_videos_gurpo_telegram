package com.jeremias.baixador

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Tela do app:
 * - Se ainda não há credenciais do Telegram salvas, mostra o
 *   formulário de primeira abertura — no MESMO tema dark da
 *   tela interna (degradê verde-escuro/preto, painel arredondado,
 *   campos em pílula escuros e botão principal azul Telegram,
 *   igual ao style.css da versão web).
 * - Depois, sobe o Python (backend web local) numa thread e
 *   abre a mesma página da versão web numa WebView.
 */
class MainActivity : Activity() {

    private val manipulador = Handler(Looper.getMainLooper())

    // Cores do tema escuro da tela interna (web/static/style.css)
    private val corTexto = Color.rgb(246, 248, 238)
    private val corTextoFraco = Color.rgb(169, 174, 155)
    private val corDestaque = Color.rgb(42, 171, 238)
    private val corBorda = Color.argb(64, 205, 235, 100)

    private val arquivoConfiguracao: File
        get() = File(filesDir, "configuracao.env")

    private fun dp(valor: Int): Int =
        (valor * resources.displayMetrics.density).toInt()

    private fun fundoDegrade(): GradientDrawable {
        val degrade = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                Color.rgb(134, 173, 0),
                Color.rgb(61, 77, 0),
                Color.rgb(0, 0, 0)
            )
        )
        return degrade
    }

    private fun fundoPainel(): GradientDrawable {
        val painel = GradientDrawable()
        painel.setColor(Color.argb(235, 8, 10, 2))
        painel.cornerRadius = dp(18).toFloat()
        painel.setStroke(dp(1), corBorda)
        return painel
    }

    private fun fundoCampo(): GradientDrawable {
        val campo = GradientDrawable()
        campo.setColor(Color.argb(242, 4, 6, 0))
        campo.cornerRadius = dp(999).toFloat()
        campo.setStroke(dp(1), corBorda)
        return campo
    }

    private fun fundoBotaoPrincipal(): GradientDrawable {
        val botao = GradientDrawable()
        botao.setColor(corDestaque)
        botao.cornerRadius = dp(999).toFloat()
        return botao
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (arquivoConfiguracao.exists()) {
            abrirBaixador()
        } else {
            mostrarFormularioCredenciais()
        }
    }

    private fun mostrarFormularioCredenciais() {
        val rolagem = ScrollView(this)
        rolagem.background = fundoDegrade()

        val coluna = LinearLayout(this)
        coluna.orientation = LinearLayout.VERTICAL
        coluna.setPadding(dp(16), dp(16), dp(16), dp(16))
        rolagem.addView(coluna)

        // A logo dele (marca própria) no topo da tela inicial.
        val logo = android.widget.ImageView(this)
        logo.setImageResource(R.mipmap.ic_launcher_foreground)
        val paramsLogo = LinearLayout.LayoutParams(dp(120), dp(120))
        paramsLogo.gravity = android.view.Gravity.CENTER_HORIZONTAL
        logo.layoutParams = paramsLogo
        coluna.addView(logo)

        val titulo = TextView(this)
        titulo.text = "Baixador videos telegram"
        titulo.textSize = 23f
        titulo.setTextColor(corTexto)
        titulo.setTypeface(null, Typeface.BOLD)
        coluna.addView(titulo)

        val assinatura = TextView(this)
        assinatura.text = "By: @the_jota_0"
        assinatura.textSize = 17f
        assinatura.setTextColor(corTextoFraco)
        coluna.addView(assinatura)

        val painel = LinearLayout(this)
        painel.orientation = LinearLayout.VERTICAL
        painel.background = fundoPainel()
        painel.setPadding(dp(18), dp(18), dp(18), dp(18))
        val paramsPainel = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        paramsPainel.topMargin = dp(16)
        painel.layoutParams = paramsPainel
        coluna.addView(painel)

        val tituloSecao = TextView(this)
        tituloSecao.text = "Credenciais do Telegram"
        tituloSecao.textSize = 18f
        tituloSecao.setTextColor(corTexto)
        tituloSecao.setTypeface(null, Typeface.BOLD)
        painel.addView(tituloSecao)

        val explicacao = TextView(this)
        explicacao.text =
            "Primeira vez: informe suas credenciais do Telegram " +
            "(pegue em my.telegram.org/apps). Elas ficam salvas " +
            "só neste celular, na área privada do app."
        explicacao.textSize = 14f
        explicacao.setTextColor(corTextoFraco)
        painel.addView(explicacao)

        val rotuloId = TextView(this)
        rotuloId.text = "ID_API (só números)"
        rotuloId.textSize = 14f
        rotuloId.setTextColor(corTexto)
        val paramsRotuloId = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        paramsRotuloId.topMargin = dp(14)
        rotuloId.layoutParams = paramsRotuloId
        painel.addView(rotuloId)

        val campoId = EditText(this)
        campoId.background = fundoCampo()
        campoId.setTextColor(corTexto)
        campoId.setHintTextColor(corTextoFraco)
        campoId.hint = "Ex.: 12345678"
        campoId.inputType = InputType.TYPE_CLASS_NUMBER
        campoId.setPadding(dp(14), dp(10), dp(14), dp(10))
        painel.addView(campoId)

        val rotuloHash = TextView(this)
        rotuloHash.text = "API_HASH"
        rotuloHash.textSize = 14f
        rotuloHash.setTextColor(corTexto)
        val paramsRotuloHash = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        paramsRotuloHash.topMargin = dp(12)
        rotuloHash.layoutParams = paramsRotuloHash
        painel.addView(rotuloHash)

        val campoHash = EditText(this)
        campoHash.background = fundoCampo()
        campoHash.setTextColor(corTexto)
        campoHash.setHintTextColor(corTextoFraco)
        campoHash.hint = "Ex.: abc123def456..."
        campoHash.setPadding(dp(14), dp(10), dp(14), dp(10))
        painel.addView(campoHash)

        val aviso = TextView(this)
        aviso.text = ""
        aviso.textSize = 14f
        aviso.setTextColor(Color.rgb(255, 138, 128))
        painel.addView(aviso)

        val botao = Button(this)
        botao.text = "Salvar e entrar"
        botao.background = fundoBotaoPrincipal()
        botao.setTextColor(Color.WHITE)
        botao.setTypeface(null, Typeface.BOLD)
        botao.setPadding(dp(18), dp(10), dp(18), dp(10))
        val paramsBotao = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        paramsBotao.topMargin = dp(16)
        botao.layoutParams = paramsBotao
        botao.setOnClickListener {
            val id = campoId.text.toString().trim()
            val hash = campoHash.text.toString().trim()
            if (id.isEmpty() || hash.isEmpty()) {
                aviso.text = "Preencha os dois campos."
                return@setOnClickListener
            }
            arquivoConfiguracao.writeText("ID_API=$id\nAPI_HASH=$hash\n")
            abrirBaixador()
        }
        painel.addView(botao)

        setContentView(rolagem)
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
