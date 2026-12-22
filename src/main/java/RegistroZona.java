import java.util.ArrayList;
import java.util.List;

/**
 * Representa un evento de cambio de zonas (AD / AE) en una línea del código fuente.
 */
public class RegistroZona {

    public static class Cambio {
        private final String nombreZona; // ej. "[AD] Área de Declaración" o "[AE] Área de Ejecución"
        private final boolean estado;    // true o false

        public Cambio(String nombreZona, boolean estado) {
            this.nombreZona = nombreZona;
            this.estado = estado;
        }

        public String getNombreZona() {
            return nombreZona;
        }

        public boolean getEstado() {
            return estado;
        }
    }

    private final int linea;
    private final List<Cambio> cambios;

    public RegistroZona(int linea) {
        this.linea = linea;
        this.cambios = new ArrayList<>();
    }

    public void agregarCambio(String nombreZona, boolean estado) {
        this.cambios.add(new Cambio(nombreZona, estado));
    }

    public int getLinea() {
        return linea;
    }

    public List<Cambio> getCambios() {
        return cambios;
    }
}
