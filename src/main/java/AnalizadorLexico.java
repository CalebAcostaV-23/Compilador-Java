import java.util.ArrayList;
import java.util.List;

public class AnalizadorLexico {

    // Códigos de error especiales en la matriz
    private static final int ERROR_GENERICO   = 500;
    private static final int ERROR_501        = 501;
    private static final int ERROR_502        = 502;
    private static final int ERROR_503        = 503;
    private static final int ERROR_504        = 504;
    private static final int ERROR_505        = 505;

    // Tokens de aceptación — estados negativos en la matriz
    private static final int TOKEN_IDENTIFICADOR = -72;

    private MatrizTransicion matriz;
    private List<Token> tokens;
    private List<ErrorLexico> errores;

    // Contadores
    private int cntErrores, cntIdentificadores, cntComentarios;
    private int cntIdCadena, cntIdBin, cntIdDec, cntIdOct, cntIdHex, cntIdReal, cntIdExp, cntIdBool, cntIdReg;
    private int cntPalabraReservada, cntCadena, cntNumericaBin, cntNumericaDec;
    private int cntNumericaOct, cntNumericaHex, cntReal, cntExponencial;
    private int cntBooleana, cntNula;
    private int cntOpPostfix, cntOpLogicoBin, cntOpControl, cntOpMatematico;
    private int cntOpExponente, cntOpTurno, cntOpRelacional, cntOpSinIgualdad;
    private int cntOpLogico, cntOpTernario, cntOpAsignacion, cntAgrupamiento;

    public AnalizadorLexico(MatrizTransicion matriz) {
        this.matriz = matriz;
    }

