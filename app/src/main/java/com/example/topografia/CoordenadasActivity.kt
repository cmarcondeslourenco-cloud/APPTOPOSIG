package com.example.topografia

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.Button
import android.widget.Spinner
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class CoordenadasActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_coordenadas)
        supportActionBar?.hide()

        val spinnerDatum = findViewById<Spinner>(R.id.spinnerDatum)
        val cardZonaUtm = findViewById<CardView>(R.id.cardZonaUtm)
        val cardTopografiaLocal = findViewById<CardView>(R.id.cardTopografiaLocal)

        spinnerDatum.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                // Se selecionar "Plano Local / Topografia" (índice 3 conforme arrays.xml)
                if (position == 3) {
                    cardZonaUtm.visibility = View.GONE
                    cardTopografiaLocal.visibility = View.VISIBLE
                } else {
                    cardZonaUtm.visibility = View.VISIBLE
                    cardTopografiaLocal.visibility = View.GONE
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        findViewById<Button>(R.id.btnVoltarTela).setOnClickListener {
            finish()
        }
    }
}
