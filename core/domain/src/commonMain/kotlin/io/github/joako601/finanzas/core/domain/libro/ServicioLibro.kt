package io.github.joako601.finanzas.core.domain.libro

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

/**
 * Casos de uso que necesitan más de una operación del repositorio.
 * Equivale a una clase `@Service` con `@Transactional` en Spring.
 */
public class ServicioLibro(
    private val repositorio: RepositorioLibro,
    /** Línea de crédito de una tarjeta (`RepositorioTarjetas::lineaDe`); sin ella, un gasto con tarjeta no se limita. */
    private val lineaDeCredito: suspend (CuentaId) -> Dinero? = { null },
) {

    /**
     * Registra un gasto o ingreso, o corrige el movimiento [editando]. [alGuardar] corre en la
     * misma transacción y solo si se guardó: lo que cambia junto con el movimiento.
     */
    public suspend fun guardarCaptura(
        clase: ClaseRegistro,
        montoTexto: String,
        cuenta: Cuenta?,
        categoria: Cuenta?,
        fecha: LocalDate,
        nota: String,
        meses: Int? = null,
        editando: MovimientoId? = null,
        alGuardar: suspend () -> Unit = {},
    ): ResultadoRegistro = guardarConFondos(cuenta, editando, alGuardar) { disponible ->
        Registro.desdeCaptura(clase, montoTexto, cuenta, categoria, fecha, nota, meses, disponible)
    }

    // shortcut: solo se limita el origen; bajar una transferencia ya gastada en el destino lo deja en negativo. Validar ambos si molesta.
    /** Registra una transferencia entre cuentas propias, o corrige la [editando]. */
    public suspend fun guardarTransferencia(
        montoTexto: String,
        desde: Cuenta?,
        hacia: Cuenta?,
        fecha: LocalDate,
        nota: String,
        editando: MovimientoId? = null,
    ): ResultadoRegistro = guardarConFondos(desde, editando) { disponible ->
        Registro.desdeTransferencia(montoTexto, desde, hacia, fecha, nota, disponible)
    }

    /** Registra un pago a [tarjeta], o corrige el pago [editando]. */
    public suspend fun guardarPagoDeTarjeta(
        montoTexto: String,
        desde: Cuenta?,
        tarjeta: Cuenta,
        fecha: LocalDate,
        nota: String = "",
        editando: MovimientoId? = null,
    ): ResultadoRegistro = guardarConFondos(desde, editando) { disponible ->
        Registro.desdePagoDeTarjeta(montoTexto, desde, tarjeta, fecha, nota, disponible)
    }

    /**
     * Único camino para sacar dinero de una cuenta: lee su saldo, valida con [armar] y guarda en
     * la misma transacción, así dos registros a la vez no gastan el mismo dinero. El movimiento
     * devuelto ya trae su id.
     */
    private suspend fun guardarConFondos(
        origen: Cuenta?,
        editando: MovimientoId?,
        alGuardar: suspend () -> Unit = {},
        armar: (disponible: Dinero?) -> ResultadoRegistro,
    ): ResultadoRegistro {
        // La línea se lee fuera de la transacción: es un Flow y casi nunca cambia.
        val linea = origen?.takeIf { it.tipo == TipoCuenta.PASIVO }?.let { lineaDeCredito(it.id) }
        return repositorio.enTransaccion {
            val anterior = editando?.let { checkNotNull(repositorio.movimiento(it)) { "El movimiento ya no existe" } }
            val disponible = origen?.let { Registro.disponibleEn(it, repositorio.saldoDe(it.id), linea, anterior) }
            when (val resultado = armar(disponible)) {
                is ResultadoRegistro.Invalido -> resultado
                is ResultadoRegistro.Valido -> {
                    val id = if (editando == null) {
                        repositorio.registrar(resultado.movimiento)
                    } else {
                        editando.also { repositorio.actualizar(resultado.movimiento.copy(id = it)) }
                    }
                    alGuardar()
                    ResultadoRegistro.Valido(resultado.movimiento.copy(id = id))
                }
            }
        }
    }

    /**
     * Crea una cuenta de dinero (efectivo o débito) y, si se indica, registra su saldo
     * inicial. Las dos cosas pasan en la misma transacción para no dejar una cuenta sin
     * el saldo que el usuario capturó.
     */
    public suspend fun crearCuentaDeDinero(
        nombre: String,
        saldoInicial: Dinero,
        fecha: LocalDate,
        clabe: String? = null,
        terminacion: String? = null,
        /** [TipoCuenta.PERSONA] da de alta a alguien; un saldo negativo es lo que le debes (D-035). */
        tipo: TipoCuenta = TipoCuenta.ACTIVO,
    ): Cuenta {
        require(tipo == TipoCuenta.ACTIVO || tipo == TipoCuenta.PERSONA) { "Una tarjeta se crea con ServicioTarjetas" }
        val nombreLimpio = nombre.trim()
        require(nombreLimpio.isNotEmpty()) { "La cuenta necesita nombre" }
        require(nombreLimpio.length <= Cuenta.LARGO_MAXIMO_NOMBRE) { "Nombre de cuenta demasiado largo" }
        return repositorio.enTransaccion {
            // copy valida los datos antes de escribirlos.
            val cuenta = repositorio.crearCuenta(nombreLimpio, tipo).copy(clabe = clabe, terminacion = terminacion)
            if (clabe != null || terminacion != null) repositorio.actualizarDatosBanco(cuenta.id, clabe, terminacion)
            if (!saldoInicial.esCero) {
                val capital = repositorio.cuentaDeSaldosIniciales()
                repositorio.registrar(Registro.saldoInicial(fecha, cuenta, saldoInicial, capital))
            }
            cuenta
        }
    }

    /**
     * Renombra una cuenta de dinero (efectivo o débito) y, si el usuario cambió el saldo
     * ([nuevoSaldo] distinto del [saldoActual] que vio al abrir), registra un ajuste contra
     * capital para que el saldo quede en [nuevoSaldo] aunque mientras entrara otro movimiento.
     */
    public suspend fun editarCuentaDeDinero(
        cuenta: Cuenta,
        nuevoNombre: String,
        saldoActual: Dinero,
        nuevoSaldo: Dinero,
        fecha: LocalDate,
        clabe: String? = cuenta.clabe,
        terminacion: String? = cuenta.terminacion,
    ): Cuenta {
        // Efectivo solo cambia de saldo: el dictado la busca por su nombre y no tiene banco.
        val nombreLimpio = if (cuenta.esEfectivo) cuenta.nombre else nuevoNombre.trim()
        val clabe = if (cuenta.esEfectivo) cuenta.clabe else clabe
        val terminacion = if (cuenta.esEfectivo) cuenta.terminacion else terminacion
        require(nombreLimpio.isNotEmpty()) { "La cuenta necesita nombre" }
        require(nombreLimpio.length <= Cuenta.LARGO_MAXIMO_NOMBRE) { "Nombre de cuenta demasiado largo" }
        require(cuenta.tipo == TipoCuenta.ACTIVO || cuenta.tipo == TipoCuenta.PERSONA) { "Solo se editan cuentas de dinero o personas" }
        return repositorio.enTransaccion {
            val actualizada = cuenta.copy(nombre = nombreLimpio, clabe = clabe, terminacion = terminacion)
            if (nombreLimpio != cuenta.nombre) {
                repositorio.actualizarNombreCuenta(cuenta.id, nombreLimpio)
            }
            if (clabe != cuenta.clabe || terminacion != cuenta.terminacion) {
                repositorio.actualizarDatosBanco(cuenta.id, clabe, terminacion)
            }
            // El saldo se lee dentro de la transacción: un movimiento que entre en medio no descuadra el ajuste.
            if (nuevoSaldo != saldoActual) {
                val diferencia = nuevoSaldo - repositorio.saldoDe(cuenta.id)
                if (!diferencia.esCero) {
                    val capital = repositorio.cuentaDeSaldosIniciales()
                    repositorio.registrar(
                        Registro.saldoInicial(fecha, actualizada, diferencia, capital, descripcion = Registro.DESCRIPCION_AJUSTE),
                    )
                }
            }
            actualizada
        }
    }

    /**
     * Crea ([editando] = null) o edita una categoría de gasto o ingreso con su ícono local.
     * Devuelve los errores sin guardar nada si los hay. Un nombre repetido (sin importar
     * mayúsculas ni espacios) en el mismo tipo confundiría al elegirla, incluso si está archivada.
     */
    public suspend fun guardarCategoria(editando: Cuenta?, nombre: String, tipo: TipoCuenta, icono: String?): Set<ErrorCategoria> {
        require(tipo == TipoCuenta.GASTO || tipo == TipoCuenta.INGRESO) { "Una categoría es de gasto o de ingreso" }
        require(editando == null || editando.tipo == tipo) { "No se cambia el tipo de una categoría" }
        val limpio = nombre.trim()
        if (limpio.isEmpty() || limpio.length > Cuenta.LARGO_MAXIMO_NOMBRE) return setOf(ErrorCategoria.NOMBRE_VACIO)
        val repetido = repositorio.observarCuentas().first()
            .any { it.tipo == tipo && it.id != editando?.id && it.nombre.trim().lowercase() == limpio.lowercase() }
        if (repetido) return setOf(ErrorCategoria.NOMBRE_REPETIDO)
        repositorio.enTransaccion {
            val id = if (editando == null) {
                repositorio.crearCuenta(limpio, tipo).id
            } else {
                if (limpio != editando.nombre) repositorio.actualizarNombreCuenta(editando.id, limpio)
                editando.id
            }
            repositorio.actualizarIcono(id, icono)
        }
        return emptySet()
    }

}


/** Lo que impide guardar una categoría propia. */
public enum class ErrorCategoria { NOMBRE_VACIO, NOMBRE_REPETIDO }
