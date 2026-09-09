package com.example.topografia

/**
 * Regras determinísticas de organização da obra. Não conecta nem configura
 * receptores: apenas registra o contexto operacional informado pelo operador.
 */
object NucleoObra {
    fun atualizarSistemaCoordenadas(obra: Obra, sistema: SistemaCoordenadasObra) {
        require(sistema.datumIndex in 0..3) { "Sistema de coordenadas inválido" }
        require(sistema.zonaUtmIndex >= 0) { "Zona UTM inválida" }
        obra.configuracao.sistemaCoordenadas = sistema
    }

    fun registrarBase(obra: Obra, base: InicioBaseObra) {
        require(base.codigo.isNotBlank()) { "Informe o código da base" }
        require(base.norte.isFinite() && base.este.isFinite() && base.altitudeSolo.isFinite()) {
            "Coordenadas da base inválidas"
        }
        require(base.alturaAntena >= 0.0 && base.alturaAntena.isFinite()) { "Altura de antena inválida" }

        obra.configuracao.inicioBase = base
        val referencia = Point(
            name = "BASE",
            norte = base.norte,
            este = base.este,
            elevation = base.altitudeSolo,
            code = base.codigo
        )
        atualizarReferencia(obra.pontos, referencia)
        atualizarReferencia(obra.pontosReferencia, referencia)
    }

    fun registrarRover(obra: Obra, nome: String?, mac: String?) {
        require(!mac.isNullOrBlank()) { "Endereço Bluetooth do rover não informado" }
        obra.configuracao.inicioRover = InicioRoverObra(nome, mac)
    }

    fun definirCodigosDaObra(obra: Obra, codigos: Collection<String>) {
        obra.codigosMedicao.clear()
        obra.codigosMedicao.addAll(codigos.map { it.trim().uppercase() }.filter { it.isNotBlank() }.distinct())
    }

    private fun atualizarReferencia(destino: MutableList<Point>, referencia: Point) {
        val indiceExistente = destino.indexOfFirst { it.name == "BASE" && it.code == referencia.code }
        if (indiceExistente >= 0) destino[indiceExistente] = referencia else destino.add(referencia)
    }
}
