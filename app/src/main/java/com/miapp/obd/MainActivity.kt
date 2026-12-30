package com.miapp.obd

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothManager
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MainActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var macInput: EditText
    private lateinit var salida: TextView
    private lateinit var boton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        macInput = EditText(this).apply {
            setText("00:0D:18:A0:4E:35")
            hint = "MAC del OBDII"
        }
        boton = Button(this).apply {
            text = "Leer OBDII"
            setOnClickListener { iniciarLectura() }
        }
        salida = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            textSize = 13f
            setPadding(0, 24, 0, 0)
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 48, 36, 36)
            addView(macInput)
            addView(boton)
            addView(ScrollView(this@MainActivity).apply { addView(salida) })
        }
        setContentView(layout)
    }

    private fun iniciarLectura() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 1)
            return
        }

        val adapter = getSystemService(BluetoothManager::class.java)?.adapter
        if (adapter == null || !adapter.isEnabled) {
            salida.text = "Activa el Bluetooth y empareja el ELM327 primero."
            return
        }

        val mac = macInput.text.toString().trim().uppercase()
        boton.isEnabled = false
        salida.text = "Conectando a $mac...\n"

        scope.launch {
            try {
                ObdReader(adapter, mac).leerTodo { linea ->
                    runOnUiThread { salida.append("$linea\n\n") }
                }
                salida.append("Lectura finalizada.\n")
            } catch (e: Exception) {
                salida.append("Error: ${e.message}\n")
            } finally {
                boton.isEnabled = true
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        if (requestCode == 1 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            iniciarLectura()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
