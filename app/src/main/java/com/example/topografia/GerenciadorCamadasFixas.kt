package com.example.topografia

import android.content.Context
import android.content.Intent
import android.location.Location
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds

/**
 * Uma entidade fixa já com seu bounding box pré-calculado, para permitir
 * filtragem rápida por viewport sem percorrer todas as coordenadas a cada frame.
 */
private class EntidadeFixaIndexada(
    val entidade: EntidadeSig,
    val bounds: LatLngBounds,
    val center: LatLng
)

/**
 * Gerencia as camadas permanentes embutidas no APK (assets/camadas (arquivos .geojson)).
 *
 * Diferente das camadas de uma Obra (que são serializadas junto com o projeto),
 * estas camadas:
 *  - São carregadas uma única vez por sessão de app (cache em memória, não em disco)
 *  - Têm sua visibilidade persistida em SharedPreferences (não no arquivo da Obra)
 *  - São filtradas por viewport antes de desenhar, para não travar o app com
 *    camadas de dezenas de milhares de feições
 */
object GerenciadorCamadasFixas {

    private const val PREFS_NOME = "CAMADAS_FIXAS_VISIBILIDADE"

    // Cache em memória: idEstavel -> lista de entidades já indexadas com bounding box.
    // ConcurrentHashMap porque é escrito por uma background thread (preIndexarCamada)
    // e lido pela main thread ao mesmo tempo — um mutableMapOf comum não é seguro aqui
    // (risco de corrupção/crash esporádico sob concorrência).
    private val cacheEntidades = java.util.concurrent.ConcurrentHashMap<String, List<EntidadeFixaIndexada>>()

    // Evita disparar duas Threads carregando a mesma camada ao mesmo tempo
    // Compatível com API 23 (Android 6.0)
    private val carregandoAgora = java.util.Collections.newSetFromMap(java.util.concurrent.ConcurrentHashMap<String, Boolean>())

    // Limite de segurança: nº máximo de feições desenhadas de uma só vez por camada.
    // Evita ANR quando o usuário dá zoom-out numa camada pesada com muita coisa visível.
    const val LIMITE_FEICOES_POR_REDESENHO = 400 // Reduzido para Montana

    private fun ehCamadaGigante(idEstavel: String): Boolean {
        return idEstavel == "FIXA_LOTES" || idEstavel == "FIXA_POSTES" || idEstavel == "FIXA_LOGRADOUROS"
    }

    /**
     * Retorna a lista de camadas fixas já como objetos CamadaSig, prontos para
     * entrar em GerenciadorCamadasSig.listaCamadas e serem exibidos no
     * dialog/adapter de camadas já existente no app.
     */
    fun obterCamadasComoCamadaSig(context: Context): List<CamadaSig> {
        val prefs = context.getSharedPreferences(PREFS_NOME, Context.MODE_PRIVATE)
        return CamadaFixaConfig.camadas.map { meta ->
            val visivelSalvo = prefs.getBoolean(meta.idEstavel, meta.visivelPorPadrao)
            CamadaSig(
                id = meta.idEstavel,
                nome = meta.nomeExibicao,
                tipoGeometria = meta.tipoGeometria,
                visivel = visivelSalvo,
                ehImportada = false,
                ehFixaDoApp = true,
                arquivoAsset = meta.arquivoAsset,
                corHex = String.format("#%06X", 0xFFFFFF and meta.corPadrao),
                filtroRaioAtivo = meta.filtroRaioPadrao
            )
        }
    }

