package com.sextafeira.assistant.contacts

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.sextafeira.assistant.R

/**
 * Tela "Minha Agenda" do Módulo 5.
 *
 * Usar ACTION_PICK no content URI de telefones do ContactsContract
 * significa que o app NÃO precisa da permissão READ_CONTACTS para deixar
 * o usuário escolher um contato — quem mostra a lista e devolve só o
 * contato escolhido é o próprio app de Contatos do sistema, com uma
 * concessão de leitura temporária limitada àquele contato. É mais
 * restrito (e mais alinhado com "mediante autorização do usuário") do
 * que pedir acesso geral à agenda inteira só para cadastrar apelidos
 * específicos. Se um dia a Sexta-Feira precisar buscar por qualquer nome
 * da agenda (não só os apelidos cadastrados aqui), aí sim entraria
 * READ_CONTACTS de verdade.
 */
class MinhaAgendaActivity : AppCompatActivity() {

    private lateinit var repositorio: ContatosRepository
    private lateinit var listView: ListView

    private val escolherContato = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { resultado ->
        resultado.data?.data?.let { uri -> lerContatoEscolhido(uri) }
    }

    private val pedirPermissaoLigar = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedida ->
        if (!concedida) {
            Toast.makeText(
                this,
                "Sem essa permissão, a Sexta-Feira vai abrir o discador " +
                    "para você confirmar a ligação manualmente.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_minha_agenda)

        repositorio = ContatosRepository(this)
        listView = findViewById(R.id.listaApelidos)

        findViewById<Button>(R.id.botaoAdicionarApelido).setOnClickListener {
            escolherContato.launch(
                Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            )
        }

        atualizarLista()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
            != PackageManager.PERMISSION_GRANTED
        ) {
            pedirPermissaoLigar.launch(Manifest.permission.CALL_PHONE)
        }
    }

    private fun lerContatoEscolhido(uri: Uri) {
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return

            val nomeIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numeroIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val nome = (if (nomeIndex >= 0) cursor.getString(nomeIndex) else null) ?: "Contato"
            val numero = if (numeroIndex >= 0) cursor.getString(numeroIndex) else null

            if (numero.isNullOrBlank()) {
                Toast.makeText(this, "Esse contato não tem número de telefone.", Toast.LENGTH_SHORT).show()
                return
            }

            perguntarApelido(nome, numero)
        }
    }

    private fun perguntarApelido(nomeContato: String, numero: String) {
        val campo = EditText(this).apply { hint = "Ex.: minha rainha" }
        AlertDialog.Builder(this)
            .setTitle("Que apelido para \"$nomeContato\"?")
            .setView(campo)
            .setPositiveButton("Salvar") { _, _ ->
                val apelido = campo.text.toString().trim()
                if (apelido.isNotBlank()) {
                    repositorio.salvar(Apelido(apelido, nomeContato, numero))
                    atualizarLista()
                    Toast.makeText(this, "Apelido salvo.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun atualizarLista() {
        val lista = repositorio.listar()
        val itens = lista.map { "${it.apelido} → ${it.nomeContato}" }
        listView.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, itens)
        listView.setOnItemLongClickListener { _, _, posicao, _ ->
            repositorio.remover(lista[posicao].apelido)
            atualizarLista()
            Toast.makeText(this, "Apelido removido.", Toast.LENGTH_SHORT).show()
            true
        }
    }
}
