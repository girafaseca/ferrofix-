package com.edinei.ferrofix

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val nomesElementos = listOf(
        "Carbono (C)", "Silício (Si)", "Manganês (Mn)", "Fósforo (P)",
        "Enxofre (S)", "Cromo (Cr)", "Níquel (Ni)", "Molibdênio (Mo)",
        "Cobre (Cu)", "Estanho (Sn)"
    )
    private val camposAtual = mutableListOf<EditText>()
    private val camposDesejado = mutableListOf<EditText>()
    private val camposPureza = mutableListOf<EditText>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val fundo = Color.parseColor("#14161A")
        val texto = Color.parseColor("#F2F3F5")
        val destaque = Color.parseColor("#FF7A1A")

        val raiz = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(48, 48, 48, 48)
            setBackgroundColor(fundo)
        }

        fun titulo(s: String, tamanho: Float, cor: Int = texto) = TextView(this).apply {
            text = s; textSize = tamanho; setTextColor(cor)
        }
        fun campo(dica: String) = EditText(this).apply {
            hint = dica
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setTextColor(texto); setHintTextColor(Color.GRAY)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        raiz.addView(titulo("🔥 FerroFix", 28f, destaque))
        raiz.addView(titulo("Calculadora de correção de liga", 16f))
        raiz.addView(titulo("Feito por Edinei • Versão 1.6", 14f, destaque))
        raiz.addView(titulo("\nPeso da carga (kg)", 16f))
        val campoPeso = campo("Ex.: 1000").apply {
            // Campo sozinho na vertical: largura total (o peso 1f só vale nas linhas horizontais)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            textSize = 20f
            minHeight = 140
            isFocusable = true
            isFocusableInTouchMode = true
            setBackgroundColor(Color.parseColor("#23262D"))
            setPadding(24, 24, 24, 24)
        }
        raiz.addView(campoPeso)

        raiz.addView(titulo("\nModo de correção", 16f))
        val grupoModo = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        val radioAumentar = RadioButton(this).apply { id = View.generateViewId(); text = "Aumentar teor"; setTextColor(texto); isChecked = true }
        val radioDiluir = RadioButton(this).apply { id = View.generateViewId(); text = "Diluir com aço"; setTextColor(texto) }
        val radioCompleta = RadioButton(this).apply { id = View.generateViewId(); text = "Correção completa (sobe e desce juntos)"; setTextColor(texto) }
        grupoModo.addView(radioAumentar); grupoModo.addView(radioDiluir); grupoModo.addView(radioCompleta)
        raiz.addView(grupoModo)

        for (nome in nomesElementos) {
            raiz.addView(titulo("\n$nome", 17f, destaque))
            val linha = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val atual = campo("Atual %"); val desejado = campo("Desejado %"); val pureza = campo("Pureza/rend. %")
            linha.addView(atual); linha.addView(desejado); linha.addView(pureza)
            raiz.addView(linha)
            camposAtual += atual; camposDesejado += desejado; camposPureza += pureza
        }

        val resultado = titulo("", 16f).apply { setPadding(0, 32, 0, 0) }

        // Campo fixo do cobre equivalente: atualiza sozinho ao digitar.
        raiz.addView(titulo("\n🧲 Cobre equivalente (elementos perlitizantes)", 17f, destaque))
        val campoCuEq = titulo("", 18f).apply {
            setBackgroundColor(Color.parseColor("#23262D"))
            setPadding(24, 24, 24, 24)
        }
        raiz.addView(campoCuEq)
        fun atualizarCuEq() {
            val elementos = nomesElementos.indices.map { i ->
                Elemento(
                    nomesElementos[i],
                    lerNumero(camposAtual[i].text.toString()),
                    lerNumero(camposDesejado[i].text.toString()),
                    lerNumero(camposPureza[i].text.toString())
                )
            }
            val texto = textoCuEq(elementos)
            campoCuEq.text = if (texto.isEmpty())
                "CuEq = Cu + 10×Sn + 0,5×Mn + 0,2×Cr\nPreencha o Atual % de Cu, Sn, Mn ou Cr e o resultado aparece aqui."
            else texto.trim()
        }
        val vigia = object : TextWatcher {
            override fun afterTextChanged(s: Editable?) = atualizarCuEq()
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
        }
        (camposAtual + camposDesejado).forEach { it.addTextChangedListener(vigia) }
        atualizarCuEq()

        // Subir o CuEq até um alvo: quanto de cada perlitizante adicionar.
        raiz.addView(titulo("\n🎯 Chegar num CuEq alvo", 17f, destaque))
        val campoCuEqAlvo = campo("CuEq desejado % (ex.: 0,99)").apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            textSize = 18f
            setBackgroundColor(Color.parseColor("#23262D"))
            setPadding(24, 24, 24, 24)
        }
        raiz.addView(campoCuEqAlvo)
        val resultadoCuEqAlvo = titulo("", 16f).apply { setPadding(0, 16, 0, 0) }
        val botaoCuEqAlvo = Button(this).apply {
            text = "🎯 CALCULAR PERLITIZANTES PRO CuEq ALVO"
            setOnClickListener {
                val peso = lerNumero(campoPeso.text.toString())
                val alvo = lerNumero(campoCuEqAlvo.text.toString())
                val elementos = nomesElementos.indices.map { i ->
                    Elemento(
                        nomesElementos[i],
                        lerNumero(camposAtual[i].text.toString()),
                        lerNumero(camposDesejado[i].text.toString()),
                        lerNumero(camposPureza[i].text.toString())
                    )
                }
                fun atual(nome: String) = elementos.firstOrNull { it.nome.startsWith(nome) }?.atual
                fun pureza(nome: String, padrao: Double) =
                    elementos.firstOrNull { it.nome.startsWith(nome) }?.pureza ?: padrao
                val cuEqAtual = cobreEquivalente(
                    atual("Cobre"), atual("Estanho"), atual("Manganês"), atual("Cromo")
                )
                resultadoCuEqAlvo.text = when {
                    peso == null || peso <= 0 ->
                        "⚠️ Preencha o peso da carga (kg) lá em cima."
                    alvo == null ->
                        "⚠️ Preencha o CuEq desejado (ex.: 0,99)."
                    alvo <= cuEqAtual ->
                        "O CuEq atual (${"%.3f".format(cuEqAtual)}%) já está igual ou acima do alvo (${"%.3f".format(alvo)}%). Pra baixar, só diluindo com aço."
                    else -> {
                        // m = peso × (alvo − atual) ÷ (coeficiente × pureza − alvo)
                        fun kg(coef: Double, purezaPct: Double): Double =
                            peso * (alvo - cuEqAtual) / (coef * purezaPct - alvo)
                        val opcoes = listOf(
                            Triple("Cobre (Cu)", 1.0, pureza("Cobre", 100.0)),
                            Triple("Estanho (Sn)", 10.0, pureza("Estanho", 100.0)),
                            Triple("Manganês (Mn)", 0.5, pureza("Manganês", 75.0)),
                            Triple("Cromo (Cr)", 0.2, pureza("Cromo", 65.0))
                        )
                        val linhas = opcoes.map { (nome, coef, pur) ->
                            "• Só com $nome (pureza/rend. ${"%.0f".format(pur)}%): " +
                                "${"%.2f".format(kg(coef, pur))} kg de aditivo"
                        }
                        "Pra sair de CuEq ${"%.3f".format(cuEqAtual)}% e chegar a ${"%.3f".format(alvo)}% " +
                            "numa carga de ${"%.0f".format(peso)} kg, escolha UM caminho:\n" +
                            linhas.joinToString("\n") +
                            "\n\n(A pureza/rendimento vem do campo Pureza/rend. % de cada elemento; " +
                            "se estiver vazio, uso Cu/Sn 100%, Mn 75% e Cr 65%.)"
                    }
                }
            }
        }
        raiz.addView(titulo("", 6f))
        raiz.addView(botaoCuEqAlvo)
        raiz.addView(resultadoCuEqAlvo)
        val botao = Button(this).apply {
            text = "CALCULAR"
            setOnClickListener {
                val peso = lerNumero(campoPeso.text.toString())
                val modo = if (radioDiluir.isChecked) Modo.DILUIR else Modo.AUMENTAR
                val elementos = nomesElementos.indices.map { i ->
                    Elemento(
                        nomesElementos[i],
                        lerNumero(camposAtual[i].text.toString()),
                        lerNumero(camposDesejado[i].text.toString()),
                        lerNumero(camposPureza[i].text.toString())
                    )
                }
                val erro = if (radioCompleta.isChecked)
                    validarEntradas(peso, elementos, Modo.AUMENTAR)
                        ?: elementos.firstOrNull {
                            it.atual != null && it.desejado != null &&
                            (it.pureza == null || it.pureza <= it.desejado)
                        }?.let { "⚠️ Informe a pureza/rendimento do aditivo de ${it.nome} (maior que o teor desejado)." }
                    else validarEntradas(peso, elementos, modo)
                if (erro != null) {
                    Toast.makeText(this@MainActivity, erro, Toast.LENGTH_LONG).show()
                    resultado.text = erro
                } else {
                    val base = if (radioCompleta.isChecked) {
                        "Resultado:\n" + calcularCompleto(peso!!, elementos).descricao()
                    } else {
                        val correcoes = calcular(peso!!, elementos, modo)
                        if (correcoes.isEmpty())
                            "Nenhuma correção aplicável encontrada. Verifique os dados informados."
                        else "Resultado:\n" + correcoes.joinToString("\n\n") { "• " + it.descricao(modo) }
                    }
                    resultado.text = base + textoCuEq(elementos)
                }
            }
        }
        val botaoCuEq = Button(this).apply {
            text = "🧲 CALCULAR SÓ O CuEq"
            setOnClickListener {
                val elementos = nomesElementos.indices.map { i ->
                    Elemento(
                        nomesElementos[i],
                        lerNumero(camposAtual[i].text.toString()),
                        lerNumero(camposDesejado[i].text.toString()),
                        lerNumero(camposPureza[i].text.toString())
                    )
                }
                val texto = textoCuEq(elementos)
                resultado.text = if (texto.isEmpty())
                    "⚠️ Preencha o campo Atual % do Cobre (Cu), do Estanho (Sn), do Manganês (Mn) ou do Cromo (Cr) — eles ficam no fim da lista, role a tela pra baixo."
                else "Resultado:" + texto
            }
        }
        raiz.addView(titulo("", 10f))
        raiz.addView(botao)
        raiz.addView(titulo("", 6f))
        raiz.addView(botaoCuEq)
        raiz.addView(resultado)
        raiz.addView(titulo("\nPreencha só os elementos que quer corrigir. Pureza só é usada no modo Aumentar.", 13f, Color.GRAY).apply { gravity = Gravity.CENTER })

        raiz.addView(titulo("\n✍️ Feito por Edinei — FerroFix v1.6", 14f, destaque).apply { gravity = Gravity.CENTER })
        setContentView(ScrollView(this).apply { addView(raiz); setBackgroundColor(fundo) })
    }

    /** CuEq atual e desejado, a partir de Cu, Sn e Mn informados. */
    private fun textoCuEq(elementos: List<Elemento>): String {
        fun atual(nome: String) = elementos.firstOrNull { it.nome.startsWith(nome) }?.atual
        fun desejado(nome: String) = elementos.firstOrNull { it.nome.startsWith(nome) }
            ?.let { it.desejado ?: it.atual }
        val temAlgum = listOf("Cobre", "Estanho", "Manganês", "Cromo").any { atual(it) != null }
        if (!temAlgum) return ""
        val cuEqAtual = cobreEquivalente(atual("Cobre"), atual("Estanho"), atual("Manganês"), atual("Cromo"))
        val cuEqDesejado = cobreEquivalente(desejado("Cobre"), desejado("Estanho"), desejado("Manganês"), desejado("Cromo"))
        return "\n\n🧲 Cobre equivalente (CuEq = Cu + 10×Sn + 0,5×Mn + 0,2×Cr)" +
            "\n• Atual: ${"%.3f".format(cuEqAtual)}%" +
            "\n• Desejado: ${"%.3f".format(cuEqDesejado)}%" +
            "\n(CuEq maior = mais perlita, peça mais resistente e dura)"
    }
}
