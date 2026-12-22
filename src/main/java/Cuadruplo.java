public class Cuadruplo {
    private String etiqueta;
    private final String accion;
    private final String val1;
    private final String val2;
    private final String result;
    private final int ambito;
    private final int linea;

    public Cuadruplo(String etiqueta, String accion, String val1, String val2, String result, int ambito, int linea) {
        this.etiqueta = etiqueta != null ? etiqueta : "";
        this.accion = accion != null ? accion : "";
        this.val1 = val1 != null ? val1 : "";
        this.val2 = val2 != null ? val2 : "";
        this.result = result != null ? result : "";
        this.ambito = ambito;
        this.linea = linea;
    }

    public Cuadruplo(String accion, String val1, String val2, String result, int ambito, int linea) {
        this("", accion, val1, val2, result, ambito, linea);
    }

    public String getEtiqueta() { return etiqueta; }
    public void setEtiqueta(String etiqueta) { this.etiqueta = etiqueta != null ? etiqueta : ""; }

    public String getAccion() { return accion; }
    public String getVal1() { return val1; }
    public String getVal2() { return val2; }
    public String getResult() { return result; }
    public int getAmbito() { return ambito; }
    public int getLinea() { return linea; }

    @Override
    public String toString() {
        return String.format("[%s] %s %s %s -> %s (Amb: %d, Lin: %d)",
                etiqueta.isEmpty() ? "-" : etiqueta, accion, val1, val2, result, ambito, linea);
    }
}
