package io.github.joako601.finanzas.ui.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.lectura.AppQueAvisa
import io.github.joako601.finanzas.lectura.PreferenciasLectura
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Leer los avisos de los bancos: si Android dio el acceso y qué apps se leen. */
class LecturaBancosViewModel(private val lectura: PreferenciasLectura) : ViewModel() {

    val apps: StateFlow<List<AppQueAvisa>> = lectura.apps

    private val _concedido = MutableStateFlow(lectura.accesoConcedido())
    val concedido: StateFlow<Boolean> = _concedido.asStateFlow()

    /** El acceso se da y se quita en los ajustes de Android. */
    fun alRegresar() {
        _concedido.value = lectura.accesoConcedido()
    }

    fun cambiarLectura(paquete: String, leer: Boolean) = lectura.cambiarLectura(paquete, leer)

    fun intentAcceso() = lectura.intentAcceso()

    companion object {
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                LecturaBancosViewModel((this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp).contenedor.preferenciasLectura)
            }
        }
    }
}
