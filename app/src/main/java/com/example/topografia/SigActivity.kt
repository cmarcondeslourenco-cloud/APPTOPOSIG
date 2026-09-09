package com.example.topografia

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import android.net.Uri
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolygonOptions
import com.google.maps.android.data.geojson.GeoJsonLayer
import com.google.maps.android.data.kml.KmlLayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

class SigActivity : AppCompatActivity() {

    lateinit var viewPager: ViewPager2

    private val seletorArquivoLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { repassarUriAoMapa(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sig)

        restaurarUltimaObraAtiva()

        // ⚠️ GARANTE QUE AS CAMADAS SÃO SINCRONIZADAS AO ABRIR O SIG
        val obraAtiva = SessaoSIG.projetoAtivo
        if (obraAtiva != null) {
            GerenciadorCamadasSig.sincronizarComProjeto(this, obraAtiva)
        } else {
            // Se não houver obra ativa, pelo menos carrega as fixas
            CamadasPadraoConfig.carregarTodasAsCamadasPadrao()
        }

        findViewById<View>(R.id.btnMenuSig).setOnClickListener { abrirMenuSig() }
        findViewById<View>(R.id.btnAssistenteSig).setOnClickListener { abrirAssistenteIa() }
        findViewById<Button>(R.id.btnVoltarSig).setOnClickListener { finish() }
        findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchVozSig).setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                findViewById<androidx.appcompat.widget.SwitchCompat>(R.id.switchVozSig).isChecked = false
                val obra = SessaoSIG.projetoAtivo
                if (obra == null) {
                    Toast.makeText(this, "Selecione uma obra para usar comandos de coleta.", Toast.LENGTH_LONG).show()
                    navegarParaProjetos()
                } else startActivity(Intent(this, ColetaPorVozActivity::class.java)
                    .putExtra(ColetaPorVozActivity.EXTRA_OBRA_ID, obra.id))
            }
        }

        findViewById<Button>(R.id.btnAbaProjetosSig).apply {
            setOnClickListener {
                if (viewPager.currentItem == 0) {
                    navegarParaProjetos()
                } else {
                    navegarParaMapa()
                }
            }
        }

        viewPager = findViewById(R.id.viewPagerSig)
        viewPager.isUserInputEnabled = false

        viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount(): Int = 2
            override fun createFragment(position: Int): Fragment {
                return if (position == 0) SigMapaFragment() else SigProjetosFragment()
            }
        }

        val paginaInicial = if (intent.getBooleanExtra("abrir_projetos", false)) 1 else 0
        // Executa após a restauração interna do ViewPager para que a rota explícita
        // do Menu/MainActivity prevaleça sobre a página anteriormente exibida.
        viewPager.post { viewPager.currentItem = paginaInicial }

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                val btnProjetos = findViewById<Button>(R.id.btnAbaProjetosSig)
                if (position == 0) {
                    btnProjetos.text = "PROJETOS"
                    // Tenta atualizar o mapa no fragmento se ele já existir
                    val fragment = supportFragmentManager.findFragmentByTag("f0") as? SigMapaFragment
                    fragment?.refreshMapa()
                } else {
                    btnProjetos.text = "VOLTAR AO MAPA"
                }
            }
        })
    }

    fun navegarParaMapa() {
        viewPager.currentItem = 0
    }

    fun navegarParaProjetos() {
        viewPager.currentItem = 1
    }

    fun solicitarImportacao() {
        abrirEscolhaImportacao()
    }

    private fun abrirMenuSig() {
        val opcoes = arrayOf(
            "Assistente IA",
            "Importar",
            "Exportar",
            "Projetos",
            "MAPA SIG (Novo)"
        )
        MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Topografia_Dialog)
            .setTitle("Ferramentas SIG")
            .setItems(opcoes) { _, indice ->
                when (indice) {
                    0 -> abrirAssistenteIa()
                    1 -> solicitarImportacao()
                    2 -> abrirExportacaoPnezd()
                    3 -> navegarParaProjetos()
                    4 -> {
                        startActivity(Intent(this, UnifiedMapActivity::class.java)
                            .putExtra(UnifiedMapActivity.EXTRA_MODULO, ModuloOperacional.SIG.name))
                    }
                }
            }
            .show()
    }

    private fun abrirAssistenteIa() {
        startActivity(
            Intent(this, AssistenteOperacionalActivity::class.java)
                .putExtra(AssistenteOperacionalActivity.EXTRA_INTENCAO, "AUDITORIA_SESSAO")
                .putExtra(AssistenteOperacionalActivity.EXTRA_MODULO, ModuloOperacional.SIG.name)
        )
    }

    private fun abrirExportacaoPnezd() {
        if (SessaoSIG.projetoAtivo == null) {
            Toast.makeText(this, "Selecione uma obra antes de exportar.", Toast.LENGTH_LONG).show()
            navegarParaProjetos()
            return
        }
        supportFragmentManager.setFragmentResult(
            SigProjetosFragment.CHAVE_SOLICITAR_EXPORTACAO_PNEZD,
            Bundle.EMPTY
        )
        navegarParaProjetos()
    }

    private fun abrirCadernetaDeCampo() {
        val obra = SessaoSIG.projetoAtivo
        if (obra == null) {
            Toast.makeText(this, "Selecione uma obra antes de abrir a caderneta.", Toast.LENGTH_LONG).show()
            navegarParaProjetos()
            return
        }
        startActivity(
            Intent(this, CadernetaObraActivity::class.java)
                .putExtra(CadernetaObraActivity.EXTRA_OBRA_ID, obra.id)
        )
    }

    private fun abrirEscolhaImportacao() {
        MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Topografia_Dialog)
            .setTitle("Importar arquivo")
            .setItems(arrayOf("Levantamento P-N-E-Z-D (.txt/.csv)", "Camada SIG (GeoJSON/KML)")) { _, indice ->
                if (indice == 0) {
                    if (SessaoSIG.projetoAtivo == null) {
                        Toast.makeText(this, "Selecione uma obra antes de importar o levantamento.", Toast.LENGTH_LONG).show()
                    } else {
                        supportFragmentManager.setFragmentResult(
                            SigProjetosFragment.CHAVE_SOLICITAR_IMPORTACAO_PNEZD,
                            Bundle.EMPTY
                        )
                        navegarParaProjetos()
                    }
                } else {
                    seletorArquivoLauncher.launch("*/*")
                }
            }
            .show()
    }

    /** Recupera somente uma seleção anteriormente confirmada pelo operador. */
    private fun restaurarUltimaObraAtiva() {
        if (SessaoSIG.projetoAtivo != null) return
        if (SessaoSIG.listaProjetos.isEmpty()) {
            SessaoSIG.listaProjetos.addAll(GerenciadorDados.carregarObrasSalvas(this))
        }
        val ultimaId = GerenciadorDados.obterUltimaObraAtiva(this)
        val resumo = SessaoSIG.listaProjetos.firstOrNull { it.id == ultimaId } ?: return
        // GARANTIA P0: Nunca ativa um resumo de metadados como projeto ativo para evitar sobrescrita de arquivo
        SessaoSIG.projetoAtivo = GerenciadorArquivosObra.carregarObra(this, resumo.id)
    }

    private fun repassarUriAoMapa(uri: Uri) {
        if (!::viewPager.isInitialized) return
        navegarParaMapa()
        
        // O ViewPager2 com FragmentStateAdapter usa a tag "f" + position
        val fragment = supportFragmentManager.findFragmentByTag("f0") as? SigMapaFragment
        if (fragment != null && fragment.isAdded) {
            fragment.setUriPendente(uri)
        } else {
            // Caso falhe o acesso direto, podemos usar uma variável estática temporária 
            // ou outra forma de sinalização para o fragmento que está sendo criado.
            Toast.makeText(this, "Processando arquivo... aguarde o mapa.", Toast.LENGTH_SHORT).show()
            // Vamos tentar novamente após um pequeno delay ou via uma flag global segura
            uriArquivoPendente = uri
        }
    }

    companion object {
        val bancoFeicoesSessao = mutableListOf<FeicaoSig>()
        var uriArquivoPendente: Uri? = null
    }
}