    public void analizar(String codigo) {
        tokens   = new ArrayList<>();
        errores  = new ArrayList<>();
        resetContadores();

        int estado = 0;
        StringBuilder lexema = new StringBuilder();
        int lineaActual = 1;
        int lineaToken  = 1;
        int i = 0;

        char[] chars = codigo.toCharArray();

        while (i <= chars.length) {
            char c;
            int columna;

            if (i < chars.length) {
                c = chars[i];
                columna = MapeoColumnas.getColumna(c);
            } else {
                c = '\n';
                columna = 52;
            }

            int siguienteEstado = matriz.getSiguienteEstado(estado, columna);

            if (estado == 0 && (c == ' ' || c == '\t')) {
                i++;

            } else if (estado == 0 && (c == '\n' || c == '\r')) {
                if (c == '\n') lineaActual++;
                i++;

            } else if (estado == 0 && c == '*'
                    && i + 1 < chars.length && chars[i + 1] == '=') {
                lineaToken = lineaActual;
                generarToken(-145, "*=", lineaToken);
                i += 2;

            // !== → operador sin igualdad de tipo (-44)
            } else if (estado == 0 && c == '!'
                    && i + 2 < chars.length && chars[i + 1] == '=' && chars[i + 2] == '=') {
                lineaToken = lineaActual;
                generarToken(-44, "!==", lineaToken);
                i += 3;

            // != → mismo token que ¡=
            } else if (estado == 0 && c == '!'
                    && i + 1 < chars.length && chars[i + 1] == '=') {
                lineaToken = lineaActual;
                generarToken(-43, "!=", lineaToken);
                i += 2;

            } else if (estado == 0 && c == '#'
                    && (i + 1 >= chars.length || !Character.isLetter(chars[i + 1]))) {
                lineaToken = lineaActual;
                generarToken(-146, "#", lineaToken);
                i++;

            } else if (estado == 0
                    && i + 1 < chars.length
                    && (c == 'X' || c == 'x')
                    && (chars[i + 1] == 'l' || chars[i + 1] == 'L')) {
                int j = i + 2;
                while (j < chars.length && esDigitoHex(chars[j])) j++;
                if (j > i + 2) {
                    lineaToken = lineaActual;
                    generarToken(-9, new String(chars, i, j - i), lineaToken);
                    i = j;
                } else {
                    lexema.append(c);
                    lineaToken = lineaActual;
                    estado = matriz.getSiguienteEstado(0, columna);
                    i++;
                }

            } else if (estado == 1
                    && siguienteEstado != 3   // no es /*
                    && siguienteEstado != 5   // no es /=
                    && (esError(siguienteEstado) || (siguienteEstado == 2 && c != '/'))) {
                // / seguido de espacio, OC o salto de línea → operador división (-3), backtrack
                generarToken(-3, lexema.toString(), lineaToken);
                lexema.setLength(0);
                estado = 0;
                // i NO se incrementa: c se reprocesa en la siguiente iteración

            } else if (siguienteEstado > 0 && !esError(siguienteEstado)) {
                lexema.append(c);
                if (estado == 0) lineaToken = lineaActual;
                estado = siguienteEstado;
                if (c == '\n') lineaActual++;
                i++;

            } else if (siguienteEstado == 0) {
                lexema.append(c);
                estado = 0;
                if (c == '\n') lineaActual++;
                i++;

            } else if (siguienteEstado < 0 && !esError(siguienteEstado)) {
                // Identificador aceptado por backtrack pero el carácter que disparó la
                // aceptación es un dígito o '_' → seguir acumulando en el mismo estado.
                if (siguienteEstado == -72
                        && (Character.isDigit(c) || c == '_')) {
                    lexema.append(c);
                    i++;
                    // estado no cambia: seguimos en el mismo estado de identificador

                // El delimitador de cierre (/, ", ') activa aceptación por backtrack;
                // incluirlo en el lexema y consumirlo para que no se retokenice
                } else if (siguienteEstado == -2 || siguienteEstado == -5 || siguienteEstado == -6) {
                    lexema.append(c);
                    i++;
                }
                String lexStr = lexema.toString();

                if ((lexStr.equals("console") || lexStr.equals("Console"))
                        && i + 4 <= chars.length
                        && chars[i] == '.' && chars[i+1] == 'l'
                        && chars[i+2] == 'o' && chars[i+3] == 'g'
                        && (i + 4 >= chars.length
                            || (!Character.isLetterOrDigit(chars[i+4]) && chars[i+4] != '_'))) {
                    generarToken(-95, "Console.log", lineaToken);
                    i += 4;
                } else if (lexStr.equals("Console")
                        && i + 5 <= chars.length
                        && chars[i] == '.' && chars[i+1] == 'r'
                        && chars[i+2] == 'e' && chars[i+3] == 'a' && chars[i+4] == 'd'
                        && (i + 5 >= chars.length
                            || (!Character.isLetterOrDigit(chars[i+5]) && chars[i+5] != '_'))) {
                    generarToken(-127, "Console.read", lineaToken);
                    i += 5;
                } else {
                    generarToken(siguienteEstado, lexStr, lineaToken);
                }
                lexema.setLength(0);
                estado = 0;

            } else {
                if (siguienteEstado == ERROR_504 && c == '\n' && lexema.length() > 0) {
                    int ocSiguiente = matriz.getSiguienteEstado(estado, 53);
                    if (ocSiguiente < 0 && !esError(ocSiguiente)) {
                        generarToken(ocSiguiente, lexema.toString(), lineaToken);
                        lexema.setLength(0);
                        estado = 0;
                        lineaActual++;
                        i++;
                    } else {
                        generarError(siguienteEstado, lexema.toString(), lineaToken);
                        lexema.setLength(0);
                        estado = 0;
                        lineaActual++;
                    }
                } else {
                    // Error normalillo
                    if (estado == 0) {
                        lexema.append(c);
                        lineaToken = lineaActual;
                        i++;
                    }
                    String lexErr = lexema.toString();
                    if (esIdentificador(lexErr)) {
                        generarToken(-72, lexErr, lineaToken);
                    } else {
                        generarError(siguienteEstado, lexErr, lineaToken);
                    }
                    lexema.setLength(0);
                    estado = 0;
                    if (c == '\n') lineaActual++;
                }
            }

            if (i >= chars.length && estado == 0) break;
        }

        // Token incompleto al llegar al EOF (ej. cadena sin cerrar)
        if (lexema.length() > 0) {
            generarError(ERROR_504, lexema.toString(), lineaToken);
        }
    }

    private static boolean esDigitoHex(char c) {
        return (c >= '0' && c <= '9')
            || (c >= 'A' && c <= 'F')
            || (c >= 'a' && c <= 'f');
    }

    // DFA state 8 (entered via 'X' or 'x') lacks backtrack-accept transitions for
    // non-letter chars, so a standalone X/x would be reported as an error instead of
    // an identifier. Rescue any accumulated lexeme that looks like a valid identifier.
    private static boolean esIdentificador(String s) {
        if (s == null || s.isEmpty()) return false;
        char first = s.charAt(0);
        if (!Character.isLetter(first) && first != '_') return false;
        for (int k = 1; k < s.length(); k++) {
            char ch = s.charAt(k);
            if (!Character.isLetterOrDigit(ch) && ch != '_') return false;
        }
        return true;
    }

    private boolean esError(int estado) {
        return estado == ERROR_GENERICO || estado == ERROR_501
            || estado == ERROR_502   || estado == ERROR_503
            || estado == ERROR_504   || estado == ERROR_505;
    }

