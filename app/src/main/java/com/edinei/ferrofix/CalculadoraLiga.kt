package com.edinei.ferrofix

import kotlin.math.abs

enum class Modo { AUMENTAR, DILUIR }

data class Elemento(
    val nome: String,
    val atual: Double?,      // teor atual em %
    val desejado: Double?,   // teor desejado em %
    val pureza: Double? = null // pureza do aditivo em %
)

data class Correcao(
    val elemento: String,
    val diferenca: Double,       // diferença de teor em %
    val massaElemento: Double,   // kg do elemento (modo aumentar)
    val massaAditivo: Double,    // kg de aditivo (modo aumentar)
    val massaAco: Double,        // kg de aço (modo diluir)
    val novoPeso: Double         // kg
) {
    fun descricao(modo: Modo): String = when (modo) {
        Modo.AUMENTAR ->
            "$elemento: +${"%.4f".format(diferenca)}% → " +
            "+${"%.3f".format(massaElemento)} kg de elemento → " +
            "+${"%.3f".format(massaAditivo)} kg de aditivo → " +
            "novo peso: ${"%.2f".format(novoPeso)} kg"
        Modo.DILUIR ->
            "$elemento: -${"%.4f".format(abs(diferenca))}% → " +
            "adicionar ${"%.3f".format(massaAco)} kg de aço → " +
            "novo peso: ${"%.2f".format(novoPeso)} kg"
    }
}

/** Converte texto digitado ("0,35" ou "0.35") em número. Retorna null se vazio/inválido. */
fun lerNumero(texto: String?): Double? =
    texto?.trim()?.replace(',', '.')?.toDoubleOrNull()

/** Retorna a mensagem de erro, ou null se estiver tudo válido. */
fun validarEntradas(peso: Double?, elementos: List<Elemento>, modo: Modo): String? {
    if (peso == null || peso <= 0) return "⚠️ Informe um peso válido maior que zero."

    for (el in elementos) {
        val atual = el.atual
        val desejado = el.desejado

        if ((atual == null) != (desejado == null)) {
            return "⚠️ Preencha o teor atual E o desejado de ${el.nome}."
        }

        if (atual != null && desejado != null) {
            if (atual < 0 || desejado < 0 || atual > 100 || desejado > 100) {
                return "⚠️ Os teores de ${el.nome} devem estar entre 0 e 100%."
            }

            if (modo == Modo.AUMENTAR && desejado > atual) {
                val pureza = el.pureza
                if (pureza == null || pureza <= 0 || pureza > 100) {
                    return "⚠️ A pureza do aditivo de ${el.nome} deve estar entre 0 e 100%."
                }
                if (pureza <= desejado) {
                    return "⚠️ A pureza do aditivo de ${el.nome} precisa ser maior que o teor desejado."
                }
            }
        }
    }
    return null
}

fun calcular(peso: Double, elementos: List<Elemento>, modo: Modo): List<Correcao> {
    val correcoes = mutableListOf<Correcao>()

    for (el in elementos) {
        val atual = el.atual ?: continue
        val desejado = el.desejado ?: continue
        val diferenca = desejado - atual

        when (modo) {
            Modo.AUMENTAR -> {
                val pureza = (el.pureza ?: continue) / 100.0
                if (diferenca > 0 && pureza > 0) {
                    // Fórmula exata: o aditivo também aumenta o peso total
                    val massaAditivo = (peso * (diferenca / 100)) / (pureza - desejado / 100)
                    val massaElemento = massaAditivo * pureza
                    correcoes += Correcao(
                        elemento = el.nome,
                        diferenca = diferenca,
                        massaElemento = massaElemento,
                        massaAditivo = massaAditivo,
                        massaAco = 0.0,
                        novoPeso = peso + massaAditivo
                    )
                }
            }
            Modo.DILUIR -> {
                if (diferenca < 0 && atual > 0 && desejado > 0) {
                    val massaAco = (peso * (atual - desejado)) / desejado
                    correcoes += Correcao(
                        elemento = el.nome,
                        diferenca = diferenca,
                        massaElemento = 0.0,
                        massaAditivo = 0.0,
                        massaAco = massaAco,
                        novoPeso = peso + massaAco
                    )
                }
            }
        }
    }
    return correcoes
}
