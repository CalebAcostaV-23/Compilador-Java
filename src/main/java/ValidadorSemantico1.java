import java.util.*;


public class ValidadorSemantico1 {

    public static final String T_BIN     = "Bin";
    public static final String T_DEC     = "Dec";
    public static final String T_OCT     = "Oct";
    public static final String T_HEX     = "Hex";
    public static final String T_REAL    = "Real";
    public static final String T_EXP     = "exp";
    public static final String T_CADENA  = "Cadena";
    public static final String T_BOOLEAN = "Boolean";
    public static final String T_VARIANT = "Variant";
    public static final String T_ERROR   = "Error";

    private static int getIndexTipo(String t) {
        if (t == null) return 8; // Variant por defecto
        String s = t.trim().toLowerCase();
        if (s.startsWith("bin")) return 0;
        if (s.equals("dec") || s.equals("int") || s.startsWith("decimal") || s.equals("entero")) return 1;
        if (s.startsWith("oct")) return 2;
        if (s.startsWith("hex")) return 3;
        if (s.startsWith("real") || s.startsWith("float") || s.startsWith("double")) return 4;
        if (s.startsWith("exp")) return 5;
        if (s.startsWith("cad") || s.startsWith("str")) return 6;
        if (s.startsWith("bool")) return 7;
        if (s.startsWith("var")) return 8;
        return 8; // Variant
    }

    public static String getNombreTipoEspanol(String tipo) {
        if (tipo == null) return "Variant";
        switch (tipo) {
            case T_BIN:     return "Binario";
            case T_DEC:     return "Decimal";
            case T_OCT:     return "Octal";
            case T_HEX:     return "Hexadecimal";
            case T_REAL:    return "Real";
            case T_EXP:     return "Exponencial";
            case T_CADENA:  return "Cadena";
            case T_BOOLEAN: return "Booleana";
            case T_VARIANT: return "Variant";
            default:        return tipo;
        }
    }

    public static int getCodigoErrorOperador(String op) {
        if (op == null) return 547;
        switch (op) {
            case "=":
            case ":=":
            case "+=":
            case "-=":
            case "*=":
            case "/=":
            case "%=":
                return 535; // Asignación
            case "+":
                return 536; // Suma
            case "-":
                return 537; // Resta
            case "*":
                return 538; // Multiplicación
            case "/":
            case "//":
            case "#":
                return 539; // División
            case "%":
                return 540; // Módulo
            case "<":
            case "<=":
            case ">":
            case ">=":
            case "==":
            case "===":
            case "!=":
            case "!==":
            case "<>":
                return 541; // Relacionales
            case "&&":
            case "||":
            case "!":
                return 542; // Lógicos
            case "^":
            case "**":
            case "<<":
            case ">>":
            case ">>>":
            case "&":
            case "|":
            case "~":
                return 543; // Bits / Shifts
            default:
                return 547;
        }
    }

    public static String generarMensajeErrorOperacion(String operador, String tipo1, String tipo2) {
        String t1Esp = getNombreTipoEspanol(tipo1);
        String t2Esp = getNombreTipoEspanol(tipo2);
        switch (operador) {
            case "+":
            case "+=":
                return "Operación inválida '" + operador + "': tipos incompatibles entre " + t1Esp + " y " + t2Esp;
            case "-":
            case "-=":
                return "Operación inválida '" + operador + "': tipos incompatibles entre " + t1Esp + " y " + t2Esp;
            case "*":
            case "*=":
                return "Conflicto en multiplicación '" + operador + "': no se permite operar entre " + t1Esp + " y " + t2Esp;
            case "/":
            case "//":
            case "/=":
            case "#":
                return "Conflicto en división '" + operador + "': tipos no combinables entre " + t1Esp + " y " + t2Esp;
            case "%":
            case "%=":
                return "Operación de residuo '" + operador + "' no admitida entre tipos " + t1Esp + " y " + t2Esp;
            case "<":
            case "<=":
            case ">":
            case ">=":
            case "==":
            case "===":
            case "!=":
            case "!==":
            case "<>":
                return "Comparación no permitida: operador relacional '" + operador + "' incompatible entre " + t1Esp + " y " + t2Esp;
            case "&&":
            case "||":
            case "!":
                return "Operación lógica inválida: '" + operador + "' requiere operandos Booleanos, recibido " + t1Esp + " y " + t2Esp;
            case "<<":
            case ">>":
            case ">>>":
            case "^":
            case "**":
            case "&":
            case "|":
            case "~":
                return "Operación a nivel de bits inválida: '" + operador + "' no aplicable entre " + t1Esp + " y " + t2Esp;
            default:
                return "Discrepancia semántica: operador '" + operador + "' incompatible entre " + t1Esp + " y " + t2Esp;
        }
    }

