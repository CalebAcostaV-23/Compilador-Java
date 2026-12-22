public class RegistroPrefijo {
    private final int linea;
    private final String variableDestino;
    private final String operadorAsignacion;
    private final String expresionInfija;
    private final String expresionPrefija;
    private final String ecuacionPrefijaCompleta;

    public RegistroPrefijo(int linea, String variableDestino, String operadorAsignacion,
                           String expresionInfija, String expresionPrefija) {
        this.linea = linea;
        this.variableDestino = variableDestino;
        this.operadorAsignacion = operadorAsignacion;
        this.expresionInfija = expresionInfija;
        this.expresionPrefija = expresionPrefija;
        if (expresionPrefija == null || expresionPrefija.trim().isEmpty()) {
            this.ecuacionPrefijaCompleta = operadorAsignacion + " " + variableDestino;
        } else {
            this.ecuacionPrefijaCompleta = operadorAsignacion + " " + variableDestino + " " + expresionPrefija;
        }
    }

    public int getLinea() {
        return linea;
    }

    public String getVariableDestino() {
        return variableDestino;
    }

    public String getOperadorAsignacion() {
        return operadorAsignacion;
    }

    public String getExpresionInfija() {
        return expresionInfija;
    }

    public String getExpresionPrefija() {
        return expresionPrefija;
    }

    public String getEcuacionPrefijaCompleta() {
        return ecuacionPrefijaCompleta;
    }

    public String toSalidaFormato() {
        return "[Línea " + linea + "]  Prefijo: " + ecuacionPrefijaCompleta;
    }

    @Override
    public String toString() {
        return toSalidaFormato();
    }
}