    /**
     * Persiste a visibilidade escolhida pelo usuário para uma camada fixa.
     * Chamar sempre que o checkbox de uma camada com ehFixaDoApp = true for alterado.
     */
    fun salvarVisibilidade(context: Context, idEstavel: String, visivel: Boolean) {
        context.getSharedPreferences(PREFS_NOME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(idEstavel, visivel)
            .apply()
    }

    /**
     * Retorna o ID de quadra de uma entidade, tentando diversas chaves possíveis.
     * Valida contra IDs nulos ou vazios.
     */
    private fun extrairIdQuadra(entidade: EntidadeSig): String? {
        val rawId = entidade.atributos["idquadra"] 
            ?: entidade.atributos["cdquadra"] 
            ?: entidade.atributos["mslinkquad"] 
            ?: entidade.atributos["id_quadra"]
            ?: entidade.atributos["mslink"]
        
        if (rawId == null || rawId.isBlank() || rawId == "0" || rawId == "null") return null
        return rawId
    }

    /**
     * Carrega (se ainda não estiver em cache) e retorna as entidades de uma camada
     * fixa, filtradas pelos limites atuais do mapa (viewport).
     */
    fun obterEntidadesNoViewport(
        context: Context,
        idEstavel: String,
        limites: LatLngBounds,
        idsPermitidos: Set<String>? = null
    ): List<EntidadeSig> {
        if (ehCamadaGigante(idEstavel)) {
            val meta = CamadaFixaConfig.camadas.find { it.idEstavel == idEstavel } ?: return emptyList()
            return try {
                val inputStream = context.assets.open("camadas/${meta.arquivoAsset}")
                // No viewport, não filtramos por distância centro, mas passamos os IDs permitidos
                GeoJsonParserUtils.parseGeoJsonStreamingFiltered(
                    inputStream, idsPermitidos, LIMITE_FEICOES_POR_REDESENHO
                )
            } catch (e: Exception) { emptyList() }
        }

        val indexadas = cacheEntidades[idEstavel]
            ?: run {
                preIndexarCamada(context, idEstavel)
                return emptyList()
            }

        if (indexadas.isEmpty()) return emptyList()

        return indexadas.asSequence()
            .filter { limites.intersects(it.bounds) }
            .filter { item ->
                if (idsPermitidos != null) {
                    val qid = extrairIdQuadra(item.entidade)
                    qid != null && idsPermitidos.contains(qid)
                } else true
            }
            .map { it.entidade }
            .take(LIMITE_FEICOES_POR_REDESENHO)
            .toList()
    }

    /**
     * Retorna as entidades cuja distância do centro indicado seja menor ou igual a raioMeters.
     */
    fun obterEntidadesNoRaio(
        context: Context,
        idEstavel: String,
        centro: LatLng,
        raioMeters: Double,
        limites: LatLngBounds? = null,
        idsPermitidos: Set<String>? = null
    ): List<EntidadeSig> {
        if (ehCamadaGigante(idEstavel)) {
            val meta = CamadaFixaConfig.camadas.find { it.idEstavel == idEstavel } ?: return emptyList()
            return try {
                val inputStream = context.assets.open("camadas/${meta.arquivoAsset}")
                GeoJsonParserUtils.parseGeoJsonStreamingFiltered(
                    inputStream, idsPermitidos, LIMITE_FEICOES_POR_REDESENHO, centro, raioMeters
                )
            } catch (e: Exception) { emptyList() }
        }

        val indexadas = cacheEntidades[idEstavel]
            ?: run {
                preIndexarCamada(context, idEstavel)
                return emptyList()
            }

        if (indexadas.isEmpty()) return emptyList()

        return indexadas.asSequence()
            .filter { item ->
                if (idsPermitidos != null) {
                    val qid = extrairIdQuadra(item.entidade)
                    qid != null && idsPermitidos.contains(qid)
                } else true
            }
            .filter { limites == null || limites.intersects(it.bounds) }
            .filter {
                val results = FloatArray(1)
                Location.distanceBetween(centro.latitude, centro.longitude, it.center.latitude, it.center.longitude, results)
                results[0] <= raioMeters
            }
            .map { it.entidade }
            .let { if (limites != null) it.take(LIMITE_FEICOES_POR_REDESENHO) else it.take(1000) }
            .toList()
    }

    /**
     * Quantas feições existem no total numa camada (para exibir contagem/avisos na UI),
     * sem precisar desenhar nada. Retorna -1 se a camada ainda não estiver em cache
     * (e dispara o carregamento em background — chame de novo em resposta ao broadcast
     * ACTION_CAMADAS_INDEXADAS se precisar do valor exato).
     */
    fun obterTotalFeicoes(context: Context, idEstavel: String): Int {
        val cache = cacheEntidades[idEstavel]
        if (cache != null) return cache.size
        preIndexarCamada(context, idEstavel)
        return -1
    }

    /** Libera o cache em memória (ex: em onLowMemory ou ao trocar de obra, se desejado). */
    fun limparCache() {
        cacheEntidades.clear()
    }

    private fun carregarEIndexar(context: Context, idEstavel: String): List<EntidadeFixaIndexada> {
        val meta = CamadaFixaConfig.camadas.find { it.idEstavel == idEstavel } ?: return emptyList()

        val inputStream = try {
            context.assets.open("camadas/${meta.arquivoAsset}")
        } catch (e: Exception) {
            e.printStackTrace()
            return emptyList()
        }

        // NOVO MÉTODO STREAMING: Muito mais rápido e econômico
        val entidades = GeoJsonParserUtils.parseGeoJsonStreamingFiltered(inputStream)

        return entidades.mapNotNull { entidade ->
            if (entidade.coordenadas.isEmpty()) return@mapNotNull null
            val builder = LatLngBounds.Builder()
            for (c in entidade.coordenadas) builder.include(c)
            val bounds = try { builder.build() } catch (e: Exception) { LatLngBounds(entidade.coordenadas[0], entidade.coordenadas[0]) }
            
            // centro aproximado usando o centro do bounds (suficiente para filtro por raio curto)
            val sw = bounds.southwest
            val ne = bounds.northeast
            val centerLat = (sw.latitude + ne.latitude) / 2.0
            val centerLon = (sw.longitude + ne.longitude) / 2.0
            val center = LatLng(centerLat, centerLon)
            entidade.camadaId = idEstavel
            EntidadeFixaIndexada(entidade, bounds, center)
        }
    }

    /**
     * Inicia a indexação de uma camada em background (se ainda não estiver em cache).
     * Quando concluída, envia uma broadcast ACTION_CAMADAS_INDEXADAS para que
     * listeners (ex.: o Fragment de mapa) possam redesenhar.
     */
    fun preIndexarCamada(context: Context, idEstavel: String) {
        if (cacheEntidades.containsKey(idEstavel)) return
        // Garante que só uma Thread por camada seja disparada, mesmo se chamado
        // várias vezes em sequência rápida (ex.: vários eventos de câmera seguidos).
        if (!carregandoAgora.add(idEstavel)) return

        val appContext = context.applicationContext
        Thread {
            try {
                // carrega e indexa (poderá lançar exceção, capturamos)
                val list = carregarEIndexar(appContext, idEstavel)
                cacheEntidades[idEstavel] = list
                // notifica interessados
                try {
                    val intent = Intent(ACTION_CAMADAS_INDEXADAS)
                    intent.putExtra("idEstavel", idEstavel)
                    appContext.sendBroadcast(intent)
                } catch (_: Exception) {}
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                carregandoAgora.remove(idEstavel)
            }
        }.start()
    }

    const val ACTION_CAMADAS_INDEXADAS = "com.example.topografia.ACTION_CAMADAS_INDEXADAS"

    /**
     * Busca uma quadra que contenha o ponto (lat, lon) e retorna seu ID.
     * Útil para herança automática de atributos em novas coletas.
     */
    fun detectarIdQuadraNaPosicao(lat: Double, lon: Double): String? {
        val indexadas = cacheEntidades["FIXA_QUADRAS"] ?: return null
        val ponto = LatLng(lat, lon)

        for (item in indexadas) {
            // Verifica se o ponto está dentro do bounding box da quadra primeiro (rápido)
            if (item.bounds.contains(ponto)) {
                // Verificação precisa: Ponto em Polígono
                if (GeoUtils.pontoEstaNoPoligono(ponto, item.entidade.coordenadas)) {
                    return extrairIdQuadra(item.entidade)
                }
            }
        }
        return null
    }

    /**
     * Identifica o ID da quadra que intersecta um círculo (centro + raio + margem).
     * Retorna o atributo 'idquadra' (ou similar) da primeira quadra encontrada.
     */
    fun detectarIdQuadraNoRaio(
        centro: LatLng,
        raioMeters: Double,
        margemMeters: Double
    ): String? {
        val indexadas = cacheEntidades["FIXA_QUADRAS"] ?: return null
        val buscaTotal = raioMeters + margemMeters

        for (item in indexadas) {
            val results = FloatArray(1)
            Location.distanceBetween(centro.latitude, centro.longitude, item.center.latitude, item.center.longitude, results)
            
            // Filtro rápido por distância do centro do polígono
            if (results[0] <= buscaTotal + 100) { // +100m margem grossa pra polígonos longos
                val distReal = calcularDistanciaMinimaPontoGeometria(centro, item.entidade.coordenadas)
                if (distReal <= buscaTotal) {
                    return extrairIdQuadra(item.entidade)
                }
            }
        }
        return null
    }

    /**
     * Retorna um Set com todos os IDs de quadras que intersectam o viewport atual.
     * Usado para filtrar camadas gigantes (Lotes) sem precisar do Modo Quadra manual.
     */
    fun obterIdsQuadrasNoViewport(limites: LatLngBounds): Set<String> {
        val indexadas = cacheEntidades["FIXA_QUADRAS"] ?: return emptySet()
        return indexadas.asSequence()
            .filter { limites.intersects(it.bounds) }
            .mapNotNull { extrairIdQuadra(it.entidade) }
            .toSet()
    }

    /**
     * Versão otimizada que busca apenas IDs de quadras que tocam o círculo do raio.
     * Reduz drasticamente o número de feições processadas pelo streaming parser.
     */
    fun obterIdsQuadrasNoRaio(centro: LatLng, raioMeters: Double): Set<String> {
        val indexadas = cacheEntidades["FIXA_QUADRAS"] ?: return emptySet()
        return indexadas.asSequence()
            .filter { indexada ->
                val results = FloatArray(1)
                Location.distanceBetween(centro.latitude, centro.longitude, indexada.center.latitude, indexada.center.longitude, results)
                val distCenter = results[0]

                if (distCenter <= raioMeters) return@filter true

                // Verificação precisa se o raio toca o perímetro da quadra
                val minDist = calcularDistanciaMinimaPontoGeometria(centro, indexada.entidade.coordenadas)
                minDist <= raioMeters
            }
            .mapNotNull { extrairIdQuadra(it.entidade) }
            .toSet()
    }

    /**
     * Versão precisa com interseção círculo×polígono.
     */
    fun obterEntidadesNoRaioPreciso(
        context: Context,
        idEstavel: String,
        centro: LatLng,
        raioMeters: Double,
        limites: LatLngBounds? = null,
        idsPermitidos: Set<String>? = null
    ): List<EntidadeSig> {
        if (ehCamadaGigante(idEstavel)) {
            val meta = CamadaFixaConfig.camadas.find { it.idEstavel == idEstavel } ?: return emptyList()
            return try {
                val inputStream = context.assets.open("camadas/${meta.arquivoAsset}")
                GeoJsonParserUtils.parseGeoJsonStreamingFiltered(
                    inputStream, idsPermitidos, LIMITE_FEICOES_POR_REDESENHO, centro, raioMeters
                )
            } catch (e: Exception) { emptyList() }
        }

        val indexadas = cacheEntidades[idEstavel]
            ?: run {
                preIndexarCamada(context, idEstavel)
                return emptyList()
            }

        if (indexadas.isEmpty()) return emptyList()

        return indexadas.asSequence()
            .filter { item ->
                if (idsPermitidos != null) {
                    val qid = extrairIdQuadra(item.entidade)
                    qid != null && idsPermitidos.contains(qid)
                } else true
            }
            .filter { limites == null || limites.intersects(it.bounds) }
            .filter { indexada ->
                val results = FloatArray(1)
                Location.distanceBetween(centro.latitude, centro.longitude, indexada.center.latitude, indexada.center.longitude, results)
                val distCenter = results[0]

                if (distCenter <= raioMeters) return@filter true

                val minDist = calcularDistanciaMinimaPontoGeometria(centro, indexada.entidade.coordenadas)
                minDist <= raioMeters
            }
            .map { it.entidade }
            .take(LIMITE_FEICOES_POR_REDESENHO)
            .toList()
    }

    /**
     * Calcula a distância mínima (em metros) de um ponto a uma geometria (list de coordenadas).
     * Usa aproximação plana local (equirectangular) válida para distâncias curtas (< 1 km).
     */
    private fun calcularDistanciaMinimaPontoGeometria(ponto: LatLng, coordenadas: List<LatLng>): Double {
        if (coordenadas.isEmpty()) return Double.MAX_VALUE
        if (coordenadas.size == 1) {
            val results = FloatArray(1)
            Location.distanceBetween(ponto.latitude, ponto.longitude, coordenadas[0].latitude, coordenadas[0].longitude, results)
            return results[0].toDouble()
        }

        var minDist = Double.MAX_VALUE

        // Checa distância a cada aresta do polígono/linestring
        for (i in 0 until coordenadas.size - 1) {
            val a = coordenadas[i]
            val b = coordenadas[i + 1]
            val dist = calcularDistanciaMinimaPontoSegmento(ponto, a, b)
            if (dist < minDist) minDist = dist
        }

        // Se for um polígono fechado, também checa aresta final -> primeira
        if (coordenadas.size >= 3) {
            val a = coordenadas.last()
            val b = coordenadas.first()
            val dist = calcularDistanciaMinimaPontoSegmento(ponto, a, b)
            if (dist < minDist) minDist = dist
        }

        return minDist
    }

    /**
     * Calcula distância (em metros) de um ponto ao segmento de linha (a, b).
     * Usa projeção e geometria plana local.
     */
    private fun calcularDistanciaMinimaPontoSegmento(ponto: LatLng, a: LatLng, b: LatLng): Double {
        val refLat = ponto.latitude
        val refLon = ponto.longitude

        val mpd = metersPerDegreeLongitude(refLat)
        val mpl = metersPerDegreeLatitude()

        val ax = (a.longitude - refLon) * mpd
        val ay = (a.latitude - refLat) * mpl
        val bx = (b.longitude - refLon) * mpd
        val by = (b.latitude - refLat) * mpl

        val px = 0.0
        val py = 0.0

        val vx = bx - ax
        val vy = by - ay
        val wx = px - ax
        val wy = py - ay

        val c1 = vx * wx + vy * wy
        val c2 = vx * vx + vy * vy

        val t = if (c2 <= 0.0) 0.0 else (c1 / c2).coerceIn(0.0, 1.0)

        val projx = ax + t * vx
        val projy = ay + t * vy

        val dx = projx - px
        val dy = projy - py

        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    private fun metersPerDegreeLatitude(): Double = 111132.92
    private fun metersPerDegreeLongitude(lat: Double): Double = 111412.84 * kotlin.math.cos(Math.toRadians(lat)) - 93.5 * kotlin.math.cos(3.0 * Math.toRadians(lat))

    private fun calcularBounds(coordenadas: List<LatLng>): LatLngBounds? {
        if (coordenadas.isEmpty()) return null
        val builder = LatLngBounds.Builder()
        for (c in coordenadas) builder.include(c)
        return try {
            builder.build()
        } catch (e: Exception) {
            // Pode falhar se só houver 1 ponto degenerado; usa um bounds mínimo em torno dele
            val p = coordenadas[0]
            LatLngBounds(p, p)
        }
    }

    /**
     * Extensão simples para verificar se dois LatLngBounds se interceptam.
     */
    private fun LatLngBounds.intersects(other: LatLngBounds): Boolean {
        // Verifica latitude
        val latIntersects = this.southwest.latitude <= other.northeast.latitude &&
                other.southwest.latitude <= this.northeast.latitude
        
        // Verifica longitude (simplificado, sem tratar cruzamento do meridiano 180 para camadas locais)
        val lngIntersects = this.southwest.longitude <= other.northeast.longitude &&
                other.southwest.longitude <= this.northeast.longitude
        
        return latIntersects && lngIntersects
    }
}