    // ── Matriz Suma (+) [Slide 10] ───────────────────────────────────────────
    private static final String[][] MATRIZ_SUMA = {
        // Bin,      Dec,      Oct,      Hex,      Real,     exp,      Cadena,   Boolean,  Variant
        { T_BIN,    T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_CADENA, T_ERROR,  T_BIN },     // Bin
        { T_ERROR,  T_DEC,    T_ERROR,  T_ERROR,  T_REAL,   T_EXP,    T_CADENA, T_ERROR,  T_DEC },     // Dec
        { T_ERROR,  T_ERROR,  T_OCT,    T_ERROR,  T_ERROR,  T_ERROR,  T_CADENA, T_ERROR,  T_OCT },     // Oct
        { T_ERROR,  T_ERROR,  T_ERROR,  T_HEX,    T_ERROR,  T_ERROR,  T_CADENA, T_ERROR,  T_HEX },     // Hex
        { T_ERROR,  T_REAL,   T_ERROR,  T_ERROR,  T_REAL,   T_EXP,    T_CADENA, T_ERROR,  T_REAL },    // Real
        { T_ERROR,  T_EXP,    T_ERROR,  T_ERROR,  T_EXP,    T_EXP,    T_CADENA, T_ERROR,  T_EXP },     // exp
        { T_CADENA, T_CADENA, T_CADENA, T_CADENA, T_CADENA, T_CADENA, T_CADENA, T_CADENA, T_CADENA },  // Cadena
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_CADENA, T_ERROR,  T_ERROR },   // Boolean
        { T_BIN,    T_DEC,    T_OCT,    T_HEX,    T_REAL,   T_EXP,    T_CADENA, T_ERROR,  T_VARIANT }  // Variant
    };

    // ── Matriz Resta (-) [Slide 11] ──────────────────────────────────────────
    private static final String[][] MATRIZ_RESTA = {
        // Bin,      Dec,      Oct,      Hex,      Real,     exp,      Cadena,   Boolean,  Variant
        { T_BIN,    T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_BIN },
        { T_ERROR,  T_DEC,    T_ERROR,  T_ERROR,  T_REAL,   T_EXP,    T_ERROR,  T_ERROR,  T_DEC },
        { T_ERROR,  T_ERROR,  T_OCT,    T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_OCT },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_HEX,    T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_HEX },
        { T_ERROR,  T_REAL,   T_ERROR,  T_ERROR,  T_REAL,   T_EXP,    T_ERROR,  T_ERROR,  T_REAL },
        { T_ERROR,  T_EXP,    T_ERROR,  T_ERROR,  T_EXP,    T_EXP,    T_ERROR,  T_ERROR,  T_EXP },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR },
        { T_BIN,    T_DEC,    T_OCT,    T_HEX,    T_REAL,   T_EXP,    T_ERROR,  T_ERROR,  T_VARIANT }
    };

    // ── Matriz Multiplicación (*) [Slide 12] ─────────────────────────────────
    private static final String[][] MATRIZ_MULT = MATRIZ_RESTA; // Idéntica a resta

    // ── Matriz División (/) [Slide 13] ───────────────────────────────────────
    private static final String[][] MATRIZ_DIV = {
        // Bin,      Dec,      Oct,      Hex,      Real,     exp,      Cadena,   Boolean,  Variant
        { T_BIN,    T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_BIN },
        { T_ERROR,  T_REAL,   T_ERROR,  T_ERROR,  T_REAL,   T_EXP,    T_ERROR,  T_ERROR,  T_REAL },
        { T_ERROR,  T_ERROR,  T_OCT,    T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_OCT },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_HEX,    T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_HEX },
        { T_ERROR,  T_REAL,   T_ERROR,  T_ERROR,  T_EXP,    T_EXP,    T_ERROR,  T_ERROR,  T_EXP },
        { T_ERROR,  T_EXP,    T_ERROR,  T_ERROR,  T_EXP,    T_EXP,    T_ERROR,  T_ERROR,  T_EXP },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR },
        { T_BIN,    T_REAL,   T_OCT,    T_HEX,    T_EXP,    T_EXP,    T_ERROR,  T_ERROR,  T_VARIANT }
    };

    // ── Matriz Especiales (%, ^, <<, >>, >>>) [Slide 14] ─────────────────────
    private static final String[][] MATRIZ_ESPECIALES = {
        // Bin,      Dec,      Oct,      Hex,      Real,     exp,      Cadena,   Boolean,  Variant
        { T_ERROR,  T_BIN,    T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_BIN },
        { T_ERROR,  T_DEC,    T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_REAL },
        { T_ERROR,  T_OCT,    T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_OCT },
        { T_ERROR,  T_HEX,    T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_HEX },
        { T_ERROR,  T_REAL,   T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_EXP },
        { T_ERROR,  T_EXP,    T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_EXP },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR },
        { T_ERROR,  T_VARIANT,T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_VARIANT }
    };

    // ── Matriz Relacionales (==, !=, <, <=, >, >=) [Slide 15] ───────────────
    private static final String[][] MATRIZ_RELACIONALES = {
        // Bin,        Dec,        Oct,        Hex,        Real,       exp,        Cadena,     Boolean,    Variant
        { T_BOOLEAN,  T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_BOOLEAN },
        { T_ERROR,    T_BOOLEAN,  T_ERROR,    T_ERROR,    T_BOOLEAN,  T_BOOLEAN,  T_ERROR,    T_ERROR,    T_BOOLEAN },
        { T_ERROR,    T_ERROR,    T_BOOLEAN,  T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_BOOLEAN },
        { T_ERROR,    T_ERROR,    T_ERROR,    T_BOOLEAN,  T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_BOOLEAN },
        { T_ERROR,    T_BOOLEAN,  T_ERROR,    T_ERROR,    T_BOOLEAN,  T_BOOLEAN,  T_ERROR,    T_ERROR,    T_BOOLEAN },
        { T_ERROR,    T_BOOLEAN,  T_ERROR,    T_ERROR,    T_BOOLEAN,  T_BOOLEAN,  T_ERROR,    T_ERROR,    T_BOOLEAN },
        { T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_BOOLEAN,  T_ERROR,    T_BOOLEAN },
        { T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_ERROR,    T_BOOLEAN,  T_BOOLEAN },
        { T_BOOLEAN,  T_BOOLEAN,  T_BOOLEAN,  T_BOOLEAN,  T_BOOLEAN,  T_BOOLEAN,  T_BOOLEAN,  T_BOOLEAN,  T_BOOLEAN }
    };

    // ── Matriz Lógicos (&&, ||, !) [Slide 16] ────────────────────────────────
    private static final String[][] MATRIZ_LOGICOS = {
        // Bin,      Dec,      Oct,      Hex,      Real,     exp,      Cadena,   Boolean,    Variant
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,    T_ERROR },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,    T_ERROR },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,    T_ERROR },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,    T_ERROR },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,    T_ERROR },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,    T_ERROR },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,    T_ERROR },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_BOOLEAN,  T_BOOLEAN },
        { T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_ERROR,  T_BOOLEAN,  T_VARIANT }
    };

    public static String evaluarOperacion(String op, String tipo1, String tipo2) {
        int i1 = getIndexTipo(tipo1);
        int i2 = getIndexTipo(tipo2);

        if (op == null) return T_ERROR;
        switch (op) {
            case "+":
            case "+=":
                return MATRIZ_SUMA[i1][i2];
            case "-":
            case "-=":
                return MATRIZ_RESTA[i1][i2];
            case "*":
            case "*=":
                return MATRIZ_MULT[i1][i2];
            case "/":
            case "//":
            case "/=":
                return MATRIZ_DIV[i1][i2];
            case "%":
            case "%=":
            case "^":
            case "**":
            case "<<":
            case ">>":
            case ">>>":
            case "~":
                return MATRIZ_ESPECIALES[i1][i2];
            case "==":
            case "===":
            case "!=":
            case "!==":
            case "<>":
                return MATRIZ_RELACIONALES[i1][i2];
            case "<":
            case "<=":
            case ">":
            case ">=":
                if (i1 == 6 || i2 == 6 || i1 == 7 || i2 == 7) {
                    return T_ERROR;
                }
                return MATRIZ_RELACIONALES[i1][i2];
            case "&&":
            case "||":
            case "&":
            case "|":
            case "!":
            case "#":
                return MATRIZ_LOGICOS[i1][i2];
            default:
                return T_ERROR;
        }
    }

    public static boolean esAsignacionCompatible(String tipoVar, String tipoExpr) {
        if (tipoVar == null || tipoExpr == null) return true;
        if ("void".equalsIgnoreCase(tipoExpr) || "tvoid".equalsIgnoreCase(tipoExpr)) return false;
        if (tipoVar.equalsIgnoreCase(T_VARIANT) || tipoExpr.equalsIgnoreCase(T_VARIANT)) return true;
        if (tipoExpr.equalsIgnoreCase(T_ERROR)) return false;

        int iVar = getIndexTipo(tipoVar);
        int iExp = getIndexTipo(tipoExpr);
        if (iVar == iExp) return true;

        // Promoción: Real recibe Dec
        if (iVar == 4 && iExp == 1) return true;
        // Promoción: exp recibe Real o Dec
        if (iVar == 5 && (iExp == 4 || iExp == 1)) return true;

        return false;
    }

    public static String deducirTipoOperando(String token, Map<String, String> tiposTemporales, Map<String, String> tablaSimbolosTipos) {
        if (token == null || token.isEmpty()) return T_DEC;

        if (tiposTemporales != null && tiposTemporales.containsKey(token)) {
            return tiposTemporales.get(token);
        }

        if (tablaSimbolosTipos != null && tablaSimbolosTipos.containsKey(token)) {
            return normalizarTipo(tablaSimbolosTipos.get(token));
        }

        // Constantes
        if ("true".equalsIgnoreCase(token) || "false".equalsIgnoreCase(token)) return T_BOOLEAN;
        if (token.startsWith("\"") && token.endsWith("\"")) return T_CADENA;
        if (token.startsWith("'") && token.endsWith("'")) return T_CADENA;

        if (token.matches("(?i)^[01]+b$") || token.matches("(?i)^0b[01]+$") || token.matches("(?i)^xb[01]+$")) return T_BIN;
        if (token.matches("(?i)^0x[0-9a-f]+$") || token.matches("(?i)^[0-9a-f]+h$") || token.matches("(?i)^xl[0-9a-f]+$")) return T_HEX;
        if (token.matches("(?i)^0c[0-7]+$") || token.matches("(?i)^[0-7]+[co]$") || token.matches("(?i)^xo[0-7]+$")) return T_OCT;
        if (token.matches("(?i)^[0-9]+(\\.[0-9]+)?e[+-]?[0-9]+$")) return T_EXP;
        if (token.contains(".")) return T_REAL;
        if (token.matches("^-?[0-9]+$")) return T_DEC;

        char c = token.charAt(0);
        if (c == '#' || c == '$' || c == '@' || c == '¿' || c == '¡') {
            return normalizarTipo(Simbolo.deducirTipo(token));
        }

        return T_DEC;
    }

    public static String normalizarTipo(String t) {
        if (t == null) return T_DEC;
        String s = t.trim().toLowerCase();
        if (s.startsWith("tbin") || s.startsWith("bin")) return T_BIN;
        if (s.startsWith("tdec") || s.equals("dec") || s.equals("int") || s.startsWith("decimal") || s.equals("entero")) return T_DEC;
        if (s.startsWith("toct") || s.startsWith("oct")) return T_OCT;
        if (s.startsWith("thex") || s.startsWith("hex")) return T_HEX;
        if (s.startsWith("treal") || s.startsWith("real") || s.startsWith("float") || s.startsWith("double")) return T_REAL;
        if (s.startsWith("texp") || s.startsWith("exp")) return T_EXP;
        if (s.startsWith("tcad") || s.startsWith("tstr") || s.startsWith("cad") || s.startsWith("str")) return T_CADENA;
        if (s.startsWith("tbool") || s.startsWith("bool")) return T_BOOLEAN;
        if (s.startsWith("var")) return T_VARIANT;
        return T_DEC;
    }

    public static boolean esIdentificador(String s) {
        if (s == null || s.isEmpty()) return false;
        char c = s.charAt(0);
        return c == '#' || c == '$' || c == '@' || c == '¿' || c == '¡';
    }

    // ── Estructura de fila para la hoja / tabla "Semantica 1" ─────────────────
    public static class FilaSemantica1 {
        private final int linea;
        private int tBin     = 0;
        private int tDec     = 0;
        private int tOct     = 0;
        private int tHex     = 0;
        private int tReal    = 0;
        private int tExp     = 0;
        private int tCadena  = 0;
        private int tBoolean = 0;
        private int tVariant = 0;
        private String asignacionFinal = "";
        private int errores      = 0;

        public FilaSemantica1(int linea) {
            this.linea = linea;
        }

        public void incrementarTipo(String tipo) {
            if (tipo == null) return;
            switch (tipo) {
                case T_BIN:     tBin++; break;
                case T_DEC:     tDec++; break;
                case T_OCT:     tOct++; break;
                case T_HEX:     tHex++; break;
                case T_REAL:    tReal++; break;
                case T_EXP:     tExp++; break;
                case T_CADENA:  tCadena++; break;
                case T_BOOLEAN: tBoolean++; break;
                case T_VARIANT: tVariant++; break;
                default:        tVariant++; break;
            }
        }

        public void incrementarVariant(int delta) { tVariant += delta; }
        public void setAsignacionFinal(String s)  { this.asignacionFinal = s; }
        public void incrementarErrores()          { errores++; }

        public int getLinea()                { return linea; }
        public int getTBin()                 { return tBin; }
        public int getTDec()                 { return tDec; }
        public int getTOct()                 { return tOct; }
        public int getTHex()                 { return tHex; }
        public int getTReal()                { return tReal; }
        public int getTExp()                 { return tExp; }
        public int getTCadena()              { return tCadena; }
        public int getTBoolean()             { return tBoolean; }
        public int getTVariant()             { return tVariant; }
        public String getAsignacionFinal()   { return asignacionFinal; }
        public int getErrores()              { return errores; }

        public Object[] toArray() {
            return new Object[]{
                linea, tBin, tDec, tOct, tHex, tReal, tExp, tCadena, tBoolean, tVariant, asignacionFinal, errores
            };
        }
    }

    public static class ResultadoSemantico1 {
        private final List<FilaSemantica1> filas;
        private final List<ErrorSintactico> erroresSemanticos;

        public ResultadoSemantico1(List<FilaSemantica1> filas, List<ErrorSintactico> erroresSemanticos) {
            this.filas = filas;
            this.erroresSemanticos = erroresSemanticos;
        }

        public List<FilaSemantica1> getFilas() { return filas; }
        public List<ErrorSintactico> getErroresSemanticos() { return erroresSemanticos; }
    }

    /**
     * Procesa todas las ecuaciones desglosadas evaluando sus tipos y cuádruplos,
     * generando la lista de filas y la lista de errores semánticos (535-547).
     */
    public static ResultadoSemantico1 procesarSemantica1(
            List<GeneradorOperaciones.EcuacionDesglosada> ecuaciones,
            List<Simbolo> simbolos,
            List<RegistroAmbito> regAmbitos) {

        List<FilaSemantica1> filas = new ArrayList<>();
        List<ErrorSintactico> erroresSem = new ArrayList<>();
        if (ecuaciones == null || ecuaciones.isEmpty()) {
            return new ResultadoSemantico1(filas, erroresSem);
        }

        // Contadores acumulativos de temporales por tipo en todo el código
        int cntBool = 0, cntReal = 0, cntDec = 0, cntVar = 0;
        int cntBin = 0, cntOct = 0, cntHex = 0, cntExp = 0, cntCad = 0;

        for (GeneradorOperaciones.EcuacionDesglosada eq : ecuaciones) {
            int lin = eq.getLinea();
            FilaSemantica1 fila = new FilaSemantica1(lin);

            // Determinar ámbitos activos en esta línea de código
            Set<Integer> ambitosActivos = new HashSet<>();
            if (regAmbitos != null) {
                for (RegistroAmbito ra : regAmbitos) {
                    if (ra.esCreacion() && ra.getLinea() <= lin) {
                        ambitosActivos.add(ra.getIdAmbito());
                    } else if (!ra.esCreacion() && ra.getLinea() < lin) {
                        ambitosActivos.remove(ra.getIdAmbito());
                    }
                }
            }
            ambitosActivos.add(0); // Ámbito 0 global siempre activo

            Map<String, String> tiposTemporales = new HashMap<>();
            Set<String> noDeclaradasEnEq = new LinkedHashSet<>();
            String ultimoTemporalNombrado = "";

            // Verificar la variable destino de la ecuación
            String dest = eq.getVariableDestino();
            if (esIdentificador(dest) && !estaDeclarada(dest, simbolos, ambitosActivos)) {
                noDeclaradasEnEq.add(dest);
            }

            List<ErrorSintactico> errsOps = new ArrayList<>();
            ErrorSintactico errAsig = null;

            for (RegistroOperacion op : eq.getOperaciones()) {
                String operador = op.getOperador();
                String a1 = op.getArg1();
                String a2 = op.getArg2();
                String res = op.getResultado();

                if ("=".equals(operador) || ":=".equals(operador)) {
                    String tDest = resolverTipoOperando(a1, tiposTemporales, simbolos, ambitosActivos, noDeclaradasEnEq);
                    String tSrc  = resolverTipoOperando(a2, tiposTemporales, simbolos, ambitosActivos, noDeclaradasEnEq);

                    if (!esAsignacionCompatible(tDest, tSrc)) {
                        fila.incrementarErrores();
                        int codErr = 535; // Asignación incompatible en Semántica 1 (Catálogo Caleb)
                        String desc = "Incompatibilidad de tipos en sentencia de asignación: el identificador de destino no admite el tipo de la expresión evaluada";
                        String lexAsig = dest + " = " + ultimoTemporalNombrado;
                        errAsig = new ErrorSintactico(codErr, desc, lexAsig, lin, "Semántica 1");
                    }
                } else {
                    String t1 = resolverTipoOperando(a1, tiposTemporales, simbolos, ambitosActivos, noDeclaradasEnEq);
                    String t2 = resolverTipoOperando(a2, tiposTemporales, simbolos, ambitosActivos, noDeclaradasEnEq);

                    String tRes = evaluarOperacion(operador, t1, t2);
                    boolean esError = T_ERROR.equals(tRes);

                    if (esError) {
                        fila.incrementarErrores();
                        int codErr = getCodigoErrorOperador(operador);
                        String desc = generarMensajeErrorOperacion(operador, t1, t2);
                        String lexOp = a1 + " " + operador + " " + a2;
                        errsOps.add(new ErrorSintactico(codErr, desc, lexOp, lin, "Semantico"));

                        // El error produce Variant para evitar efecto cascada
                        tRes = T_VARIANT;
                    }

                    fila.incrementarTipo(tRes);

                    // Nombrar temporal según tipo y contador acumulativo
                    String nombreTemp;
                    switch (tRes) {
                        case T_BIN:     cntBin++;  nombreTemp = "TBi" + cntBin; break;
                        case T_DEC:     cntDec++;  nombreTemp = "TD" + cntDec; break;
                        case T_OCT:     cntOct++;  nombreTemp = "TO" + cntOct; break;
                        case T_HEX:     cntHex++;  nombreTemp = "TH" + cntHex; break;
                        case T_REAL:    cntReal++; nombreTemp = "TR" + cntReal; break;
                        case T_EXP:     cntExp++;  nombreTemp = "TE" + cntExp; break;
                        case T_CADENA:  cntCad++;  nombreTemp = "TC" + cntCad; break;
                        case T_BOOLEAN: cntBool++; nombreTemp = "TB" + cntBool; break;
                        case T_VARIANT: cntVar++;  nombreTemp = "TV" + cntVar; break;
                        default:        cntVar++;  nombreTemp = "TV" + cntVar; break;
                    }

                    tiposTemporales.put(res, tRes);
                    // Mapear también por el nombre amigable (ej. TB3, TR20)
                    tiposTemporales.put(nombreTemp, tRes);
                    ultimoTemporalNombrado = nombreTemp;
                }
            }

            // Al haberse evaluado de derecha a izquierda, invertimos los errores de operadores
            // para que aparezcan en el orden natural del código fuente (izquierda a derecha)
            Collections.reverse(errsOps);
            erroresSem.addAll(errsOps);
            if (errAsig != null) {
                // Actualizar lexema con el último temporal nombrado
                errAsig = new ErrorSintactico(
                    errAsig.getCodigo(),
                    errAsig.getDescripcion(),
                    dest + " = " + ultimoTemporalNombrado,
                    lin,
                    "Semantico"
                );
                erroresSem.add(errAsig);
            }

            // TVar incluye variables no declaradas presentes en la ecuación
            fila.incrementarVariant(noDeclaradasEnEq.size());

            String asigFinal = dest + " = " + ultimoTemporalNombrado;
            fila.setAsignacionFinal(asigFinal);
            filas.add(fila);
        }

        return new ResultadoSemantico1(filas, erroresSem);
    }

    private static boolean estaDeclarada(String id, List<Simbolo> simbolos, Set<Integer> ambitos) {
        if (simbolos == null || id == null) return false;
        for (Simbolo s : simbolos) {
            if (id.equals(s.getId()) && ambitos.contains(s.getAmbito())) {
                return true;
            }
        }
        return false;
    }

    private static String resolverTipoOperando(String token,
                                               Map<String, String> tiposTemporales,
                                               List<Simbolo> simbolos,
                                               Set<Integer> ambitosActivos,
                                               Set<String> noDeclaradasEnEq) {
        if (token == null || token.isEmpty()) return T_DEC;
        if (tiposTemporales != null && tiposTemporales.containsKey(token)) {
            return tiposTemporales.get(token);
        }

        // Si es una función predefinida (concat, str, chr, etc.)
        if (ValidadorSemantico3.esFuncionPredefinida(token) || "CLEAR".equalsIgnoreCase(token)) {
            String fn = token.toLowerCase();
            if (fn.equals("concat") || fn.equals("chr") || fn.equals("copy")) return T_CADENA;
            if (fn.equals("str")) return T_BOOLEAN;
            if (fn.equals("strlen")) return T_DEC;
            if (fn.equals("sqrt") || fn.equals("sqrtv") || fn.equals("sin") || fn.equals("cos") || fn.equals("tan") || fn.equals("sqr")) return T_EXP;
            if (fn.equals("clear") || fn.equals("val")) return T_VARIANT;
            return T_VARIANT;
        }

        if (esIdentificador(token)) {
            Simbolo mejor = null;
            if (simbolos != null) {
                for (Simbolo s : simbolos) {
                    if (token.equals(s.getId()) && ambitosActivos.contains(s.getAmbito())) {
                        if (mejor == null || s.getAmbito() > mejor.getAmbito()) {
                            mejor = s;
                        }
                    }
                }
            }
            if (mejor != null) {
                return normalizarTipo(mejor.getTipo());
            }
            // No declarada en el ámbito visible -> Variant
            noDeclaradasEnEq.add(token);
            return T_VARIANT;
        }

        return deducirTipoOperando(token, tiposTemporales, Collections.emptyMap());
    }

    // ── Evaluación integral por expresión (alineada con formato oficial Semántica 1) ──

    public static ResultadoSemantico1 procesarSemantica1DesdeTokens(
            List<Token> tokens,
            List<Simbolo> simbolos,
            List<RegistroAmbito> regAmbitos) {
        List<FilaSemantica1> filas = new ArrayList<>();
        List<ErrorSintactico> erroresSem = new ArrayList<>();
        if (tokens == null || tokens.isEmpty()) return new ResultadoSemantico1(filas, erroresSem);

        List<Token> tv = new ArrayList<>();
        for (Token t : tokens) {
            if (t.getToken() != -1 && t.getToken() != -2) tv.add(t);
        }

        Map<String, List<Simbolo>> mapaSim = new HashMap<>();
        if (simbolos != null) {
            for (Simbolo s : simbolos) {
                mapaSim.computeIfAbsent(s.getId(), k -> new ArrayList<>()).add(s);
            }
        }
        Map<Integer, Integer> ambPorLinea = construirMapaAmbitoPorLinea(regAmbitos);

        int n = tv.size();
        int i = 0;
        int nivelLlaves = 0;
        while (i < n) {
            Token t = tv.get(i);
            String lx = t.getLexema();
            String lxl = lx.toLowerCase();
            int lin = t.getLinea();
            int amb = ambPorLinea.getOrDefault(lin, 0);

            if (lx.equals("{")) {
                nivelLlaves++;
                i++;
                continue;
            }
            if (lx.equals("}")) {
                if (nivelLlaves > 0) nivelLlaves--;
                i++;
                continue;
            }
            if (lx.equals(";") || lx.equals(",")
                    || lxl.equals("break") || lxl.equals("default") || lxl.equals("else")
                    || lxl.equals("do") || lxl.equals("inicio") || lxl.equals("fin")) {
                i++;
                continue;
            }
            // Declaración de constante top-level (fuera de bloques): ej. #DLIM = 5;
            if (nivelLlaves == 0 && ValidadorSemantico2.esIdentificadorToken(t)
                    && i + 1 < n && tv.get(i + 1).getLexema().equals("=")) {
                while (i < n && !tv.get(i).getLexema().equals(";")) i++;
                if (i < n) i++;
                continue;
            }
            if (lxl.equals("var") || lxl.equals("reg")) {
                i++;
                while (i < n && !tv.get(i).getLexema().equals(";") && !tv.get(i).getLexema().equals("{")) i++;
                if (i < n && tv.get(i).getLexema().equals("{")) {
                    int niv = 1; i++;
                    while (i < n && niv > 0) {
                        if (tv.get(i).getLexema().equals("{")) niv++;
                        else if (tv.get(i).getLexema().equals("}")) niv--;
                        i++;
                    }
                } else if (i < n) i++;
                continue;
            }
            if (lxl.equals("def")) {
                i++;
                if (i < n) i++; // nombre
                if (i < n && tv.get(i).getLexema().equals("(")) {
                    int niv = 1; i++;
                    while (i < n && niv > 0) {
                        if (tv.get(i).getLexema().equals("(")) niv++;
                        else if (tv.get(i).getLexema().equals(")")) niv--;
                        i++;
                    }
                }
                continue;
            }
            if (lxl.equals("main")) {
                i++;
                if (i < n && tv.get(i).getLexema().equals("(")) {
                    int niv = 1; i++;
                    while (i < n && niv > 0) {
                        if (tv.get(i).getLexema().equals("(")) niv++;
                        else if (tv.get(i).getLexema().equals(")")) niv--;
                        i++;
                    }
                }
                continue;
            }
            if (lxl.equals("if") || lxl.equals("elseif") || lxl.equals("while") || lxl.equals("switch")) {
                i++;
                if (i < n && tv.get(i).getLexema().equals("(")) {
                    List<Token> cond = new ArrayList<>();
                    int niv = 1; i++;
                    while (i < n && niv > 0) {
                        Token tk = tv.get(i);
                        if (tk.getLexema().equals("(")) niv++;
                        else if (tk.getLexema().equals(")")) niv--;
                        if (niv > 0) cond.add(tk);
                        i++;
                    }
                    evaluarExprSem1(cond, null, null, lin, amb, mapaSim, filas, erroresSem);
                }
                continue;
            }
            if (lxl.equals("case")) {
                i++;
                List<Token> expCase = new ArrayList<>();
                while (i < n && !tv.get(i).getLexema().equals(":")) {
                    expCase.add(tv.get(i));
                    i++;
                }
                if (i < n && tv.get(i).getLexema().equals(":")) i++;
                evaluarExprSem1(expCase, null, null, lin, amb, mapaSim, filas, erroresSem);
                continue;
            }
            if (lxl.equals("for")) {
                i++;
                if (i < n && tv.get(i).getLexema().equals("(")) {
                    List<Token> hdr = new ArrayList<>();
                    int niv = 1; i++;
                    while (i < n && niv > 0) {
                        Token tk = tv.get(i);
                        if (tk.getLexema().equals("(")) niv++;
                        else if (tk.getLexema().equals(")")) niv--;
                        if (niv > 0) hdr.add(tk);
                        i++;
                    }
                    int idxDosPuntos = -1;
                    int np = 0, nc = 0;
                    for (int k = 0; k < hdr.size(); k++) {
                        String s = hdr.get(k).getLexema();
                        if (s.equals("(")) np++; else if (s.equals(")")) np--;
                        else if (s.equals("[")) nc++; else if (s.equals("]")) nc--;
                        else if (np == 0 && nc == 0 && s.equals(":")) { idxDosPuntos = k; break; }
                    }
                    if (idxDosPuntos != -1) {
                        List<Token> col = hdr.subList(idxDosPuntos + 1, hdr.size());
                        evaluarExprSem1(col, null, null, lin, amb, mapaSim, filas, erroresSem);
                    } else {
                        List<List<Token>> partes = new ArrayList<>();
                        List<Token> cur = new ArrayList<>();
                        np = 0; nc = 0;
                        for (Token tk : hdr) {
                            String s = tk.getLexema();
                            if (s.equals("(")) np++; else if (s.equals(")")) np--;
                            else if (s.equals("[")) nc++; else if (s.equals("]")) nc--;
                            if (np == 0 && nc == 0 && s.equals(";")) {
                                partes.add(cur); cur = new ArrayList<>();
                            } else cur.add(tk);
                        }
                        partes.add(cur);
                        if (partes.size() >= 1) procesarInitForSem1(partes.get(0), lin, amb, mapaSim, filas, erroresSem);
                        if (partes.size() >= 2 && !partes.get(1).isEmpty()) evaluarExprSem1(partes.get(1), null, null, lin, amb, mapaSim, filas, erroresSem);
                        if (partes.size() >= 3 && !partes.get(2).isEmpty()) {
                            List<Token> pInc = partes.get(2);
                            boolean soloUnario = (pInc.size() <= 2 && pInc.stream().anyMatch(x -> "++".equals(x.getLexema()) || "--".equals(x.getLexema())));
                            if (!soloUnario) evaluarExprSem1(pInc, null, null, lin, amb, mapaSim, filas, erroresSem);
                        }
                    }
                }
                continue;
            }
            if (lxl.equals("return")) {
                i++;
                List<Token> expRet = recolectarExprHastaFin(tv, i);
                i += expRet.size();
                if (!expRet.isEmpty()) evaluarExprSem1(expRet, null, null, lin, amb, mapaSim, filas, erroresSem);
                continue;
            }
            if (lxl.equals("clear")) {
                i++;
                continue;
            }
            if (lx.equals("!") || lx.equals("~")) {
                i++;
                List<Token> expUn = recolectarExprHastaFin(tv, i);
                i += expUn.size();
                if (!expUn.isEmpty()) evaluarExprSem1(expUn, null, null, lin, amb, mapaSim, filas, erroresSem);
                continue;
            }
            // Acceso a arreglo con posible asignación: arr[...][...] opAsig rhs
            if (ValidadorSemantico2.esIdentificadorToken(t) && i + 1 < n && tv.get(i + 1).getLexema().equals("[")) {
                String idArr = lx;
                int j = i + 1;
                List<List<Token>> idxs = new ArrayList<>();
                while (j < n && tv.get(j).getLexema().equals("[")) {
                    int niv = 1, np = 0; j++;
                    List<Token> cur = new ArrayList<>();
                    while (j < n && niv > 0) {
                        Token tk = tv.get(j);
                        String s = tk.getLexema();
                        if (s.equals("(")) np++; else if (s.equals(")")) np--;
                        else if (s.equals("[")) niv++; else if (s.equals("]")) niv--;
                        if (niv == 1 && np == 0 && s.equals(",")) {
                            idxs.add(cur); cur = new ArrayList<>(); j++; continue;
                        }
                        if (niv > 0) cur.add(tk);
                        j++;
                    }
                    if (!cur.isEmpty()) idxs.add(cur);
                }
                // Fila para la referencia del arreglo + recursión de sus índices
                filas.add(new FilaSemantica1(lin));
                for (List<Token> idxExpr : idxs) {
                    evaluarExprSem1(idxExpr, null, null, lin, amb, mapaSim, filas, erroresSem);
                }
                if (j < n && GeneradorPrefijo.esOperadorAsignacion(tv.get(j).getLexema())) {
                    String opAsig = tv.get(j).getLexema();
                    j++;
                    List<Token> rhs = recolectarExprHastaFin(tv, j);
                    j += rhs.size();
                    evaluarExprSem1(rhs, idArr, opAsig, lin, amb, mapaSim, filas, erroresSem);
                }
                i = j;
                continue;
            }
            // Asignación escalar: id opAsig rhs
            if (ValidadorSemantico2.esIdentificadorToken(t) && i + 1 < n
                    && GeneradorPrefijo.esOperadorAsignacion(tv.get(i + 1).getLexema())) {
                String idDest = lx;
                String opAsig = tv.get(i + 1).getLexema();
                int j = i + 2;
                List<Token> rhs = recolectarExprHastaFin(tv, j);
                j += rhs.size();
                evaluarExprSem1(rhs, idDest, opAsig, lin, amb, mapaSim, filas, erroresSem);
                i = j;
                continue;
            }
            // Llamada standalone a función/procedimiento: f(a1, a2, ...)
            if ((ValidadorSemantico2.esIdentificadorToken(t) || ValidadorSemantico3.esFuncionPredefinida(lx))
                    && i + 1 < n && tv.get(i + 1).getLexema().equals("(")) {
                int j = i + 1;
                List<List<Token>> args = extraerArgsParentesis(tv, j);
                int niv = 1; j++;
                while (j < n && niv > 0) {
                    if (tv.get(j).getLexema().equals("(")) niv++;
                    else if (tv.get(j).getLexema().equals(")")) niv--;
                    j++;
                }
                for (List<Token> a : args) {
                    evaluarExprSem1(a, null, null, lin, amb, mapaSim, filas, erroresSem);
                }
                i = j;
                continue;
            }
            i++;
        }

        return new ResultadoSemantico1(filas, erroresSem);
    }

    private static Map<Integer, Integer> construirMapaAmbitoPorLinea(List<RegistroAmbito> regAmbitos) {
        Map<Integer, Integer> map = new HashMap<>();
        if (regAmbitos == null || regAmbitos.isEmpty()) return map;
        Deque<Integer> pila = new ArrayDeque<>();
        pila.push(0);
        int maxLin = 0;
        for (RegistroAmbito r : regAmbitos) if (r.getLinea() > maxLin) maxLin = r.getLinea();
        int idx = 0;
        for (int ln = 1; ln <= maxLin; ln++) {
            while (idx < regAmbitos.size() && regAmbitos.get(idx).getLinea() == ln) {
                RegistroAmbito r = regAmbitos.get(idx++);
                if (r.esCreacion()) pila.push(r.getIdAmbito());
                else if (pila.size() > 1) pila.pop();
            }
            map.put(ln, pila.peek());
        }
        return map;
    }

    private static List<Token> recolectarExprHastaFin(List<Token> tv, int start) {
        List<Token> res = new ArrayList<>();
        int n = tv.size();
        int j = start, np = 0, nc = 0;
        while (j < n) {
            Token tk = tv.get(j);
            String s = tk.getLexema();
            if (s.equals("(")) np++;
            else if (s.equals(")")) np--;
            else if (s.equals("[")) nc++;
            else if (s.equals("]")) nc--;
            if (np < 0 || nc < 0) break;
            if (np == 0 && nc == 0 && (s.equals(";") || s.equals(",") || s.equals("}")
                    || s.equalsIgnoreCase("break") || s.equalsIgnoreCase("case")
                    || s.equalsIgnoreCase("default") || s.equalsIgnoreCase("else")
                    || s.equalsIgnoreCase("elseif") || s.equalsIgnoreCase("while"))) {
                break;
            }
            res.add(tk);
            j++;
        }
        return res;
    }

    private static List<List<Token>> extraerArgsParentesis(List<Token> tv, int idxAbre) {
        List<List<Token>> args = new ArrayList<>();
        int n = tv.size();
        int j = idxAbre + 1, niv = 1, nc = 0;
        List<Token> cur = new ArrayList<>();
        while (j < n && niv > 0) {
            Token tk = tv.get(j);
            String s = tk.getLexema();
            if (s.equals("(")) niv++;
            else if (s.equals(")")) niv--;
            else if (s.equals("[")) nc++;
            else if (s.equals("]")) nc--;
            if (niv == 1 && nc == 0 && s.equals(",")) {
                args.add(cur); cur = new ArrayList<>(); j++; continue;
            }
            if (niv > 0) cur.add(tk);
            j++;
        }
        if (!cur.isEmpty()) args.add(cur);
        return args;
    }

    private static void procesarInitForSem1(List<Token> init, int lin, int amb,
                                            Map<String, List<Simbolo>> mapaSim, List<FilaSemantica1> filas,
                                            List<ErrorSintactico> erroresSem) {
        // En cabecera for(init; cond; inc), no se emite fila propia por la asignación del init,
        // pero sí se evalúan los argumentos de llamadas o índices de arreglos dentro del init.
        int k = 0;
        int sz = init != null ? init.size() : 0;
        while (k < sz) {
            Token tk = init.get(k);
            String s = tk.getLexema();
            if ((ValidadorSemantico2.esIdentificadorToken(tk) || ValidadorSemantico3.esFuncionPredefinida(s))
                    && k + 1 < sz && init.get(k + 1).getLexema().equals("(")) {
                List<List<Token>> args = extraerArgsParentesis(init, k + 1);
                int j = k + 2, niv = 1;
                while (j < sz && niv > 0) {
                    if (init.get(j).getLexema().equals("(")) niv++;
                    else if (init.get(j).getLexema().equals(")")) niv--;
                    j++;
                }
                for (List<Token> a : args) {
                    evaluarExprSem1(a, null, null, lin, amb, mapaSim, filas, erroresSem);
                }
                k = j;
                continue;
            }
            if (ValidadorSemantico2.esIdentificadorToken(tk) && k + 1 < sz && init.get(k + 1).getLexema().equals("[")) {
                int j = k + 1;
                while (j < sz && init.get(j).getLexema().equals("[")) {
                    int niv = 1, np = 0; j++;
                    List<Token> cur = new ArrayList<>();
                    while (j < sz && niv > 0) {
                        Token ti = init.get(j);
                        String si = ti.getLexema();
                        if (si.equals("(")) np++; else if (si.equals(")")) np--;
                        else if (si.equals("[")) niv++; else if (si.equals("]")) niv--;
                        if (niv == 1 && np == 0 && si.equals(",")) {
                            evaluarExprSem1(cur, null, null, lin, amb, mapaSim, filas, erroresSem);
                            cur = new ArrayList<>(); j++; continue;
                        }
                        if (niv > 0) cur.add(ti);
                        j++;
                    }
                    if (!cur.isEmpty()) evaluarExprSem1(cur, null, null, lin, amb, mapaSim, filas, erroresSem);
                }
                k = j;
                continue;
            }
            k++;
        }
    }

    private static String evaluarExprSem1(List<Token> expr, String idDest, String opAsig, int lin, int amb,
                                          Map<String, List<Simbolo>> mapaSim, List<FilaSemantica1> filas,
                                          List<ErrorSintactico> erroresSem) {
        // Manejar operador ternario top-level: cond ? ramaSi : ramaNo
        if (expr != null && !expr.isEmpty()) {
            int np = 0, nc = 0, idxQ = -1;
            for (int m = 0; m < expr.size(); m++) {
                String lx = expr.get(m).getLexema();
                if (lx.equals("(")) np++; else if (lx.equals(")")) np--;
                else if (lx.equals("[")) nc++; else if (lx.equals("]")) nc--;
                else if (np == 0 && nc == 0 && lx.equals("?")) { idxQ = m; break; }
            }
            if (idxQ > 0) {
                expr = expr.subList(0, idxQ);
            }
        }

        FilaSemantica1 fila = new FilaSemantica1(lin);
        List<List<Token>> subExprs = new ArrayList<>();
        // Flujo de tokens simplificado: cada elemento es "(" | ")" | operador binario | "TYPE:<tipo>"
        List<String> flujo = new ArrayList<>();

        int sz = expr != null ? expr.size() : 0;
        int k = 0;
        boolean esperaOperando = true;
        while (k < sz) {
            Token tk = expr.get(k);
            String s = tk.getLexema();
            if (s.equals("~") || s.equals("!") || s.equals("++") || s.equals("--")) {
                k++;
                continue;
            }
            // Plegado de signo unario + / -
            if (esperaOperando && (s.equals("+") || s.equals("-"))) {
                k++;
                continue;
            }
            if (s.equals("(")) {
                flujo.add(s);
                esperaOperando = true;
                k++;
                continue;
            }
            if (s.equals(")")) {
                flujo.add(s);
                esperaOperando = false;
                k++;
                continue;
            }
            // Llamada a función: f(...)
            if ((ValidadorSemantico2.esIdentificadorToken(tk) || ValidadorSemantico3.esFuncionPredefinida(s))
                    && k + 1 < sz && expr.get(k + 1).getLexema().equals("(")) {
                List<List<Token>> args = extraerArgsParentesis(expr, k + 1);
                int j = k + 2, niv = 1;
                while (j < sz && niv > 0) {
                    if (expr.get(j).getLexema().equals("(")) niv++;
                    else if (expr.get(j).getLexema().equals(")")) niv--;
                    j++;
                }
                String tipoRet;
                if (ValidadorSemantico3.esFuncionPredefinida(s)) {
                    tipoRet = resolverTipoRetornoPredefSem1(s, args, mapaSim, amb);
                    if (!"void".equalsIgnoreCase(tipoRet)) {
                        fila.incrementarTipo(tipoRet);
                    }
                } else {
                    tipoRet = resolverTipoIdSem1(s, mapaSim, amb);
                }
                flujo.add("TYPE:" + tipoRet);
                subExprs.addAll(args);
                esperaOperando = false;
                k = j;
                continue;
            }
            // Acceso a arreglo: arr[...]
            if (ValidadorSemantico2.esIdentificadorToken(tk) && k + 1 < sz && expr.get(k + 1).getLexema().equals("[")) {
                int j = k + 1;
                while (j < sz && expr.get(j).getLexema().equals("[")) {
                    int niv = 1, np = 0; j++;
                    List<Token> cur = new ArrayList<>();
                    while (j < sz && niv > 0) {
                        Token ti = expr.get(j);
                        String si = ti.getLexema();
                        if (si.equals("(")) np++; else if (si.equals(")")) np--;
                        else if (si.equals("[")) niv++; else if (si.equals("]")) niv--;
                        if (niv == 1 && np == 0 && si.equals(",")) {
                            subExprs.add(cur); cur = new ArrayList<>(); j++; continue;
                        }
                        if (niv > 0) cur.add(ti);
                        j++;
                    }
                    if (!cur.isEmpty()) subExprs.add(cur);
                }
                flujo.add("TYPE:" + resolverTipoIdSem1(s, mapaSim, amb));
                esperaOperando = false;
                k = j;
                continue;
            }
            // Operador binario
            if (esOperadorBinarioSem1(s)) {
                flujo.add(s);
                esperaOperando = true;
                k++;
                continue;
            }
            // Operando simple
            flujo.add("TYPE:" + resolverTipoTokenSem1(tk, mapaSim, amb));
            esperaOperando = false;
            k++;
        }

        // Evaluar operadores binarios respetando precedencia y paréntesis (Shunting-Yard)
        String tipoFinal = evaluarFlujoConPrecedencia(flujo, fila, erroresSem, lin);

        if (idDest != null) {
            String tipoDest = resolverTipoIdSem1(idDest, mapaSim, amb);
            String tipoAsignado = tipoFinal;
            if (opAsig != null && !opAsig.equals("=") && !opAsig.equals(":=")) {
                String opBase = opAsig.replace("=", "").trim();
                String tComp = evaluarOperacion(opBase, tipoDest, tipoFinal);
                if (T_ERROR.equals(tComp)) {
                    fila.incrementarErrores();
                    if (erroresSem != null) {
                        erroresSem.add(new ErrorSintactico(getCodigoErrorOperador(opBase),
                                generarMensajeErrorOperacion(opBase, tipoDest, tipoFinal), opAsig, lin));
                    }
                    tipoAsignado = T_VARIANT;
                } else {
                    tipoAsignado = tComp;
                }
            }
            if (!esAsignacionCompatible(tipoDest, tipoAsignado)) {
                fila.incrementarErrores();
                if (erroresSem != null) {
                    erroresSem.add(new ErrorSintactico(535,
                            "Asignación incompatible en '" + idDest + "': no se puede asignar "
                            + getNombreTipoEspanol(tipoAsignado) + " a " + getNombreTipoEspanol(tipoDest),
                            idDest, lin));
                }
            }

            String rhsLabel;
            List<Token> exprLimpia = expr;
            if (exprLimpia != null) {
                int lo = 0, hi = exprLimpia.size();
                boolean cambio = true;
                while (cambio && lo < hi) {
                    cambio = false;
                    if (exprLimpia.get(lo).getLexema().equals("~")) {
                        lo++;
                        cambio = true;
                    } else if (hi - lo >= 2 && exprLimpia.get(lo).getLexema().equals("(") && exprLimpia.get(hi - 1).getLexema().equals(")")) {
                        int niv = 0;
                        boolean envuelve = true;
                        for (int kk = lo; kk < hi - 1; kk++) {
                            String lx = exprLimpia.get(kk).getLexema();
                            if (lx.equals("(")) niv++;
                            else if (lx.equals(")")) {
                                niv--;
                                if (niv == 0) { envuelve = false; break; }
                            }
                        }
                        if (envuelve) { lo++; hi--; cambio = true; }
                    }
                }
                exprLimpia = exprLimpia.subList(lo, hi);
            }
            if (exprLimpia != null && exprLimpia.size() == 1 && esLiteralConstanteSem1(exprLimpia.get(0))) {
                rhsLabel = exprLimpia.get(0).getLexema();
            } else if (exprLimpia != null && exprLimpia.size() == 2
                    && (exprLimpia.get(0).getLexema().equals("-") || exprLimpia.get(0).getLexema().equals("+"))
                    && esLiteralConstanteSem1(exprLimpia.get(1))) {
                rhsLabel = exprLimpia.get(0).getLexema() + exprLimpia.get(1).getLexema();
            } else {
                rhsLabel = "T" + normalizarNombreTipoSem1(tipoFinal);
            }
            fila.setAsignacionFinal(idDest + " -> " + rhsLabel);
        } else {
            fila.setAsignacionFinal("");
        }

        filas.add(fila);

        for (List<Token> sub : subExprs) {
            evaluarExprSem1(sub, null, null, lin, amb, mapaSim, filas, erroresSem);
        }
        return tipoFinal;
    }

    private static String evaluarFlujoConPrecedencia(List<String> flujo, FilaSemantica1 fila,
                                                     List<ErrorSintactico> erroresSem, int lin) {
        Deque<String> vals = new ArrayDeque<>();
        Deque<String> ops = new ArrayDeque<>();

        for (String item : flujo) {
            if (item.startsWith("TYPE:")) {
                vals.push(item.substring(5));
            } else if (item.equals("(")) {
                ops.push(item);
            } else if (item.equals(")")) {
                while (!ops.isEmpty() && !ops.peek().equals("(")) {
                    aplicarOpSem1(ops.pop(), vals, fila, erroresSem, lin);
                }
                if (!ops.isEmpty() && ops.peek().equals("(")) ops.pop();
            } else if (esOperadorBinarioSem1(item)) {
                int pCur = GeneradorPrefijo.getPrioridad(item);
                while (!ops.isEmpty() && !ops.peek().equals("(") && GeneradorPrefijo.getPrioridad(ops.peek()) >= pCur) {
                    aplicarOpSem1(ops.pop(), vals, fila, erroresSem, lin);
                }
                ops.push(item);
            }
        }
        while (!ops.isEmpty()) {
            String op = ops.pop();
            if (!op.equals("(") && !op.equals(")")) {
                aplicarOpSem1(op, vals, fila, erroresSem, lin);
            }
        }
        return vals.isEmpty() ? T_DEC : vals.peek();
    }

    private static void aplicarOpSem1(String op, Deque<String> vals, FilaSemantica1 fila,
                                      List<ErrorSintactico> erroresSem, int lin) {
        if (vals.size() < 2) return;
        String t2 = vals.pop();
        String t1 = vals.pop();
        String tRes = evaluarOperacion(op, t1, t2);
        if (T_ERROR.equals(tRes)) {
            if (fila != null) fila.incrementarErrores();
            if (erroresSem != null) {
                erroresSem.add(new ErrorSintactico(getCodigoErrorOperador(op),
                        generarMensajeErrorOperacion(op, t1, t2), op, lin));
            }
            tRes = T_VARIANT;
        }
        if (fila != null) fila.incrementarTipo(tRes);
        vals.push(tRes);
    }

    private static String inferirTipoExprSoloSem1(List<Token> expr, Map<String, List<Simbolo>> mapaSim, int amb) {
        if (expr == null || expr.isEmpty()) return T_DEC;
        List<String> flujo = new ArrayList<>();
        int sz = expr.size();
        int k = 0;
        boolean esperaOperando = true;
        while (k < sz) {
            Token tk = expr.get(k);
            String s = tk.getLexema();
            if (s.equals("~") || s.equals("!") || s.equals("++") || s.equals("--")) {
                k++; continue;
            }
            if (esperaOperando && (s.equals("+") || s.equals("-"))) {
                k++; continue;
            }
            if (s.equals("(")) {
                flujo.add(s); esperaOperando = true; k++; continue;
            }
            if (s.equals(")")) {
                flujo.add(s); esperaOperando = false; k++; continue;
            }
            if ((ValidadorSemantico2.esIdentificadorToken(tk) || ValidadorSemantico3.esFuncionPredefinida(s))
                    && k + 1 < sz && expr.get(k + 1).getLexema().equals("(")) {
                List<List<Token>> args = extraerArgsParentesis(expr, k + 1);
                int j = k + 2, niv = 1;
                while (j < sz && niv > 0) {
                    if (expr.get(j).getLexema().equals("(")) niv++;
                    else if (expr.get(j).getLexema().equals(")")) niv--;
                    j++;
                }
                String tipoRet = ValidadorSemantico3.esFuncionPredefinida(s)
                        ? resolverTipoRetornoPredefSem1(s, args, mapaSim, amb)
                        : resolverTipoIdSem1(s, mapaSim, amb);
                flujo.add("TYPE:" + tipoRet);
                esperaOperando = false;
                k = j; continue;
            }
            if (ValidadorSemantico2.esIdentificadorToken(tk) && k + 1 < sz && expr.get(k + 1).getLexema().equals("[")) {
                int j = k + 1;
                while (j < sz && expr.get(j).getLexema().equals("[")) {
                    int niv = 1; j++;
                    while (j < sz && niv > 0) {
                        if (expr.get(j).getLexema().equals("[")) niv++;
                        else if (expr.get(j).getLexema().equals("]")) niv--;
                        j++;
                    }
                }
                flujo.add("TYPE:" + resolverTipoIdSem1(s, mapaSim, amb));
                esperaOperando = false;
                k = j; continue;
            }
            if (esOperadorBinarioSem1(s)) {
                flujo.add(s); esperaOperando = true; k++; continue;
            }
            flujo.add("TYPE:" + resolverTipoTokenSem1(tk, mapaSim, amb));
            esperaOperando = false;
            k++;
        }
        return evaluarFlujoConPrecedencia(flujo, null, null, 0);
    }

    private static boolean esOperadorBinarioSem1(String s) {
        switch (s) {
            case "+": case "-": case "*": case "/": case "%": case "^": case "**": case "//": case "#":
            case "<<": case ">>": case ">>>":
            case "<": case "<=": case ">": case ">=": case "==": case "!=": case "<>": case "===": case "!==":
            case "&&": case "||": case "&": case "|":
                return true;
            default:
                return false;
        }
    }

    private static boolean esLiteralConstanteSem1(Token t) {
        int tok = t.getToken();
        if (tok == -5 || tok == -6 || tok == -7 || tok == -8 || tok == -9
                || tok == -11 || tok == -12 || tok == -13 || tok == -14
                || tok == -90 || tok == -91) {
            return true;
        }
        String s = t.getLexema();
        return s.matches("^-?[0-9]+(\\.[0-9]+)?$") || s.equalsIgnoreCase("true") || s.equalsIgnoreCase("false")
                || (s.startsWith("\"") && s.endsWith("\""));
    }

    private static String normalizarNombreTipoSem1(String t) {
        if (t == null) return "Dec";
        switch (normalizarTipo(t)) {
            case T_BIN:     return "Bin";
            case T_DEC:     return "Dec";
            case T_OCT:     return "Oct";
            case T_HEX:     return "Hex";
            case T_REAL:    return "Real";
            case T_EXP:     return "exp";
            case T_CADENA:  return "Cadena";
            case T_BOOLEAN: return "Boolean";
            default:        return "Variant";
        }
    }

    private static String resolverTipoIdSem1(String id, Map<String, List<Simbolo>> mapaSim, int amb) {
        if (id == null || id.isEmpty()) return T_DEC;
        if (mapaSim != null && !mapaSim.isEmpty()) {
            List<Simbolo> ls = mapaSim.get(id);
            if (ls == null || ls.isEmpty()) {
                return T_VARIANT; // Identificador no declarado -> TVariant
            }
            // Preferir coincidencia exacta de ámbito o el más cercano <= amb
            Simbolo mejor = ls.get(0);
            for (Simbolo s : ls) {
                if (s.getAmbito() == amb) { mejor = s; break; }
                if (s.getAmbito() <= amb && s.getAmbito() >= mejor.getAmbito()) mejor = s;
            }
            if ("proc".equalsIgnoreCase(mejor.getClase()) || "prod".equalsIgnoreCase(mejor.getClase())) {
                return "void";
            }
            return normalizarTipo(mejor.getTipo());
        }
        if (id.startsWith("#B") || id.startsWith("#b")) return T_BIN;
        if (id.startsWith("#D") || id.startsWith("#d")) return T_DEC;
        if (id.startsWith("#O") || id.startsWith("#o")) return T_OCT;
        if (id.startsWith("#X") || id.startsWith("#x")) return T_HEX;
        if (id.startsWith("$")) return T_REAL;
        if (id.startsWith("¿") || id.startsWith("\u00bf")) return T_EXP;
        if (id.startsWith("@")) return T_CADENA;
        if (id.startsWith("¡") || id.startsWith("\u00a1")) return T_BOOLEAN;
        return T_DEC;
    }

    private static String resolverTipoTokenSem1(Token t, Map<String, List<Simbolo>> mapaSim, int amb) {
        int tok = t.getToken();
        if (tok == -5 || tok == -6) return T_CADENA;
        if (tok == -7) return T_BIN;
        if (tok == -8) return T_OCT;
        if (tok == -9) return T_HEX;
        if (tok == -11) return T_DEC;
        if (tok == -12) return T_REAL;
        if (tok == -13 || tok == -14) return T_EXP;
        if (tok == -90 || tok == -91) return T_BOOLEAN;
        return resolverTipoIdSem1(t.getLexema(), mapaSim, amb);
    }

    private static String resolverTipoRetornoPredefSem1(String fn, List<List<Token>> args,
                                                        Map<String, List<Simbolo>> mapaSim, int amb) {
        String s = fn.toLowerCase();
        if (s.equals("clear") || s.equals("copy") || s.equals("val")) return "void";
        if (s.equals("strlen") || s.equals("len")) return T_DEC;
        if (s.equals("chr") || s.equals("concat")) return T_CADENA;
        if (s.equals("str") || s.equals("isbool")) return T_BOOLEAN;
        if (s.equals("sqrt") || s.equals("sqrtv") || s.equals("sin") || s.equals("cos") || s.equals("tan") || s.equals("sqr")) return T_EXP;
        if (s.equals("pred") || s.equals("succ")) {
            if (args != null && !args.isEmpty() && !args.get(0).isEmpty()) {
                String t0 = inferirTipoExprSoloSem1(args.get(0), mapaSim, amb);
                if (T_EXP.equals(t0)) return T_EXP;
            }
            return T_REAL;
        }
        if (s.equals("pow")) {
            if (args != null && !args.isEmpty() && !args.get(0).isEmpty()) {
                String t0 = inferirTipoExprSoloSem1(args.get(0), mapaSim, amb);
                return T_REAL.equals(t0) ? T_EXP : t0;
            }
            return T_DEC;
        }
        if (s.equals("inc") || s.equals("dec")) {
            if (args != null && !args.isEmpty() && !args.get(0).isEmpty()) {
                return inferirTipoExprSoloSem1(args.get(0), mapaSim, amb);
            }
            return T_DEC;
        }
        return T_DEC;
    }
}
