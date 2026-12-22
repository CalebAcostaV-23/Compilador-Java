import java.io.*;
import java.util.*;

public class ValidadorSemantico3 {

    public static final Map<String, String> mapaTextoOriginal = new HashMap<>();

    public static class ContadoresTemporales {
        public int cntTexp = 0;
        public int cntTCadena = 0;
        public int cntTDec = 0;
        public int cntTBoolean = 0;
        public int cntTReal = 0;
        public int cntTBin = 0;
        public int cntTOct = 0;
        public int cntTHex = 0;
    }

    public static class DefinicionFuncion {
        public final String nombre;
        public final int cveSalida;
        public final String topePilaSalida;
        public final List<ParamDef> params;

        public DefinicionFuncion(String nombre, int cveSalida, String topePilaSalida, ParamDef... params) {
            this.nombre = nombre;
            this.cveSalida = cveSalida;
            this.topePilaSalida = topePilaSalida;
            this.params = Arrays.asList(params);
        }
    }

    public static class ParamDef {
        public final String nombreParam; // ej "sqrt_p1"
        public final int cveEntrada;     // ej 2002
        public final String topePilaEntrada; // ej "TDec/TReal/Texp/id"
        public final String descFallo;

        public ParamDef(String nombreParam, int cveEntrada, String topePilaEntrada, String descFallo) {
            this.nombreParam = nombreParam;
            this.cveEntrada = cveEntrada;
            this.topePilaEntrada = topePilaEntrada;
            this.descFallo = descFallo;
        }
    }

    private static final Map<String, DefinicionFuncion> catalogo = new LinkedHashMap<>();

