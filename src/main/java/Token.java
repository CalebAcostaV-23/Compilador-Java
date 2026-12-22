public class Token {
    private int token;
    private String lexema;
    private int linea;

    public Token(int token, String lexema, int linea) {
        this.token = token;
        this.lexema = lexema;
        this.linea = linea;
    }

    public int getToken() { return token; }
    public String getLexema() { return lexema; }
    public int getLinea() { return linea; }

    @Override
    public String toString() {
        return "Token{" + token + ", '" + lexema + "', linea=" + linea + "}";
    }
}
