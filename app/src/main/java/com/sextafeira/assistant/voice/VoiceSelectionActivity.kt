package com.sextafeira.assistant.voice

import android.os.Bundle
import android.widget.Button
import android.widget.RadioButton
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.sextafeira.assistant.R

/**
 * Tela do Módulo 3: ouvir uma prévia de cada perfil antes de escolher.
 *
 * Importante sobre os 3 perfis: a diferença entre eles vem de pitch e
 * velocidade aplicados em cima da MESMA voz PT-BR instalada no aparelho
 * — não é possível, a partir da API pública de TTS do Android, pedir uma
 * voz com "timbre sensual" por nome. Por isso esta tela existe: para a
 * pessoa confirmar de ouvido, não só no papel. Os botões de prévia não
 * salvam nada — só o botão "Confirmar voz" grava a escolha.
 */
class VoiceSelectionActivity : AppCompatActivity() {

    private lateinit var voiceResponder: VoiceResponder
    private lateinit var preferencias: VoicePreferences

    private lateinit var radioElegante: RadioButton
    private lateinit var radioAveludada: RadioButton
    private lateinit var radioExecutiva: RadioButton
    private lateinit var sliderVelocidade: SeekBar
    private lateinit var sliderVolume: SeekBar
    private lateinit var avisoVoz: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_voice_selection)

        preferencias = VoicePreferences(this)
        voiceResponder = VoiceResponder(this)

        radioElegante = findViewById(R.id.radioElegante)
        radioAveludada = findViewById(R.id.radioAveludada)
        radioExecutiva = findViewById(R.id.radioExecutiva)
        sliderVelocidade = findViewById(R.id.sliderVelocidade)
        sliderVolume = findViewById(R.id.sliderVolume)
        avisoVoz = findViewById(R.id.avisoVoz)

        carregarEstadoSalvo()
        configurarRadios()
        configurarBotoesDePrevia()
        configurarBotaoConfirmar()

        avisoVoz.text = getString(R.string.verificando_voz)
        avisoVoz.postDelayed({ atualizarAvisoDeVoz() }, 800)
    }

    private fun carregarEstadoSalvo() {
        when (preferencias.perfilId) {
            VoiceProfiles.AVELUDADA.id -> radioAveludada.isChecked = true
            VoiceProfiles.EXECUTIVA.id -> radioExecutiva.isChecked = true
            else -> radioElegante.isChecked = true
        }
        // sliders guardados como multiplicador 0.5x–2.0x; UI vai de 0 a 100
        sliderVelocidade.progress = (((preferencias.velocidade - 0.5f) / 1.5f) * 100)
            .toInt().coerceIn(0, 100)
        sliderVolume.progress = (preferencias.volume * 100).toInt().coerceIn(0, 100)
    }

    private fun configurarRadios() {
        val radios = listOf(radioElegante, radioAveludada, radioExecutiva)
        radios.forEach { radio ->
            radio.setOnClickListener {
                radios.forEach { it.isChecked = (it === radio) }
            }
        }
    }

    private fun perfilSelecionado(): VoiceProfile = when {
        radioAveludada.isChecked -> VoiceProfiles.AVELUDADA
        radioExecutiva.isChecked -> VoiceProfiles.EXECUTIVA
        else -> VoiceProfiles.ELEGANTE
    }

    private fun velocidadeAtualUi(): Float = 0.5f + (sliderVelocidade.progress / 100f) * 1.5f
    private fun volumeAtualUi(): Float = sliderVolume.progress / 100f

    private fun configurarBotoesDePrevia() {
        findViewById<Button>(R.id.botaoPreviaElegante).setOnClickListener {
            voiceResponder.previa(VoiceProfiles.ELEGANTE, velocidadeAtualUi(), volumeAtualUi())
        }
        findViewById<Button>(R.id.botaoPreviaAveludada).setOnClickListener {
            voiceResponder.previa(VoiceProfiles.AVELUDADA, velocidadeAtualUi(), volumeAtualUi())
        }
        findViewById<Button>(R.id.botaoPreviaExecutiva).setOnClickListener {
            voiceResponder.previa(VoiceProfiles.EXECUTIVA, velocidadeAtualUi(), volumeAtualUi())
        }
    }

    private fun configurarBotaoConfirmar() {
        findViewById<Button>(R.id.botaoConfirmar).setOnClickListener {
            preferencias.perfilId = perfilSelecionado().id
            preferencias.velocidade = velocidadeAtualUi()
            preferencias.volume = volumeAtualUi()
            Toast.makeText(this, getString(R.string.voz_salva), Toast.LENGTH_SHORT).show()
        }
    }

    private fun atualizarAvisoDeVoz() {
        avisoVoz.text = if (voiceResponder.vozDisponivel) {
            getString(R.string.aviso_voz_ok)
        } else {
            getString(R.string.aviso_sem_voz_ptbr)
        }
    }

    override fun onDestroy() {
        voiceResponder.shutdown()
        super.onDestroy()
    }
}
