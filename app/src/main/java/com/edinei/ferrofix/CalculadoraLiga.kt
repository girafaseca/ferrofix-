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

data class CorrecaoCompleta(
    val massaAco: Double,
    val aditivos: Map<String, Double>,
    val novoPeso: Double,
    val teoresFinais: Map<String, Double>
) {
    fun descricao(): String {
        val sb = StringBuilder()
        if (massaAco > 0) sb.appendLine("• Aço para diluir: ${"%.1f".format(massaAco)} kg")
        aditivos.forEach { (nome, kg) ->
            sb.appendLine("• Aditivo de $nome: ${"%.2f".format(kg)} kg")
        }
        sb.appendLine("• Peso final da carga: ${"%.1f".format(novoPeso)} kg")
        sb.appendLine("\nTeores finais previstos:")
        teoresFinais.forEach { (nome, teor) ->
            sb.appendLine("• $nome: ${"%.3f".format(teor)}%")
        }
        return sb.toString().trim()
    }
}

/**
 * Correção completa (mista): dilui com o MAIOR aço entre os elementos que
 * precisam descer (o mesmo aço dilui todos ao mesmo tempo) e depois repõe,
 * com aditivo, os elementos que ficaram abaixo do desejado — inclusive os
 * que desceram demais por causa da diluição dos outros.
 * A "pureza" de cada elemento é o rendimento do aditivo (ex.: carbono 80%).
 */
fun calcularCompleto(peso: Double, elementos: List<Elemento>): CorrecaoCompleta {
    val validos = elementos.filter { it.atual != null && it.desejado != null }
    var massa = peso
    val quantidade = validos.associate { it.nome to peso * it.atual!! / 100.0 }.toMutableMap()
    val aditivos = validos.associate { it.nome to 0.0 }.toMutableMap()

    var massaAco = 0.0
    for (el in validos) {
        if (el.atual!! > el.desejado!! && el.desejado > 0) {
            massaAco = maxOf(massaAco, peso * el.atual / el.desejado - peso)
        }
    }
    massa += massaAco

    repeat(100) {
        var adicionou = false
        for (el in validos) {
            val desejado = el.desejado!! / 100.0
            val rendimento = (el.pureza ?: continue) / 100.0
            val falta = desejado * massa - quantidade[el.nome]!!
            // Tolerância de meio ponto (0,005%): abaixo disso não vale adicionar
            if (falta > massa * 0.00005 && rendimento > desejado) {
                val aditivo = falta / (rendimento - desejado)
                quantidade[el.nome] = quantidade[el.nome]!! + aditivo * rendimento
                aditivos[el.nome] = aditivos[el.nome]!! + aditivo
                massa += aditivo
                adicionou = true
            }
        }
        if (!adicionou) return@repeat
    }

    val finais = validos.associate { it.nome to quantidade[it.nome]!! / massa * 100.0 }
    return CorrecaoCompleta(massaAco, aditivos.filterValues { it > 0.005 }, massa, finais)
}


/**
 * Cobre equivalente (CuEq): junta o efeito dos elementos perlitizantes
 * num número só, incluindo o cromo:
 * CuEq = %Cu + 10 × %Sn + 0,5 × %Mn + 0,2 × %Cr.
 */
fun cobreEquivalente(cu: Double?, sn: Double?, mn: Double?, cr: Double? = null): Double =
    (cu ?: 0.0) + 10.0 * (sn ?: 0.0) + 0.5 * (mn ?: 0.0) + 0.2 * (cr ?: 0.0)
