package com.example.topografia

/**
 * Holder global para o estado do aplicativo focado em SIG.
 * Substitui o uso legado do Companion Object de CadernetasActivity.
 */
object SessaoSIG {
    val listaProjetos = mutableListOf<Obra>()
    var projetoAtivo: Obra? = null
}