    private void generarToken(int tokenDFA, String lexema, int linea) {
        // Si es identificador, verificar palabras reservadas
        int tokenFinal = tokenDFA;
        if (tokenDFA == TOKEN_IDENTIFICADOR) {
            tokenFinal = PalabrasReservadas.verificar(lexema, tokenDFA);
            // Si no es palabra reservada, tokenFinal queda en -72 (identificador válido)
        } else if (tokenDFA == -10) {
            tokenFinal = PalabrasReservadas.verificar(lexema, TOKEN_IDENTIFICADOR);
            if (tokenFinal == TOKEN_IDENTIFICADOR) {
                tokenFinal = -72; // identificador regular (no es xtype)
            }
        }

        tokens.add(new Token(tokenFinal, lexema, linea));
        contarToken(tokenFinal, lexema);
    }

    private void generarError(int codigoError, String lexema, int linea) {
        String desc, tipo;
        int tokenErr;

        switch (codigoError) {
            case ERROR_501:
                tokenErr = 501;
                desc = "Carácter no reconocido dentro de cadena";
                tipo = "Error de cadena";
                break;
            case ERROR_502:
                tokenErr = 502;
                desc = "Carácter no válido en número";
                tipo = "Error numérico";
                break;
            case ERROR_503:
                tokenErr = 503;
                desc = "Carácter no válido en número hexadecimal";
                tipo = "Error numérico";
                break;
            case ERROR_504:
                tokenErr = 504;
                desc = "Cadena o comentario sin cerrar";
                tipo = "Error de cadena/comentario";
                break;
            case ERROR_505:
                tokenErr = 505;
                desc = "Se espera una letra o número";
                tipo = "Error léxico";
                break;
            default:
                tokenErr = 500;
                desc = "Carácter no reconocido: '" + lexema + "'";
                tipo = "Error léxico";
        }

        if (lexema.contains("\n") && (codigoError == ERROR_501 || codigoError == ERROR_GENERICO)) {
            desc = "no se aceptan saltos de línea en cadena: \"" + lexema.replace("\n","") + "\"";
            tipo = "Error de cadena";
            tokenErr = 504;
        }

        errores.add(new ErrorLexico(tokenErr, desc, lexema, tipo, linea));
        cntErrores++;
    }

    private void contarToken(int token, String lexema) {
        // Identificadores (Registro / General -72 y tipados -15 al -22)
        if (token == -72 || (token <= -15 && token >= -22)) {
            cntIdentificadores++;
            if (lexema != null && !lexema.isEmpty()) {
                if (lexema.startsWith("@")) cntIdCadena++;
                else if (lexema.startsWith("#B") || lexema.startsWith("#b")) cntIdBin++;
                else if (lexema.startsWith("#D") || lexema.startsWith("#d")) cntIdDec++;
                else if (lexema.startsWith("#O") || lexema.startsWith("#o")) cntIdOct++;
                else if (lexema.startsWith("#X") || lexema.startsWith("#x")) cntIdHex++;
                else if (lexema.startsWith("$")) cntIdReal++;
                else if (lexema.startsWith("¿") || lexema.startsWith("\u00bf")) cntIdExp++;
                else if (lexema.startsWith("¡") || lexema.startsWith("\u00a1")) cntIdBool++;
                else cntIdReg++;
            } else {
                cntIdReg++;
            }
            return;
        }

        // Palabras reservadas que comienzan con x (xtype)
        if (token == -10) { cntPalabraReservada++; return; }

        // Palabras reservadas (-73 a -144)
        if (token <= -73 && token >= -144) {
            if (token == -90 || token == -91) { cntBooleana++; return; }
            if (token == -92) { cntNula++; return; }
            cntPalabraReservada++;
            return;
        }

        // Operadores de exponente (** -> -30 o ^ -> -40 / -33)
        if (token == -30) { cntOpExponente++; return; }

        // Operadores de asignación compuestos y flecha
        if (token == -45 || token == -25 || token == -28 || token == -4 || token == -145
         || token == -33 || token == -36 || token == -41 || token == -46
         || token == -52 || token == -58 || token == -59) {
            cntOpAsignacion++;
            return;
        }

        // Operadores relacionales (incluye <, <=, >, >=, ==, ¡= / != -> -43, <> -> -53)
        if (token == -43 || token == -47 || token == -49 || token == -51
         || token == -53 || token == -54 || token == -57) {
            cntOpRelacional++;
            return;
        }

        // Sin igualdad de conversión de tipo (!== -> -44, === -> -48)
        if (token == -44 || token == -48) { cntOpSinIgualdad++; return; }

        // Postfix (++ -> -24, -- -> -27)
        if (token == -24 || token == -27) { cntOpPostfix++; return; }

        // Operadores de turno (<< -> -50, >> -> -55, >>> -> -56)
        if (token == -50 || token == -55 || token == -56) { cntOpTurno++; return; }

        // Operadores lógicos binarios (~ -> -60, | -> -37, & -> -34, ^ -> -40)
        if (token == -60 || token == -37 || token == -34 || token == -40) { cntOpLogicoBin++; return; }

        // Cadenas
        if (token == -5 || token == -6) { cntCadena++; return; }

        // Constantes numéricas
        if (token == -7)  { cntNumericaBin++; return; }
        if (token == -8)  { cntNumericaOct++; return; }
        if (token == -9)  { cntNumericaHex++; return; }
        if (token == -11) { cntNumericaDec++; return; }
        if (token == -12) { cntReal++; return; }
        if (token == -13 || token == -14) { cntExponencial++; return; }

        // Comentarios
        if (token == -1 || token == -2) { cntComentarios++; return; }

        // Operadores matemáticos (+ -> -23, - -> -26, * -> -29, / -> -3, % -> -32, # -> -146)
        if (token == -23 || token == -26 || token == -29 || token == -3 || token == -32 || token == -146) {
            cntOpMatematico++; return;
        }

        // Operadores lógicos (! -> -42, && -> -35, || -> -38 / -39)
        if (token == -42 || token == -35 || token == -38 || token == -39) {
            cntOpLogico++; return;
        }

        // Operador ternario (? -> -61)
        if (token == -61) {
            cntOpTernario++; return;
        }

        // Operadores de control (. -> -68, , -> -69, ; -> -70, : -> -71)
        if (token == -68 || token == -69 || token == -70 || token == -71) {
            cntOpControl++; return;
        }

        // Agrupamiento ({, }, [, ], (, ))
        if (token == -62 || token == -63 || token == -64 || token == -65 || token == -66 || token == -67) {
            cntAgrupamiento++; return;
        }
    }

