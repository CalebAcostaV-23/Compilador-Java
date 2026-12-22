/**
 * Representa un evento de ámbito: creación (CREO) o salida (Exit) de un ámbito numerado.
 */
public class RegistroAmbito {

    private final int linea;
    private final int idAmbito;       // ID secuencial: 0, 1, 2, 3...
    private final boolean esCreacion; // true = CREO, false = Exit

    public RegistroAmbito(int linea, int idAmbito, boolean esCreacion) {
        this.linea = linea;
        this.idAmbito = idAmbito;
        this.esCreacion = esCreacion;
    }

    public int getLinea()      { return linea; }
    public int getIdAmbito()   { return idAmbito; }
    public boolean esCreacion() { return esCreacion; }

    @Override
    public String toString() {
        return "Linea " + linea + " ---> Ambito - " + idAmbito + " ---> " + (esCreacion ? "Inició" : "Terminó");
    }
}
