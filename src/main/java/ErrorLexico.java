public class ErrorLexico {
    private int token;
    private String descripcion;
    private String lexema;
    private String tipoError;
    private int linea;

    public ErrorLexico(int token, String descripcion, String lexema, String tipoError, int linea) {
        this.token = token;
        this.descripcion = descripcion;
        this.lexema = lexema;
        this.tipoError = tipoError;
        this.linea = linea;
    }

    public int getToken() { return token; }
    public String getDescripcion() { return descripcion; }
    public String getLexema() { return lexema; }
    public String getTipoError() { return tipoError; }
    public int getLinea() { return linea; }
}
