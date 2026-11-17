
package com.msimobile

import android.app.Activity
import android.os.Bundle
import android.os.Build
import android.os.IBinder
import android.graphics.Color
import android.util.DisplayMetrics
import android.view.View
import android.widget.*
import android.content.pm.PackageManager
import android.content.ComponentName
import android.content.ServiceConnection
import rikka.shizuku.Shizuku

class MainActivity : Activity() {

    private val bg = Color.rgb(14, 16, 20)
    private val panel = Color.rgb(29, 33, 41)
    private val red = Color.rgb(235, 55, 65)
    private val muted = Color.rgb(166, 174, 188)

    private val permissionCode = 1001

    private lateinit var shizukuStatus: TextView
    private lateinit var deviceInfo: TextView

    private var commandService: IShizukuCommand? = null
    private var serviceBound = false
    private var basicDeviceInfo = ""

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(this, ShizukuCommandService::class.java)
        )
            .daemon(false)
            .processNameSuffix("msi")
            .tag("MSI_MOBILE")
            .version(1)
    }

    private val userServiceConnection = object : ServiceConnection {

        override fun onServiceConnected(
            name: ComponentName?,
            service: IBinder?
        ) {
            commandService = IShizukuCommand.Stub.asInterface(service)

            runOnUiThread {
                shizukuStatus.text = "Conectado • Serviço MSI ativo"
                readShizukuDisplayInfo()
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            commandService = null
            serviceBound = false

            runOnUiThread {
                if (::shizukuStatus.isInitialized) {
                    shizukuStatus.text = "Serviço Shizuku desconectado"
                }
            }
        }
    }

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { code, result ->
            if (code == permissionCode) {
                runOnUiThread {
                    if (result == PackageManager.PERMISSION_GRANTED) {
                        shizukuStatus.text = "Autorizado • Conectando serviço..."
                        bindShizukuService()
                    } else {
                        shizukuStatus.text = "Autorização não concedida"
                        Toast.makeText(
                            this,
                            "Autorização não concedida",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }

    private val binderReceivedListener =
        Shizuku.OnBinderReceivedListener {
            runOnUiThread { updateShizukuStatus() }
        }

    private val binderDeadListener =
        Shizuku.OnBinderDeadListener {
            runOnUiThread {
                if (::shizukuStatus.isInitialized) {
                    shizukuStatus.text = "Shizuku desconectado"
                }
                commandService = null
                serviceBound = false
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = bg
        window.navigationBarColor = bg

        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListener(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setBackgroundColor(bg)
        }

        val scroll = ScrollView(this).apply {
            addView(page)
        }

        page.addView(label("MSI MOBILE", 28f, Color.WHITE, true))
        page.addView(label("ANDROID GAMING CONTROL", 12f, red, true))
        page.addView(space(22))

        val status = card()
        status.addView(label("PAINEL DO DISPOSITIVO", 13f, muted, true))
        status.addView(
            label("Detecção automática do aparelho", 17f, Color.WHITE, true)
        )

        deviceInfo = label(
            "Aguardando leitura das informações...",
            13f, muted, false
        )
        status.addView(deviceInfo)

        val detectButton = button("DETECTAR MEU DISPOSITIVO")
        detectButton.setOnClickListener {
            readDeviceInfo()
            readShizukuDisplayInfo()
        }
        status.addView(detectButton)

        page.addView(status)
        page.addView(space(16))

        val connectionCard = card()
        connectionCard.addView(label("CONEXÃO SHIZUKU", 14f, red, true))

        shizukuStatus = label(
            "Verificando conexão...",
            14f, muted, false
        )
        connectionCard.addView(shizukuStatus)

        val connectButton = button("CONECTAR AO SHIZUKU")
        connectButton.setOnClickListener {
            requestShizukuPermission()
        }
        connectionCard.addView(connectButton)

        page.addView(connectionCard)

        page.addView(space(16))
        page.addView(section("TELA E DENSIDADE"))

        val resolutionInput = EditText(this).apply {
            hint = "Resolução (ex.: 2400x1080)"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setBackgroundColor(panel)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            isFocusable = false
        }
        page.addView(resolutionInput, matchWrap())

        page.addView(space(8))

        val densityInput = EditText(this).apply {
            hint = "Densidade DPI"
            setSingleLine(true)
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            setBackgroundColor(panel)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            isFocusable = false
        }
        page.addView(densityInput, matchWrap())

        page.addView(space(8))

        val apply = button("APLICAR CONFIGURAÇÕES")
        apply.isEnabled = false
        apply.alpha = 0.55f
        page.addView(apply)

        page.addView(
            label(
                "Alterações de resolução e DPI serão implementadas na próxima etapa.",
                12f, muted, false
            )
        )

        page.addView(space(18))
        page.addView(section("PERFIS DE JOGO"))

        val ff = button("FREE FIRE • PERFIL PERSONALIZADO")
        ff.isEnabled = false
        ff.alpha = 0.55f
        page.addView(ff)

        page.addView(space(8))

        val restore = button("RESTAURAR CONFIGURAÇÕES ORIGINAIS")
        restore.isEnabled = false
        restore.alpha = 0.55f
        page.addView(restore)

        page.addView(space(20))
        page.addView(
            label("Versão 0.1.0 • MSI Mobile", 11f, muted, false)
        )

        setContentView(scroll)

        readDeviceInfo(resolutionInput, densityInput)
        updateShizukuStatus()
    }

    private fun readDeviceInfo(
        resolutionInput: EditText? = null,
        densityInput: EditText? = null
    ) {
        try {
            val metrics = DisplayMetrics()

            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)

            val manufacturer = Build.MANUFACTURER
            val model = Build.MODEL
            val resolution = "${metrics.widthPixels} x ${metrics.heightPixels}"
            val dpi = metrics.densityDpi
            val smallestWidth = resources.configuration.smallestScreenWidthDp

            basicDeviceInfo = """
                Fabricante: $manufacturer
                Modelo: $model
                Resolução: $resolution pixels
                Densidade: $dpi DPI
                Menor largura: $smallestWidth dp
            """.trimIndent()

            deviceInfo.text = basicDeviceInfo

            resolutionInput?.setText(resolution.replace(" ", ""))
            densityInput?.setText(dpi.toString())

        } catch (e: Exception) {
            deviceInfo.text = "Erro na leitura: ${e.message}"
        }
    }

    private fun requestShizukuPermission() {
        if (!Shizuku.pingBinder()) {
            shizukuStatus.text = "Shizuku não está conectado."
            return
        }

        if (Shizuku.checkSelfPermission() ==
            PackageManager.PERMISSION_GRANTED
        ) {
            shizukuStatus.text = "Autorizado • Conectando serviço..."
            bindShizukuService()
            return
        }

        Shizuku.requestPermission(permissionCode)
    }

    private fun bindShizukuService() {
        if (!Shizuku.pingBinder()) {
            shizukuStatus.text = "Shizuku não está conectado."
            return
        }

        if (serviceBound) return

        try {
            Shizuku.bindUserService(
                userServiceArgs,
                userServiceConnection
            )
            serviceBound = true
            shizukuStatus.text = "Solicitando conexão com o serviço..."
        } catch (e: Exception) {
            shizukuStatus.text = "Erro ao conectar: ${e.message}"
        }
    }

    private fun readShizukuDisplayInfo() {
        val service = commandService

        if (service == null) {
            shizukuStatus.text = "Aguardando serviço Shizuku..."
            return
        }

        Thread {
            try {
                val result = service.getDisplayInfo()

                runOnUiThread {
                    deviceInfo.text = """
                        $basicDeviceInfo

                        LEITURA VIA SHIZUKU:
                        $result
                    """.trimIndent()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    shizukuStatus.text = "Erro na leitura: ${e.message}"
                }
            }
        }.start()
    }

    private fun updateShizukuStatus() {
        if (!::shizukuStatus.isInitialized) return

        if (!Shizuku.pingBinder()) {
            shizukuStatus.text = "Aguardando Shizuku..."
            return
        }

        shizukuStatus.text =
            if (Shizuku.checkSelfPermission() ==
                PackageManager.PERMISSION_GRANTED
            ) {
                "Conectado • Autorizado"
            } else {
                "Serviço encontrado • Aguardando autorização"
            }
    }

    override fun onResume() {
        super.onResume()
        updateShizukuStatus()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)

        if (serviceBound) {
            try {
                Shizuku.unbindUserService(
                    userServiceArgs,
                    userServiceConnection,
                    true
                )
            } catch (_: Exception) {
            }
        }

        super.onDestroy()
    }

    private fun section(s: String) =
        label(s, 14f, red, true)

    private fun label(
        s: String,
        size: Float,
        color: Int,
        bold: Boolean
    ): TextView =
        TextView(this).apply {
            text = s
            textSize = size
            setTextColor(color)

            if (bold) {
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            }

            setPadding(0, dp(4), 0, dp(7))
        }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
        setBackgroundColor(panel)
    }

    private fun button(s: String) = Button(this).apply {
        text = s
        setTextColor(Color.WHITE)
        setBackgroundColor(red)
        isAllCaps = false
    }

    private fun space(h: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(h))
    }

    private fun matchWrap() =
        LinearLayout.LayoutParams(-1, dp(52)).apply {
            bottomMargin = dp(4)
        }

    private fun dp(v: Int) =
        (v * resources.displayMetrics.density).toInt()
}