    private void resetContadores() {
        cntErrores = cntIdentificadores = cntComentarios = 0;
        cntIdCadena = cntIdBin = cntIdDec = cntIdOct = cntIdHex = 0;
        cntIdReal = cntIdExp = cntIdBool = cntIdReg = 0;
        cntPalabraReservada = cntCadena = cntNumericaBin = cntNumericaDec = 0;
        cntNumericaOct = cntNumericaHex = cntReal = cntExponencial = 0;
        cntBooleana = cntNula = 0;
        cntOpPostfix = cntOpLogicoBin = cntOpControl = cntOpMatematico = 0;
        cntOpExponente = cntOpTurno = cntOpRelacional = cntOpSinIgualdad = 0;
        cntOpLogico = cntOpTernario = cntOpAsignacion = cntAgrupamiento = 0;
    }

    // Getters
    public List<Token> getTokens()           { return tokens; }
    public List<ErrorLexico> getErrores()    { return errores; }
    public int getCntErrores()               { return cntErrores; }
    public int getCntIdentificadores()       { return cntIdentificadores; }
    public int getCntIdCadena()              { return cntIdCadena; }
    public int getCntIdBin()                 { return cntIdBin; }
    public int getCntIdDec()                 { return cntIdDec; }
    public int getCntIdOct()                 { return cntIdOct; }
    public int getCntIdHex()                 { return cntIdHex; }
    public int getCntIdReal()                { return cntIdReal; }
    public int getCntIdExp()                 { return cntIdExp; }
    public int getCntIdBool()                { return cntIdBool; }
    public int getCntIdReg()                 { return cntIdReg; }
    public int getCntComentarios()           { return cntComentarios; }
    public int getCntPalabraReservada()      { return cntPalabraReservada; }
    public int getCntCadena()               { return cntCadena; }
    public int getCntNumericaBin()           { return cntNumericaBin; }
    public int getCntNumericaDec()           { return cntNumericaDec; }
    public int getCntNumericaOct()           { return cntNumericaOct; }
    public int getCntNumericaHex()           { return cntNumericaHex; }
    public int getCntReal()                  { return cntReal; }
    public int getCntExponencial()           { return cntExponencial; }
    public int getCntBooleana()             { return cntBooleana; }
    public int getCntNula()                  { return cntNula; }
    public int getCntOpPostfix()             { return cntOpPostfix; }
    public int getCntOpLogicoBin()           { return cntOpLogicoBin; }
    public int getCntOpControl()             { return cntOpControl; }
    public int getCntOpMatematico()          { return cntOpMatematico; }
    public int getCntOpExponente()           { return cntOpExponente; }
    public int getCntOpTurno()               { return cntOpTurno; }
    public int getCntOpRelacional()          { return cntOpRelacional; }
    public int getCntOpSinIgualdad()         { return cntOpSinIgualdad; }
    public int getCntOpLogico()              { return cntOpLogico; }
    public int getCntOpTernario()            { return cntOpTernario; }
    public int getCntOpAsignacion()          { return cntOpAsignacion; }
    public int getCntAgrupamiento()          { return cntAgrupamiento; }
}
