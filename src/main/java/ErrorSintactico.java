public class ErrorSintactico {
    private final int codigo;
    private final String descripcion;
    private final String lexema;
    private final int linea;
    private final String tipo; // "Sintáctico", "Ambito", "Semantico"

    public ErrorSintactico(int codigo, String descripcion, String lexema, int linea) {
        this(codigo, descripcion, lexema, linea, clasificarTipo(codigo));
    }

    public ErrorSintactico(int codigo, String descripcion, String lexema, int linea, String tipo) {
        this.codigo  = codigo;
        this.descripcion = descripcion;
        this.lexema  = lexema;
        this.linea   = linea;
        this.tipo    = (tipo != null && !tipo.isEmpty()) ? tipo : clasificarTipo(codigo);
    }

    private static String clasificarTipo(int codigo) {
        if (codigo == 533 || codigo == 534 || codigo == 601 || codigo == 602) {
            return "Ambito";
        }
        if (codigo >= 535 && codigo <= 550) {
            return "Semantico";
        }
        return "Sintáctico";
    }

    public int    getCodigo()      { return codigo; }
    public String getDescripcion() { return descripcion; }
    public String getLexema()      { return lexema; }
    public int    getLinea()       { return linea; }
    public String getTipo()        { return tipo; }
}

