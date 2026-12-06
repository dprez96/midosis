package cl.midosis.paciente.ajustes

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AlmacenDeModoSimpleTest {

    private fun almacen(): Pair<AlmacenDeModoSimple, File> {
        val archivo = File(Files.createTempDirectory("modo").toFile(), "modo-simple.txt")
        return AlmacenDeModoSimple(archivo) to archivo
    }

    @Test
    fun `sin elegir nada la aplicación usa el modo completo`() {
        val (a, _) = almacen()
        assertFalse(a.activo())
    }

    @Test
    fun `el modo simple elegido se recuerda`() {
        val (a, archivo) = almacen()
        a.guardar(true)
        assertTrue(a.activo())
        assertTrue(AlmacenDeModoSimple(archivo).activo())
    }

    @Test
    fun `volver al modo completo borra la elección`() {
        val (a, archivo) = almacen()
        a.guardar(true)
        a.guardar(false)
        assertFalse(a.activo())
        assertFalse(archivo.exists())
    }

    @Test
    fun `un archivo que no se entiende deja el modo completo`() {
        val (a, archivo) = almacen()
        archivo.writeText("quizás")
        assertFalse(a.activo())
    }
}