    static {
        // CLEAR: entrada 2001 (Sin parámetros), salida 2011 (TVoid)
        catalogo.put("clear", new DefinicionFuncion("CLEAR", 2011, "TVoid"));

        // SQRT: p1 -> 2002, salida -> 2012 (Texp)
        catalogo.put("sqrt", new DefinicionFuncion("sqrt", 2012, "Texp",
            new ParamDef("sqrt_p1", 2002, "TDec/TReal/Texp/id", "El parámetro debe ser decimal, real o exponencial.")
        ));

        // SQRTV: p1 -> 2002, p2 -> 2004, salida -> 2012 (Texp)
        catalogo.put("sqrtv", new DefinicionFuncion("sqrtv", 2012, "Texp",
            new ParamDef("sqrtv_p1", 2002, "TDec/TReal/Texp/id", "El parámetro debe ser decimal, real o exponencial."),
            new ParamDef("sqrtv_p2", 2004, "TDec/id", "El parámetro debe ser decimal.")
        ));

        // SIN, COS, TAN, SQR: p1 -> 2002, salida -> 2012 (Texp)
        catalogo.put("sin", new DefinicionFuncion("sin", 2012, "Texp",
            new ParamDef("sin_p1", 2002, "TDec/TReal/Texp/id", "El parámetro debe ser decimal, real o exponencial.")
        ));
        catalogo.put("cos", new DefinicionFuncion("cos", 2012, "Texp",
            new ParamDef("cos_p1", 2002, "TDec/TReal/Texp/id", "El parámetro debe ser decimal, real o exponencial.")
        ));
        catalogo.put("tan", new DefinicionFuncion("tan", 2012, "Texp",
            new ParamDef("tan_p1", 2002, "TDec/TReal/Texp/id", "El parámetro debe ser decimal, real o exponencial.")
        ));
        catalogo.put("sqr", new DefinicionFuncion("sqr", 2012, "Texp",
            new ParamDef("sqr_p1", 2002, "TDec/TReal/Texp/id", "El parámetro debe ser decimal, real o exponencial.")
        ));

        // POW: p1 -> 2003, p2 -> 2004, salida -> 2013 (TDec/TBin/Texp)
        catalogo.put("pow", new DefinicionFuncion("pow", 2013, "TDec",
            new ParamDef("pow_p1", 2003, "TBin/TDec/TOct/THex/TReal/Texp/id", "El parámetro debe ser numérico."),
            new ParamDef("pow_p2", 2004, "TDec/id", "El parámetro debe ser decimal.")
        ));

        // STRLEN: p1 -> 2005, salida -> 2014 (TDec)
        catalogo.put("strlen", new DefinicionFuncion("strlen", 2014, "TDec",
            new ParamDef("strlen_p1", 2005, "TCadena/id", "El parámetro debe ser cadena.")
        ));

        // CONCAT: p1 -> 2005, p2 -> 2005, salida -> 2015 (TCadena)
        catalogo.put("concat", new DefinicionFuncion("concat", 2015, "TCadena",
            new ParamDef("concat_p1", 2005, "TCadena/id", "El parámetro debe ser cadena."),
            new ParamDef("concat_p2", 2005, "TCadena/id", "El parámetro debe ser cadena.")
        ));

        // COPY: p1 -> 2006, p2 -> 2005, salida -> 2011 (TVoid)
        catalogo.put("copy", new DefinicionFuncion("copy", 2011, "TVoid",
            new ParamDef("copy_p1", 2006, "id TCadena", "El parámetro debe ser un id de tipo cadena (variable, constante o arreglo con índice)."),
            new ParamDef("copy_p2", 2005, "TCadena/id", "El parámetro debe ser cadena.")
        ));

        // VAL: p1 -> 2007, p2 -> 2007, p3 -> 2004, salida -> 2011 (TVoid)
        catalogo.put("val", new DefinicionFuncion("val", 2011, "TVoid",
            new ParamDef("val_p1", 2007, "id TBin/TDec/TOct/THex", "El parámetro debe ser un id binario, decimal, octal o hexadecimal (variable, constante o arreglo con índice)."),
            new ParamDef("val_p2", 2007, "id TBin/TDec/TOct/THex", "El parámetro debe ser un id binario, decimal, octal o hexadecimal (variable, constante o arreglo con índice)."),
            new ParamDef("val_p3", 2004, "TDec/id (2,8,10,16)", "El parámetro debe ser decimal.")
        ));

        // STR: p1 -> 2008, p2 -> 2006, salida -> 2016 (TBoolean)
        catalogo.put("str", new DefinicionFuncion("str", 2016, "TBoolean",
            new ParamDef("str_p1", 2008, "TBin/TDec/TOct/THex/TReal/Texp/TBoolean/id", "El parámetro no puede ser cadena."),
            new ParamDef("str_p2", 2006, "id TCadena", "El parámetro debe ser un id de tipo cadena (variable, constante o arreglo con índice).")
        ));

        // CHR: p1 -> 2009, salida -> 2015 (TCadena)
        catalogo.put("chr", new DefinicionFuncion("chr", 2015, "TCadena",
            new ParamDef("chr_p1", 2009, "TBin/TDec/TOct/THex/id", "El parámetro debe ser binario, decimal, octal o hexadecimal.")
        ));

        // INC, DEC: p1 -> 2009, salida -> 2018 (TDec)
        catalogo.put("inc", new DefinicionFuncion("inc", 2018, "TDec",
            new ParamDef("inc_p1", 2009, "TBin/TDec/TOct/THex/id", "El parámetro debe ser binario, decimal, octal o hexadecimal.")
        ));
        catalogo.put("dec", new DefinicionFuncion("dec", 2018, "TDec",
            new ParamDef("dec_p1", 2009, "TBin/TDec/TOct/THex/id", "El parámetro debe ser binario, decimal, octal o hexadecimal.")
        ));

        // PRED, SUCC: p1 -> 2010, salida -> 2017 (TReal/Texp)
        catalogo.put("pred", new DefinicionFuncion("pred", 2017, "TReal",
            new ParamDef("pred_p1", 2010, "TReal/Texp/id", "El parámetro debe ser real o exponencial.")
        ));
        catalogo.put("succ", new DefinicionFuncion("succ", 2017, "TReal",
            new ParamDef("succ_p1", 2010, "TReal/Texp/id", "El parámetro debe ser real o exponencial.")
        ));
    }

    public static DefinicionFuncion obtener(String nombre) {
        if (nombre == null) return null;
        return catalogo.get(nombre.trim().toLowerCase());
    }

    public static boolean esFuncionPredefinida(String nombre) {
        return obtener(nombre) != null;
    }

