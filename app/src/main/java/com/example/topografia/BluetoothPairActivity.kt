package com.example.topografia

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class BluetoothPairActivity : AppCompatActivity() {

    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private lateinit var adapter: BtAdapter
    private val listaDispositivos = mutableListOf<BluetoothDevice>()
    private var isModoBase = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bluetooth_pair)

        // Captura o modo que foi solicitado
        isModoBase = intent.getBooleanExtra("MODO_BASE_SELECIONADO", false)

        val txtInstrucao = findViewById<TextView>(R.id.txtInstrucaoBt)
        if (isModoBase) {
            txtInstrucao.text = "Selecione a Base Zenith25 emparelhada:"
        } else {
            txtInstrucao.text = "Selecione o Rover Zenith25 emparelhado:"
        }

        val recycler = findViewById<RecyclerView>(R.id.recyclerBluetoothDevices)
        recycler.layoutManager = LinearLayoutManager(this)

        // Quando clicar num dispositivo, devolve o endereço MAC e o modo
        adapter = BtAdapter(listaDispositivos, isModoBase) { dispositivo ->
            val resultIntent = Intent().apply {
                putExtra("MAC_ADDRESS_SELECIONADO", dispositivo.address)
                putExtra("MODO_BASE_SELECIONADO", isModoBase)
                try {
                    putExtra("NOME_ROVER_SELECIONADO", dispositivo.name)
                } catch (e: SecurityException) {
                    putExtra("NOME_ROVER_SELECIONADO", "Zenith25")
                }
            }
            setResult(RESULT_OK, resultIntent)
            finish()
        }
        recycler.adapter = adapter

        findViewById<Button>(R.id.btnAtualizarListaBt).setOnClickListener { carregarDispositivosEmparelhados() }
        findViewById<Button>(R.id.btnVoltarTela).setOnClickListener { finish() }

        carregarDispositivosEmparelhados()
    }

    private fun carregarDispositivosEmparelhados() {
        // Validação de permissões para Android 12 ou superior
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ActivityCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 101)
            return
        }

        if (bluetoothAdapter == null) {
            Toast.makeText(this, "Bluetooth não suportado neste dispositivo", Toast.LENGTH_SHORT).show()
            return
        }

        if (!bluetoothAdapter.isEnabled) {
            Toast.makeText(this, "Por favor, ative o Bluetooth", Toast.LENGTH_SHORT).show()
            return
        }

        listaDispositivos.clear()
        val pairedDevices: Set<BluetoothDevice>? = bluetoothAdapter.bondedDevices
        pairedDevices?.forEach { device ->
            // Filtro opcional: Adiciona preferencialmente dispositivos GeoMax Zenith
            listaDispositivos.add(device)
        }
        adapter.notifyDataSetChanged()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                carregarDispositivosEmparelhados()
            } else {
                Toast.makeText(this, "Permissão de Bluetooth negada. Não é possível listar dispositivos.", Toast.LENGTH_LONG).show()
            }
        }
    }

    // Adaptador Interno do RecyclerView para os Dispositivos BT
    class BtAdapter(private val devices: List<BluetoothDevice>, private val isModoBase: Boolean, private val onClick: (BluetoothDevice) -> Unit) :
        RecyclerView.Adapter<BtAdapter.ViewHolder>() {

        class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val nome: TextView = v.findViewById(R.id.textBtNome)
            val mac: TextView = v.findViewById(R.id.textBtMac)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_bluetooth_device, parent, false)
            return ViewHolder(v)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val device = devices[position]
            val lastMac = ""
            
            try {
                holder.nome.text = device.name ?: "Equipamento Sem Nome"
            } catch (e: SecurityException) {
                holder.nome.text = "Dispositivo GNSS"
            }
            holder.mac.text = device.address

            if (device.address == lastMac) {
                holder.nome.text = "${holder.nome.text} (ÚLTIMO USADO)"
                holder.nome.setTextColor(android.graphics.Color.parseColor("#1B5E20"))
            } else {
                holder.nome.setTextColor(android.graphics.Color.BLACK)
            }

            holder.itemView.setOnClickListener { onClick(device) }
        }

        override fun getItemCount() = devices.size
    }
}