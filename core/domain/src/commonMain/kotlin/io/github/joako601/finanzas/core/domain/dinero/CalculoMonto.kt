package io.github.joako601.finanzas.core.domain.dinero

/**
 * Resuelve una cuenta simple escrita en el campo de monto: `940 ÷ 4`, `185 + 64.50`, `3 × 120`.
 *
 * - Operadores `+ - × ÷` (también `− * /`); `×` y `÷` van antes que `+` y `-`. Sin paréntesis.
 * - Cada número sigue las reglas de [Dinero.parsear].
 * - Todo en centavos enteros; `×` y `÷` redondean al centavo (medio centavo hacia arriba).
 * - `null` si algo no se entiende, si se divide entre cero o si se desborda.
 *
 * Un número solo, sin operación, devuelve lo mismo que [Dinero.parsear]. El resultado puede
 * ser cero o negativo (`100 - 200`): decide quien lo usa.
 */
public fun evaluarMonto(texto: String): Dinero? {
    val numeros = OPERADOR.split(texto).map { Dinero.parsear(it)?.centavos ?: return null }
    val operadores = OPERADOR.findAll(texto).map { it.value.trim() }.toList()
    return try {
        var total = Dinero.CERO
        var termino = numeros[0]
        var negativo = false
        operadores.forEachIndexed { i, op ->
            val siguiente = numeros[i + 1]
            when (op) {
                "×", "*" -> termino = multiplicar(termino, siguiente) ?: return null
                "÷", "/" -> termino = dividir(termino, siguiente) ?: return null
                else -> {
                    total += if (negativo) -Dinero(termino) else Dinero(termino)
                    termino = siguiente
                    negativo = op != "+"
                }
            }
        }
        total + if (negativo) -Dinero(termino) else Dinero(termino)
    } catch (e: ArithmeticException) {
        null
    }
}

// Los centavos de cada número nunca son negativos: el signo solo viene de los operadores.
private fun multiplicar(a: Long, b: Long): Long? =
    if (b != 0L && a > (Long.MAX_VALUE - 50) / b) null else (a * b + 50) / 100

private fun dividir(a: Long, b: Long): Long? =
    if (b == 0L || a > (Long.MAX_VALUE - b) / 100) null else (a * 100 + b / 2) / b

private val OPERADOR = Regex("\\s*[+\\-−×*÷/]\\s*")