    /**
     * Deduce la categoría semántica (Decimal, Real, Exp, Bin, Oct, Hex, Cadena, Boolean, Void, Desconocido)
     * de una expresión que actúa como argumento.
     */
    public static String deducirTipoSem3(List<Token> argToks, Map<String, List<Simbolo>> mapaSimbolos, int amb) {
        if (argToks == null || argToks.isEmpty()) return "Desconocido";

        List<Token> top = ValidadorSemantico2.filtrarTokensTopLevel(argToks);
        if (top.isEmpty()) top = argToks;

        if (top.size() == 1) {
            Token t = top.get(0);
            String lex = t.getLexema();

            // 1. Temporales
            if (lex.startsWith("TDec")) return "Decimal";
            if (lex.startsWith("TBin")) return "Bin";
            if (lex.startsWith("TOct")) return "Oct";
            if (lex.startsWith("THex")) return "Hex";
            if (lex.startsWith("TReal")) return "Real";
            if (lex.startsWith("Texp")) return "Exp";
            if (lex.startsWith("TCadena")) return "Cadena";
            if (lex.startsWith("TBoolean")) return "Boolean";
            if (lex.equals("TVoid") || lex.equalsIgnoreCase("CLEAR")) return "Void";

            // 2. Literales
            if (lex.startsWith("\"") && lex.endsWith("\"")) return "Cadena";
            if (lex.equalsIgnoreCase("true") || lex.equalsIgnoreCase("false")) return "Boolean";
            if (lex.startsWith("Xb") || lex.startsWith("xb")) return "Bin";
            if (lex.startsWith("Xo") || lex.startsWith("xo")) return "Oct";
            if (lex.startsWith("Xl") || lex.startsWith("xl") || lex.startsWith("0x")) return "Hex";
            if (lex.length() > 1 && lex.contains("^")) return "Exp";

            // Si es número
            if (lex.matches("^[-+]?[0-9]+\\.[0-9]+([eE][-+]?[0-9]+)?$")) {
                if (lex.contains("e") || lex.contains("E")) return "Exp";
                return "Real";
            }
            if (lex.matches("^[-+]?[0-9]+$")) return "Decimal";

            // 3. Identificador / función
            return deducirTipoIdentificadorPrefijo(lex, mapaSimbolos, amb);
        }

        // Expresión compuesta (solo tokens de nivel superior):
        // 1. Relacional / Lógica -> Boolean
        for (Token tok : top) {
            String lx = tok.getLexema();
            if (lx.equals("&&") || lx.equals("||") || lx.equals("!") ||
                lx.equals("<") || lx.equals(">") || lx.equals("<=") ||
                lx.equals(">=") || lx.equals("==") || lx.equals("!=")) {
                return "Boolean";
            }
        }
        // 2. Si contiene String
        for (Token tok : top) {
            String lx = tok.getLexema();
            if (lx.startsWith("\"") || lx.startsWith("@") || lx.startsWith("TCadena")) {
                return "Cadena";
            }
        }
        // 3. Si contiene Exponencial (literal 2^3, variable ¿, temporal Texp — NO operador binario ^)
        for (Token tok : top) {
            String lx = tok.getLexema();
            if ((lx.length() > 1 && lx.contains("^")) || lx.startsWith("¿") || lx.startsWith("\u00bf") || lx.startsWith("Texp")) {
                return "Exp";
            }
        }
        // 4. Si contiene Real
        for (Token tok : top) {
            String lx = tok.getLexema();
            if (lx.contains(".") || lx.startsWith("$") || lx.startsWith("TReal")) {
                return "Real";
            }
        }
        // 5. Bin / Oct / Hex
        for (Token tok : top) {
            String lx = tok.getLexema();
            if (lx.startsWith("#B") || lx.startsWith("Xb") || lx.startsWith("xb") || lx.startsWith("TBin")) return "Bin";
            if (lx.startsWith("#O") || lx.startsWith("Xo") || lx.startsWith("xo") || lx.startsWith("TOct")) return "Oct";
            if (lx.startsWith("#X") || lx.startsWith("Xl") || lx.startsWith("xl") || lx.startsWith("THex")) return "Hex";
        }

        return "Decimal";
    }

