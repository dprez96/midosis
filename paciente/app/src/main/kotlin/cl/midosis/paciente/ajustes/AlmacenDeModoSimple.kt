package cl.midosis.paciente.ajustes

import android.content.Context
import java.io.File

/**
 * Si el paciente eligió el modo simple (HU-23, RF-M-20). No es un dato de salud: se guarda sin
 * cifrar, en una carpeta que no entra en respaldos. Al borrar todos los datos (HU-25) se borra
 * con lo demás y la aplicación vuelve al modo completo.
 */
class AlmacenDeModoSimple(private val archivo: File) {

    constructor(contexto: Context) : this(File(contexto.noBackupFilesDir, ARCHIVO))

    /** Si el archivo no existe o no se entiende, el modo completo: es el de siempre. */
    fun activo(): Boolean = archivo.takeIf { it.exists() }?.readText()?.trim() == ACTIVO

    fun guardar(activo: Boolean) {
        if (activo) {
            archivo.parentFile?.mkdirs()
            archivo.writeText(ACTIVO)
        } else {
            archivo.delete()
        }
    }

    private companion object {
        const val ARCHIVO = "modo-simple.txt"
        const val ACTIVO = "activo"
    }
}
