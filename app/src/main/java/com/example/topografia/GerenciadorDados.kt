package com.example.topografia

import android.content.Context
import android.content.Context.MODE_PRIVATE
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object GerenciadorDados {

    private const val PREFS_NAME = "TOPOGRAFIA_PREFS"
    private const val KEY_CODIGOS = "BIBLIOTECA_CODIGOS"
    private const val KEY_OBRAS_JSON = "LISTA_OBRAS_SAVE"
    private const val KEY_ULTIMA_OBRA_ID = "ULTIMA_OBRA_ID"
    
    // Chaves de Tolerância
    private const val KEY_EPOCHS = "TOL_EPOCHS"
    private const val KEY_CHECK_PRECISION = "TOL_CHECK_PRECISION"
    private const val KEY_LIMIT_H = "TOL_LIMIT_H"
    private const val KEY_LIMIT_V = "TOL_LIMIT_V"
    private const val KEY_CHECK_GDOP = "TOL_CHECK_GDOP"
    private const val KEY_LIMIT_GDOP = "TOL_LIMIT_GDOP"
    private const val KEY_CHECK_MEAN = "TOL_CHECK_MEAN"
    private const val KEY_LIMIT_MEAN_H = "TOL_LIMIT_MEAN_H"
    private const val KEY_LIMIT_MEAN_V = "TOL_LIMIT_MEAN_V"
    
    // Chaves RTK
    private const val KEY_RTK_CONFIG = "RTK_CONFIG_JSON"
    private const val KEY_ULTIMA_CONFIG_BASE_ROVER = "ULTIMA_CONFIG_BASE_ROVER_JSON"
    private const val PREFS_GNSS_CONFIG = "GNSS_CONFIG"

    private val codigosPadrao = listOf("SIG LOTES", "EIXO", "MFIO", "CERCA", "POSTE", "ARVORE", "MURO", "VALO")

    // --- GESTÃO RTK ---
    data class ConfiguracaoRTK(
        val modo: String = "ROVER",           // BASE ou ROVER
        val baseLatitude: Double? = null,     // Base Lat
        val baseLongitude: Double? = null,    // Base Lon
        val baseAltitude: Double? = null,     // Base Alt
        val baseNome: String = "Base Station",
        val frequenciaUHF: Double = 465.0,    // MHz; canal 5 observado nos receptores desta obra
        val exigirRTKFix: Boolean = true
    )

    data class BaseReference(
        val latitude: Double,
        val longitude: Double,
        val altitude: Double,
        val nomeLocal: String,
        val descricao: String? = null,
        val criadoEm: Long = System.currentTimeMillis()
    )

    data class ConfiguracaoBaseRoverPersistida(
        val datum: String = "SIRGAS2000",
        val fuso: Int = 22,
        val hemisferio: String = "S",
        val metodo: String = "MEDIA_GNSS",
        val perfilBase: Int = 0,
        val codigoBase: String = "",
        val idBaseRtk: String = "0",
        val registrarBruto: Boolean = false,
        val canalUhf: Int = 5,
        val modeloAntena: String = "GMXZENITH25",
        val modeloRadio: String = "Microhard nL400",
        val mascaraElevacao: String = "15",
        val usarGlonass: Boolean = true,
        val usarBeiDou: Boolean = true,
        val usarGalileo: Boolean = true,
        val usarSbas: Boolean = false,
        val frequenciaPosicao: Int = 1,
        val registrarPosProcessamento: Boolean = false,
        val taxaRegistroPp: Int = 1,
        val tipoArquivoPp: String = "Default (M00)"
    )

    fun obterConfiguracaoRTK(context: Context): ConfiguracaoRTK {
        val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val json = prefs.getString(KEY_RTK_CONFIG, null)
        return if (json == null) {
            ConfiguracaoRTK()
        } else {
            Gson().fromJson(json, ConfiguracaoRTK::class.java)
        }
    }

    fun salvarConfiguracaoRTK(context: Context, config: ConfiguracaoRTK) {
        val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val json = Gson().toJson(config)
        prefs.edit().putString(KEY_RTK_CONFIG, json).apply()
    }

    /** Perfil t?cnico para iniciar uma nova Base, sem dados de sess?o ou MACs. */
    fun obterUltimaConfiguracaoBaseRover(context: Context): ConfiguracaoBaseRoverPersistida? {
        val prefs = context.getSharedPreferences(PREFS_GNSS_CONFIG, MODE_PRIVATE)
        val json = prefs.getString(KEY_ULTIMA_CONFIG_BASE_ROVER, null) ?: return null
        return try {
            Gson().fromJson(json, ConfiguracaoBaseRoverPersistida::class.java)
        } catch (_: Exception) {
            null
        }
    }

    fun salvarUltimaConfiguracaoBaseRover(context: Context, config: ConfiguracaoBaseRoverPersistida) {
        val prefs = context.getSharedPreferences(PREFS_GNSS_CONFIG, MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ULTIMA_CONFIG_BASE_ROVER, Gson().toJson(config))
            .apply()
    }

    // --- GESTÃO DE PERSISTÊNCIA DE OBRAS ---
    fun salvarTodasAsObras(context: Context, lista: List<Obra>) {
        // Agora salvamos cada obra em seu próprio arquivo para robustez
        for (obra in lista) {
            GerenciadorArquivosObra.salvarObra(context, obra)
        }
        
        // Também limpamos a chave antiga do SharedPreferences após a migração bem-sucedida
        val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        if (prefs.contains(KEY_OBRAS_JSON)) {
            prefs.edit().remove(KEY_OBRAS_JSON).apply()
        }
    }

    /**
     * Salva apenas uma obra específica (Mais eficiente).
     */
    fun salvarObra(context: Context, obra: Obra) {
        GerenciadorArquivosObra.salvarObra(context, obra)
    }

    fun carregarObrasSalvas(context: Context): MutableList<Obra> {
        // Primeiro, tentamos carregar dos arquivos individuais (Novo método leve)
        val listaMetadados = GerenciadorArquivosObra.listarMetadadosObras(context)
        
        if (listaMetadados.isNotEmpty()) {
            return listaMetadados.toMutableList()
        }

        // Caso a lista de arquivos esteja vazia, tentamos migrar das SharedPreferences (Método Antigo)
        val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val json = prefs.getString(KEY_OBRAS_JSON, null)
        
        return if (json == null) {
            mutableListOf()
        } else {
            try {
                val type = object : TypeToken<MutableList<Obra>>() {}.type
                val listaLegada: MutableList<Obra> = Gson().fromJson(json, type)
                
                // MIGRAR PARA ARQUIVOS: Salva cada obra legada individualmente
                if (listaLegada.isNotEmpty()) {
                    salvarTodasAsObras(context, listaLegada)
                }
                listaLegada
            } catch (e: Exception) {
                mutableListOf()
            }
        }
    }

    // --- GESTÃO DE ÚLTIMA OBRA ---
    fun salvarUltimaObraAtiva(context: Context, id: Long) {
        val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        prefs.edit().putLong(KEY_ULTIMA_OBRA_ID, id).apply()
    }

    fun obterUltimaObraAtiva(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        return prefs.getLong(KEY_ULTIMA_OBRA_ID, -1L)
    }

    // --- GESTÃO DE CÓDIGOS ---
    fun obterBibliotecaCodigos(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val codigosSalvos = prefs.getString(KEY_CODIGOS, null)
        return if (codigosSalvos == null) {
            salvarBibliotecaCodigos(context, codigosPadrao)
            codigosPadrao
        } else {
            codigosSalvos.split(",").filter { it.isNotEmpty() }
        }
    }

    fun salvarBibliotecaCodigos(context: Context, lista: List<String>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        prefs.edit().putString(KEY_CODIGOS, lista.joinToString(",")).apply()
    }

    // --- GESTÃO DE TOLERÂNCIAS ---
    data class ConfiguracaoTolerancia(
        val epochs: Int = 1,
        val verificarPrecisao: Boolean = true,
        val limiteH: Double = 0.03,
        val limiteV: Double = 0.05,
        val verificarGdop: Boolean = true,
        val limiteGdop: Double = 3.0,
        val verificarMedia: Boolean = false,
        val limiteMediaH: Double = 0.02,
        val limiteMediaV: Double = 0.03
    )

    fun obterTolerancias(context: Context): ConfiguracaoTolerancia {
        val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        return ConfiguracaoTolerancia(
            epochs = prefs.getInt(KEY_EPOCHS, 1),
            verificarPrecisao = prefs.getBoolean(KEY_CHECK_PRECISION, true),
            limiteH = Double.fromBits(prefs.getLong(KEY_LIMIT_H, java.lang.Double.doubleToRawLongBits(0.03))),
            limiteV = Double.fromBits(prefs.getLong(KEY_LIMIT_V, java.lang.Double.doubleToRawLongBits(0.05))),
            verificarGdop = prefs.getBoolean(KEY_CHECK_GDOP, true),
            limiteGdop = Double.fromBits(prefs.getLong(KEY_LIMIT_GDOP, java.lang.Double.doubleToRawLongBits(3.0))),
            verificarMedia = prefs.getBoolean(KEY_CHECK_MEAN, false),
            limiteMediaH = Double.fromBits(prefs.getLong(KEY_LIMIT_MEAN_H, java.lang.Double.doubleToRawLongBits(0.02))),
            limiteMediaV = Double.fromBits(prefs.getLong(KEY_LIMIT_MEAN_V, java.lang.Double.doubleToRawLongBits(0.03)))
        )
    }

    fun salvarTolerancias(context: Context, config: ConfiguracaoTolerancia) {
        val prefs = context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        prefs.edit().apply {
            putInt(KEY_EPOCHS, config.epochs)
            putBoolean(KEY_CHECK_PRECISION, config.verificarPrecisao)
            putLong(KEY_LIMIT_H, java.lang.Double.doubleToRawLongBits(config.limiteH))
            putLong(KEY_LIMIT_V, java.lang.Double.doubleToRawLongBits(config.limiteV))
            putBoolean(KEY_CHECK_GDOP, config.verificarGdop)
            putLong(KEY_LIMIT_GDOP, java.lang.Double.doubleToRawLongBits(config.limiteGdop))
            putBoolean(KEY_CHECK_MEAN, config.verificarMedia)
            putLong(KEY_LIMIT_MEAN_H, java.lang.Double.doubleToRawLongBits(config.limiteMediaH))
            putLong(KEY_LIMIT_MEAN_V, java.lang.Double.doubleToRawLongBits(config.limiteMediaV))
        }.apply()
    }
}