    public static String deducirTipoIdentificadorPrefijo(String id, Map<String, List<Simbolo>> mapaSimbolos, int amb) {
        if (id == null || id.isEmpty()) return "Desconocido";

        // Prioridad por prefijo sintáctico estricto
        if (id.startsWith("#D") || id.startsWith("#d")) return "Decimal";
        if (id.startsWith("#B") || id.startsWith("#b")) return "Bin";
        if (id.startsWith("#O") || id.startsWith("#o")) return "Oct";
        if (id.startsWith("#X") || id.startsWith("#x")) return "Hex";
        if (id.startsWith("$")) return "Real";
        if (id.startsWith("¿") || id.startsWith("\u00bf")) return "Exp";
        if (id.startsWith("@")) return "Cadena";
        if (id.startsWith("¡") || id.startsWith("\u00a1")) return "Boolean";

        // Si no tiene prefijo conocido, buscar en tabla de símbolos
        Simbolo s = ValidadorSemantico2.buscarSimboloEnAmbito(id, mapaSimbolos, amb);
        if (s != null && s.getTipo() != null) {
            String tipo = s.getTipo().toLowerCase();
            if (tipo.contains("dec")) return "Decimal";
            if (tipo.contains("bin")) return "Bin";
            if (tipo.contains("oct")) return "Oct";
            if (tipo.contains("hex")) return "Hex";
            if (tipo.contains("real")) return "Real";
            if (tipo.contains("exp")) return "Exp";
            if (tipo.contains("cad")) return "Cadena";
            if (tipo.contains("bool")) return "Boolean";
        }

        return "Desconocido";
    }

    public static boolean esIdentificadorOArreglo(List<Token> argToks) {
        if (argToks == null || argToks.isEmpty()) return false;
        Token t0 = argToks.get(0);
        if (t0.getToken() == -999) return false; // Resultado de llamada a función de usuario no es lvalue
        if (argToks.size() == 1) {
            return ValidadorSemantico2.esIdentificadorToken(t0) && !t0.getLexema().startsWith("T");
        }
        if (argToks.size() >= 3 && ValidadorSemantico2.esIdentificadorToken(t0) && argToks.get(1).getLexema().equals("[")) {
            return true;
        }
        return false;
    }

    public static boolean evaluarParametro(int cveEntrada, String nombreParam, List<Token> argToks, Map<String, List<Simbolo>> mapaSimbolos, int amb) {
        if (argToks == null || argToks.isEmpty()) return false;

        String tipo = deducirTipoSem3(argToks, mapaSimbolos, amb);
        boolean esId = esIdentificadorOArreglo(argToks);
        if ("Variant".equalsIgnoreCase(tipo)) {
            if (cveEntrada == 2006 || cveEntrada == 2007) return esId;
            return true;
        }

        switch (cveEntrada) {
            case 2001:
                return true; // CLEAR

            case 2002: // TDec/TReal/Texp/id
                return "Decimal".equals(tipo) || "Real".equals(tipo) || "Exp".equals(tipo);

            case 2003: // TBin/TDec/TOct/THex/TReal/Texp/id
                return "Bin".equals(tipo) || "Decimal".equals(tipo) || "Oct".equals(tipo)
                        || "Hex".equals(tipo) || "Real".equals(tipo) || "Exp".equals(tipo);

            case 2004: // TDec/id
                if ("val_p3".equalsIgnoreCase(nombreParam)) {
                    // val_p3: TDec/id (literal constante debe ser 2,8,10,16; variables/expresiones Dec se aceptan)
                    if (esId) return "Decimal".equals(tipo);
                    if ("Decimal".equals(tipo)) {
                        String sVal = ValidadorSemantico2.construirCadenaTokens(argToks).trim();
                        if (sVal.matches("^-?[0-9]+$")) {
                            return sVal.equals("2") || sVal.equals("8") || sVal.equals("10") || sVal.equals("16");
                        }
                        return true;
                    }
                    return false;
                }
                return "Decimal".equals(tipo);

            case 2005: // TCadena/id
                return "Cadena".equals(tipo);

            case 2006: // id TCadena
                return esId && "Cadena".equals(tipo);

            case 2007: // id TBin/TDec/TOct/THex
                return esId && ("Bin".equals(tipo) || "Decimal".equals(tipo) || "Oct".equals(tipo) || "Hex".equals(tipo));

            case 2008: // TBin/TDec/TOct/THex/TReal/Texp/TBoolean/id (no cadena)
                if (tipo.equals("Void") || tipo.equals("Desconocido")) return false;
                return !"Cadena".equals(tipo);

            case 2009: // TBin/TDec/TOct/THex/id
                return "Bin".equals(tipo) || "Decimal".equals(tipo) || "Oct".equals(tipo) || "Hex".equals(tipo);

            case 2010: // TReal/Texp/id
                return "Real".equals(tipo) || "Exp".equals(tipo);

            default:
                return true;
        }
    }

