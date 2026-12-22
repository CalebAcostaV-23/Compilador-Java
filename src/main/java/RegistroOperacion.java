public class RegistroOperacion {
    private final String operador;
    private final String arg1;
    private final String arg2;
    private final String resultado;

    public RegistroOperacion(String operador, String arg1, String arg2, String resultado) {
        this.operador = operador;
        this.arg1 = arg1;
        this.arg2 = arg2;
        this.resultado = resultado;
    }

    public String getOperador() { return operador; }
    public String getArg1() { return arg1; }
    public String getArg2() { return arg2; }
    public String getResultado() { return resultado; }

    /**
     * Formato requerido por la asignación:
     * Operaciones binarias: op,valor1,valor2,tempN
     * Asignación final:     =,variable,tempN
     */
    public String toFormatoCsv() {
        if ("=".equals(operador)) {
            return "=, " + arg1 + ", " + arg2;
        }
        return operador + ", " + arg1 + ", " + arg2 + ", " + resultado;
    }

    @Override
    public String toString() {
        return toFormatoCsv();
    }
}
