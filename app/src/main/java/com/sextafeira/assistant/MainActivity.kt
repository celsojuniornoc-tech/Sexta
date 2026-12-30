package com.sextafeira.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.sextafeira.assistant.contacts.MinhaAgendaActivity
import com.sextafeira.assistant.service.SextaFeiraService
import com.sextafeira.assistant.voice.VoiceSelectionActivity

/**
 * Única tela do app por enquanto. Não faz nada "inteligente" — só garante
 * as permissões necessárias e sobe o serviço, que é onde toda a lógica
 * dos Módulos 1 e 2 realmente vive.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var statusView: TextView

    private val permissoesNecessarias = buildList {
        add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private val pedirPermissoes = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { resultado ->
        if (resultado.values.all { it }) {
            iniciarServico()
        } else {
            statusView.text = getString(R.string.permissoes_necessarias)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        statusView = findViewById(R.id.statusView)
        findViewById<android.widget.Button>(R.id.botaoEscolherVoz).setOnClickListener {
            startActivity(Intent(this, VoiceSelectionActivity::class.java))
        }
        findViewById<android.widget.Button>(R.id.botaoMinhaAgenda).setOnClickListener {
            startActivity(Intent(this, MinhaAgendaActivity::class.java))
        }

        val todasConcedidas = permissoesNecessarias.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

        if (todasConcedidas) {
            iniciarServico()
        } else {
            pedirPermissoes.launch(permissoesNecessarias.toTypedArray())
        }
    }

    private fun iniciarServico() {
        ContextCompat.startForegroundService(this, Intent(this, SextaFeiraService::class.java))
        statusView.text = getString(R.string.servico_iniciado)
    }
}