    public static boolean esExpresionCompuesta(List<Token> argToks) {
        if (argToks == null || argToks.size() <= 1) return false;
        if (argToks.size() >= 3 && ValidadorSemantico2.esIdentificadorToken(argToks.get(0)) && argToks.get(1).getLexema().equals("[")) {
            return false;
        }
        for (Token t : argToks) {
            String lx = t.getLexema();
            if (lx.equals("+") || lx.equals("-") || lx.equals("*") || lx.equals("/") || lx.equals("%")
                    || lx.equals("&&") || lx.equals("||") || lx.equals("<") || lx.equals(">")
                    || lx.equals("<=") || lx.equals(">=") || lx.equals("==") || lx.equals("!=")) {
                return true;
            }
        }
        return false;
    }

    public static String generarTemporal(String tipo, ContadoresTemporales counters) {
        if ("Decimal".equalsIgnoreCase(tipo)) {
            counters.cntTDec++;
            return "TDec" + counters.cntTDec;
        } else if ("Real".equalsIgnoreCase(tipo)) {
            counters.cntTReal++;
            return "TReal" + counters.cntTReal;
        } else if ("Exp".equalsIgnoreCase(tipo)) {
            counters.cntTexp++;
            return "Texp" + counters.cntTexp;
        } else if ("Cadena".equalsIgnoreCase(tipo)) {
            counters.cntTCadena++;
            return "TCadena" + counters.cntTCadena;
        } else if ("Boolean".equalsIgnoreCase(tipo)) {
            counters.cntTBoolean++;
            return "TBoolean" + counters.cntTBoolean;
        } else if ("Bin".equalsIgnoreCase(tipo)) {
            counters.cntTBin++;
            return "TBin" + counters.cntTBin;
        } else if ("Oct".equalsIgnoreCase(tipo)) {
            counters.cntTOct++;
            return "TOct" + counters.cntTOct;
        } else if ("Hex".equalsIgnoreCase(tipo)) {
            counters.cntTHex++;
            return "THex" + counters.cntTHex;
        }
        counters.cntTDec++;
        return "TDec" + counters.cntTDec;
    }

    public static String generarTemporalSalida(String funcName, DefinicionFuncion def, String tipoP1, ContadoresTemporales counters) {
        String fn = funcName.toLowerCase();
        if (fn.equals("clear") || fn.equals("copy") || fn.equals("val")) {
            return "TVoid";
        }
        if (fn.equals("sqrt") || fn.equals("sqrtv") || fn.equals("sin") || fn.equals("cos") || fn.equals("tan") || fn.equals("sqr")) {
            counters.cntTexp++;
            return "Texp" + counters.cntTexp;
        }
        if (fn.equals("strlen")) {
            counters.cntTDec++;
            return "TDec" + counters.cntTDec;
        }
        if (fn.equals("concat") || fn.equals("chr")) {
            counters.cntTCadena++;
            return "TCadena" + counters.cntTCadena;
        }
        if (fn.equals("str")) {
            counters.cntTBoolean++;
            return "TBoolean" + counters.cntTBoolean;
        }
        if (fn.equals("inc") || fn.equals("dec")) {
            if ("Bin".equalsIgnoreCase(tipoP1)) {
                counters.cntTBin++;
                return "TBin" + counters.cntTBin;
            }
            if ("Oct".equalsIgnoreCase(tipoP1)) {
                counters.cntTOct++;
                return "TOct" + counters.cntTOct;
            }
            if ("Hex".equalsIgnoreCase(tipoP1)) {
                counters.cntTHex++;
                return "THex" + counters.cntTHex;
            }
            counters.cntTDec++;
            return "TDec" + counters.cntTDec;
        }
        if (fn.equals("pow")) {
            if ("Bin".equalsIgnoreCase(tipoP1)) {
                counters.cntTBin++;
                return "TBin" + counters.cntTBin;
            }
            if ("Oct".equalsIgnoreCase(tipoP1)) {
                counters.cntTOct++;
                return "TOct" + counters.cntTOct;
            }
            if ("Decimal".equalsIgnoreCase(tipoP1)) {
                counters.cntTDec++;
                return "TDec" + counters.cntTDec;
            }
            if ("Hex".equalsIgnoreCase(tipoP1)) {
                counters.cntTHex++;
                return "THex" + counters.cntTHex;
            }
            counters.cntTexp++;
            return "Texp" + counters.cntTexp;
        }
        if (fn.equals("pred") || fn.equals("succ")) {
            if ("Real".equalsIgnoreCase(tipoP1)) {
                counters.cntTReal++;
                return "TReal" + counters.cntTReal;
            }
            counters.cntTexp++;
            return "Texp" + counters.cntTexp;
        }

        counters.cntTexp++;
        return "Texp" + counters.cntTexp;
    }

