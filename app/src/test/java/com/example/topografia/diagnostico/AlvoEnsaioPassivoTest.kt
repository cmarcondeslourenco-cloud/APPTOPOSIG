package com.example.topografia.diagnostico

import com.example.topografia.domain.ModoOperacao
import org.junit.Assert.assertEquals
import org.junit.Test

class AlvoEnsaioPassivoTest {
    @Test
    fun identificaBasePeloEnderecoConfirmado() {
        val alvo = AlvoEnsaioPassivo.paraEndereco("00:13:43:06:CF:60")

        assertEquals("base-gmz2860341", alvo.idPerfil)
        assertEquals("GMZ2860341", alvo.numeroSerie)
        assertEquals(ModoOperacao.BASE, alvo.modo)
    }

    @Test(expected = IllegalArgumentException::class)
    fun bloqueiaReceptorForaDoEscopoDoEnsaio() {
        AlvoEnsaioPassivo.paraEndereco("00:00:00:00:00:00")
    }
}
