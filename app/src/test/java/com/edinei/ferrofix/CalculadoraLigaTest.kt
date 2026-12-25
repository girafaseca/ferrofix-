package com.edinei.ferrofix

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalculadoraLigaTest {
    @Test fun aumentarCarbono() {
        val elementos = listOf(Elemento("Carbono", 0.20, 0.30, 70.0))
        assertNull(validarEntradas(1000.0, elementos, Modo.AUMENTAR))
        val c = calcular(1000.0, elementos, Modo.AUMENTAR).single()
        assertEquals(1.435, c.massaAditivo, 0.001)
    }
    @Test fun diluirManganes() {
        val elementos = listOf(Elemento("Manganês", 0.80, 0.60, null))
        val c = calcular(1000.0, elementos, Modo.DILUIR).single()
        assertEquals(333.333, c.massaAco, 0.001)
    }
    @Test fun correcaoCompletaCarbonoSilicio() {
        val elementos = listOf(
            Elemento("Carbono", 3.80, 3.70, 80.0),
            Elemento("Silício", 1.80, 1.70, 70.0)
        )
        val r = calcularCompleto(12000.0, elementos)
        assertEquals(705.9, r.massaAco, 0.5)
        assertEquals(18.5, r.aditivos["Carbono"]!!, 0.5)
        assertEquals(3.70, r.teoresFinais["Carbono"]!!, 0.01)
        assertEquals(1.70, r.teoresFinais["Silício"]!!, 0.01)
    }
}