    public static String obtenerTopePilaSalida(String funcName, String tipoP1) {
        String fn = funcName.toLowerCase();
        if (fn.equals("clear") || fn.equals("copy") || fn.equals("val")) return "TVoid";
        if (fn.equals("sqrt") || fn.equals("sqrtv") || fn.equals("sin") || fn.equals("cos") || fn.equals("tan") || fn.equals("sqr")) return "Texp";
        if (fn.equals("strlen")) return "TDec";
        if (fn.equals("concat") || fn.equals("chr")) return "TCadena";
        if (fn.equals("str")) return "TBoolean";
        if (fn.equals("inc") || fn.equals("dec")) {
            if ("Bin".equalsIgnoreCase(tipoP1)) return "TBin";
            if ("Oct".equalsIgnoreCase(tipoP1)) return "TOct";
            if ("Hex".equalsIgnoreCase(tipoP1)) return "THex";
            return "TDec";
        }
        if (fn.equals("pow")) {
            if ("Bin".equalsIgnoreCase(tipoP1)) return "TBin";
            if ("Oct".equalsIgnoreCase(tipoP1)) return "TOct";
            if ("Decimal".equalsIgnoreCase(tipoP1)) return "TDec";
            if ("Hex".equalsIgnoreCase(tipoP1)) return "THex";
            return "Texp";
        }
        if (fn.equals("pred") || fn.equals("succ")) {
            if ("Real".equalsIgnoreCase(tipoP1)) return "TReal";
            return "Texp";
        }
        return "Texp";
    }

    /**
     * Procesa una lista de tokens de expresión, resolviendo llamadas predefinidas
     * desde adentro hacia afuera y registrando sus reglas en Semántica 2-Base.
     */
    public static List<Token> procesarExpresionPredefinidas(
            List<Token> tokensExp,
            int lin,
            int amb,
            List<RegistroSemantica2> registros,
            Map<String, List<Simbolo>> mapaSimbolos,
            List<Simbolo> simbolos,
            int[] cntUndeclared,
            ContadoresTemporales counters,
            List<ErrorSintactico> erroresGlobales) {

        if (tokensExp == null || tokensExp.isEmpty()) return tokensExp;

        List<Token> resultado = new ArrayList<>(tokensExp);
        boolean huboCambios = true;

        while (huboCambios) {
            huboCambios = false;
            int n = resultado.size();

            // Buscar la llamada predefinida más interna
            int posLlamada = -1;
            int posFinLlamada = -1;
            String nomFunEncontrada = null;
            DefinicionFuncion defEncontrada = null;

            for (int i = 0; i < n; i++) {
                Token t = resultado.get(i);
                String lx = t.getLexema();

                // Caso especial: CLEAR standalone (sin paréntesis)
                if (lx.equalsIgnoreCase("CLEAR")) {
                    nomFunEncontrada = "CLEAR";
                    defEncontrada = catalogo.get("clear");
                    posLlamada = i;
                    if (i + 1 < n && resultado.get(i + 1).getLexema().equals("(")) {
                        int j = i + 2;
                        while (j < n && !resultado.get(j).getLexema().equals(")")) j++;
                        posFinLlamada = (j < n) ? j : i;
                    } else {
                        posFinLlamada = i;
                    }
                    break;
                }

                DefinicionFuncion def = obtener(lx);
                if (def != null && i + 1 < n && resultado.get(i + 1).getLexema().equals("(")) {
                    // Verificar si dentro de los argumentos hay otra llamada más interna
                    int parNivel = 1;
                    int j = i + 2;
                    boolean contieneLlamadaInterna = false;

                    while (j < n && parNivel > 0) {
                        Token tj = resultado.get(j);
                        if (tj.getLexema().equals("(")) parNivel++;
                        else if (tj.getLexema().equals(")")) parNivel--;

                        if (parNivel > 0) {
                            if (tj.getLexema().equalsIgnoreCase("CLEAR") ||
                               (obtener(tj.getLexema()) != null && j + 1 < n && resultado.get(j + 1).getLexema().equals("("))) {
                                contieneLlamadaInterna = true;
                                break;
                            }
                        }
                        j++;
                    }

                    if (!contieneLlamadaInterna) {
                        // Encontramos una llamada que NO contiene otras llamadas internas
                        nomFunEncontrada = lx;
                        defEncontrada = def;
                        posLlamada = i;
                        int k = i + 2;
                        parNivel = 1;
                        while (k < n && parNivel > 0) {
                            if (resultado.get(k).getLexema().equals("(")) parNivel++;
                            else if (resultado.get(k).getLexema().equals(")")) parNivel--;
                            k++;
                        }
                        posFinLlamada = k - 1;
                        break;
                    }
                }
            }

            if (posLlamada != -1 && defEncontrada != null) {
                // Extraer argumentos
                List<List<Token>> listaArgs = new ArrayList<>();
                if (!nomFunEncontrada.equalsIgnoreCase("CLEAR")) {
                    List<Token> argActual = new ArrayList<>();
                    int nivel = 0;
                    for (int idx = posLlamada + 2; idx < posFinLlamada; idx++) {
                        Token tk = resultado.get(idx);
                        if (tk.getLexema().equals("(") || tk.getLexema().equals("[")) nivel++;
                        else if (tk.getLexema().equals(")") || tk.getLexema().equals("]")) nivel--;

                        if (nivel == 0 && tk.getLexema().equals(",")) {
                            listaArgs.add(new ArrayList<>(argActual));
                            argActual.clear();
                            continue;
                        }
                        argActual.add(tk);
                    }
                    if (!argActual.isEmpty()) {
                        listaArgs.add(argActual);
                    }
                }

                // 1. Auditar variables dentro de los argumentos con Regla 10 (1100)
                for (List<Token> argToks : listaArgs) {
                    for (Token tokArg : argToks) {
                        if (tokArg.getToken() != -999 && ValidadorSemantico2.esIdentificadorToken(tokArg)) {
                            ValidadorSemantico2.emitirRegla10(registros, tokArg.getLinea(), tokArg.getLexema(), mapaSimbolos, amb, cntUndeclared);
                        }
                    }
                }

                // 2. Evaluar entradas (2001 - 2010)
                int linLlamada = resultado.get(posLlamada).getLinea();
                String tipoP1 = "Desconocido";

                if (nomFunEncontrada.equalsIgnoreCase("CLEAR")) {
                    // CLEAR: Regla 2001
                    registros.add(new RegistroSemantica2(linLlamada, 2001, "CLEAR", "Sin parámetros", null, "Acept", "-", amb));
                } else {
                    int numEsperados = defEncontrada.params.size();
                    int cantArgs = listaArgs.size();

                    for (int k = 0; k < numEsperados; k++) {
                        ParamDef pdef = defEncontrada.params.get(k);
                        if (k < cantArgs) {
                            List<Token> argToks = listaArgs.get(k);
                            String strOriginal = ValidadorSemantico2.construirCadenaTokens(argToks);
                            if (esExpresionCompuesta(argToks)) {
                                String tipoComp = deducirTipoSem3(argToks, mapaSimbolos, amb);
                                String tempComp = generarTemporal(tipoComp, counters);
                                mapaTextoOriginal.put(tempComp, strOriginal);
                                argToks = Collections.singletonList(new Token(3, tempComp, linLlamada));
                                listaArgs.set(k, argToks);
                            }
                            String strArg = ValidadorSemantico2.construirCadenaTokens(argToks);
                            boolean aceptado = evaluarParametro(pdef.cveEntrada, pdef.nombreParam, argToks, mapaSimbolos, amb);

                            if (k == 0) {
                                tipoP1 = deducirTipoSem3(argToks, mapaSimbolos, amb);
                                if (("pred".equalsIgnoreCase(nomFunEncontrada) || "succ".equalsIgnoreCase(nomFunEncontrada)) && "Real".equalsIgnoreCase(tipoP1)) {
                                    if (argToks.size() == 1 && ValidadorSemantico2.esIdentificadorUsuario(argToks.get(0).getLexema())) {
                                        if (ValidadorSemantico2.buscarSimboloEnAmbito(argToks.get(0).getLexema(), mapaSimbolos, amb) == null) {
                                            tipoP1 = "Exp";
                                        }
                                    }
                                }
                            }

                            String situacion = aceptado ? "Acept" : "ERROR";
                            String descRegla = "Regla " + pdef.cveEntrada + " " + pdef.nombreParam + " FALLIDA: " + pdef.descFallo;
                            RegistroSemantica2 regEntrada = new RegistroSemantica2(linLlamada, pdef.cveEntrada, pdef.nombreParam, pdef.topePilaEntrada, descRegla, situacion, strArg, amb);
                            String strOrig = mapaTextoOriginal.getOrDefault(strArg, strArg);
                            if (strOrig != null) {
                                strOrig = strOrig.replace("( ", "(").replace(" )", ")").replace(" ,", ",");
                            }
                            regEntrada.setLexemaOriginal(strOrig);
                            registros.add(regEntrada);

                            if (!aceptado && erroresGlobales != null) {
                                String strErr = mapaTextoOriginal.getOrDefault(strArg, strArg);
                                erroresGlobales.add(new ErrorSintactico(pdef.cveEntrada, descRegla, strErr, linLlamada, "Semántica 3"));
                            }
                        } else {
                            // Parámetro faltante
                            String descRegla = "Regla " + pdef.cveEntrada + " " + pdef.nombreParam + " FALLIDA: " + pdef.descFallo;
                            registros.add(new RegistroSemantica2(linLlamada, pdef.cveEntrada, pdef.nombreParam, pdef.topePilaEntrada, descRegla, "ERROR", "-", amb));
                            if (erroresGlobales != null) {
                                erroresGlobales.add(new ErrorSintactico(pdef.cveEntrada, descRegla, "-", linLlamada, "Semántica 3"));
                            }
                        }
                    }
                }

                // 3. Evaluar salida (2011 - 2018)
                String tempName = generarTemporalSalida(nomFunEncontrada, defEncontrada, tipoP1, counters);
                String topeSalida = obtenerTopePilaSalida(nomFunEncontrada, tipoP1);

                // Registrar en el mapa de llamadas originales para subllamadas anidadas
                StringBuilder sbLlamada = new StringBuilder(nomFunEncontrada);
                if (!nomFunEncontrada.equalsIgnoreCase("CLEAR")) {
                    sbLlamada.append("(");
                    for (int ak = 0; ak < listaArgs.size(); ak++) {
                        if (ak > 0) sbLlamada.append(", ");
                        String strA = ValidadorSemantico2.construirCadenaTokens(listaArgs.get(ak));
                        sbLlamada.append(mapaTextoOriginal.getOrDefault(strA, strA));
                    }
                    sbLlamada.append(")");
                } else {
                    mapaTextoOriginal.put("TVoid", "CLEAR");
                }
                mapaTextoOriginal.put(tempName, sbLlamada.toString());

                registros.add(new RegistroSemantica2(linLlamada, defEncontrada.cveSalida, defEncontrada.nombre, topeSalida, null, "Acept", tempName, amb));

                // 4. Reemplazar la llamada [posLlamada .. posFinLlamada] con el temporal
                Token tokTemp = new Token(3, tempName, linLlamada); // Token tipo ID
                List<Token> nuevaLista = new ArrayList<>();
                for (int m = 0; m < posLlamada; m++) {
                    nuevaLista.add(resultado.get(m));
                }
                nuevaLista.add(tokTemp);
                for (int m = posFinLlamada + 1; m < n; m++) {
                    nuevaLista.add(resultado.get(m));
                }

                resultado = nuevaLista;
                huboCambios = true;
            }
        }

        return resultado;
    }
}
