import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;


public class ValidadorSemantico2 {

    public static List<RegistroSemantica2> procesarAvance1(
            List<Token> tokens,
            List<Simbolo> simbolos,
            List<RegistroAmbito> regAmbitos) {
        return procesarAvance1(tokens, simbolos, regAmbitos, null, null);
    }

    public static List<RegistroSemantica2> procesarAvance1(
            List<Token> tokens,
            List<Simbolo> simbolos,
            List<RegistroAmbito> regAmbitos,
            ValidadorSemantico1.ResultadoSemantico1 resSem1Externo) {
        return procesarAvance1(tokens, simbolos, regAmbitos, resSem1Externo, null);
    }

    public static List<RegistroSemantica2> procesarAvance1(
            List<Token> tokens,
            List<Simbolo> simbolos,
            List<RegistroAmbito> regAmbitos,
            ValidadorSemantico1.ResultadoSemantico1 resSem1Externo,
            List<ErrorSintactico> erroresGlobales) {

        List<RegistroSemantica2> registros = new ArrayList<>();
        if (tokens == null || tokens.isEmpty()) return registros;

        // Mapa de búsqueda rápida de símbolos por identificador
        Map<String, List<Simbolo>> mapaSimbolos = new HashMap<>();
        if (simbolos != null) {
            for (Simbolo s : simbolos) {
                mapaSimbolos.computeIfAbsent(s.getId(), k -> new ArrayList<>()).add(s);
            }
        }

        // Mapeo de líneas a ámbito activo
        Map<Integer, Integer> mapaAmbitosPorLinea = calcularAmbitosPorLinea(tokens, regAmbitos);

        // Filtrar comentarios
        List<Token> tv = new ArrayList<>();
        for (Token t : tokens) {
            if (t.getToken() != -1 && t.getToken() != -2) tv.add(t);
        }
        int n = tv.size();

        // ── 1. PRE-PASO: Computar Semántica 1 para enlazar temporales exactos ──
        ValidadorSemantico1.ResultadoSemantico1 resSem1 = resSem1Externo;
        if (resSem1 == null) {
            try {
                List<RegistroPrefijo> eqs = GeneradorPrefijo.extraerEcuaciones(tokens);
                List<GeneradorOperaciones.EcuacionDesglosada> desgloses = GeneradorOperaciones.desglosarTodas(eqs);
                resSem1 = ValidadorSemantico1.procesarSemantica1(desgloses, simbolos, regAmbitos);
            } catch (Exception ignored) {}
        }
        Map<Integer, String> mapaAsigSem1 = new HashMap<>();
        if (resSem1 != null && resSem1.getFilas() != null) {
            for (ValidadorSemantico1.FilaSemantica1 f : resSem1.getFilas()) {
                String asig = f.getAsignacionFinal();
                if (asig != null && asig.contains("=")) {
                    String[] partes = asig.split("=", 2);
                    mapaAsigSem1.put(f.getLinea(), partes[1].trim());
                }
            }
        }

        // Contadores correlativos para temporales de Semántica 1 y Semántica 3
        int[] cntTBool = new int[]{0};
        int[] cntUndeclared = new int[]{0};
        int[] cntTReal = new int[]{0};
        int[] cntTDec = new int[]{0};
        int[] cntTCadena = new int[]{0};
        int[] cntTExp = new int[]{0};
        int[] cntTBin = new int[]{0};
        int[] cntTOct = new int[]{0};
        int[] cntTHex = new int[]{0};
        ValidadorSemantico3.ContadoresTemporales countersSem3 = new ValidadorSemantico3.ContadoresTemporales();

        // Pila de tipos de switch activos (soporta switch anidados)
        Deque<String> switchTypeStack = new ArrayDeque<>();
        Deque<Integer> switchBraceStack = new ArrayDeque<>();
        String tipoSwitchActivo = null;
        String lexSwitchActivo = null;

        // Pila de subprogramas activos para Reglas 11, 12, 13, 14
        Deque<SubprogramaActivo> pilaSubprogramas = new ArrayDeque<>();
        Set<String> funcionesConReturn = new HashSet<>();
        int nivelLlaves = 0;
        Deque<Integer> doBraceStack = new ArrayDeque<>();
        boolean prevFueCierreLlave = false;

        // ── 2. RECORRIDO PRINCIPAL TOKEN POR TOKEN ──
        int i = 0;
        while (i < n) {
            Token t = tv.get(i);
            int lin = t.getLinea();
            int amb = mapaAmbitosPorLinea.getOrDefault(lin, 0);
            String lex = t.getLexema();
            String lexLower = lex.toLowerCase();

            // Saltar palabras clave estructurales
            if (lexLower.equals("inicio") || lexLower.equals("fin") || lexLower.equals("break") || lexLower.equals("default")) {
                prevFueCierreLlave = false;
                i++;
                continue;
            }

            if (lexLower.equals("do")) {
                doBraceStack.push(nivelLlaves);
                prevFueCierreLlave = false;
                i++;
                continue;
            }

            // Seguimiento de bloques de llaves
            if (lex.equals("{")) {
                nivelLlaves++;
                prevFueCierreLlave = false;
                i++;
                continue;
            }

            if (lex.equals("}")) {
                if (nivelLlaves > 0) nivelLlaves--;
                while (!switchBraceStack.isEmpty() && switchBraceStack.peek() == nivelLlaves) {
                    switchBraceStack.pop();
                    if (!switchTypeStack.isEmpty()) switchTypeStack.pop();
                }
                tipoSwitchActivo = switchTypeStack.isEmpty() ? null : switchTypeStack.peek();
                prevFueCierreLlave = true;
                i++;
                if (i < n && tv.get(i).getLexema().equals(";")) i++;
                continue;
            }

            boolean veniaDeCierreLlave = prevFueCierreLlave;
            prevFueCierreLlave = false;

            // ── Sentencias I/O: Console.log(...) y Console.read(...) ──
            if (lexLower.equals("console") || lexLower.equals("console.log") || lexLower.equals("console.read")) {
                int j = i + 1;
                while (j < n && (tv.get(j).getLexema().equals(".") || tv.get(j).getLexema().equalsIgnoreCase("log") || tv.get(j).getLexema().equalsIgnoreCase("read"))) {
                    j++;
                }
                if (j < n && tv.get(j).getLexema().equals("(")) {
                    int nivel = 1;
                    int k = j + 1;
                    List<Token> expConsole = new ArrayList<>();
                    while (k < n && nivel > 0) {
                        Token tk = tv.get(k);
                        if (tk.getLexema().equals("(")) nivel++;
                        else if (tk.getLexema().equals(")")) nivel--;
                        if (nivel > 0) expConsole.add(tk);
                        k++;
                    }
                    List<String> funAudCon = new ArrayList<>();
                    expConsole = procesarLlamadasUsuarioEnTokens(expConsole, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudCon);
                    auditarArreglosEnTokens(expConsole, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudCon);
                    auditarUnariosEnTokens(expConsole, lin, amb, registros, mapaSimbolos);
                    expConsole = ValidadorSemantico3.procesarExpresionPredefinidas(expConsole, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null);
                    for (Token tc : expConsole) {
                        if (tc.getToken() != -999 && esIdentificadorUsuario(tc.getLexema())) {
                            emitirRegla10(registros, tc.getLinea(), tc.getLexema(), mapaSimbolos, amb, cntUndeclared);
                        }
                    }
                    if (k < n && tv.get(k).getLexema().equals(";")) k++;
                    i = k;
                    continue;
                }
            }

            // ── Predefinidas como sentencias standalone (CLEAR, copy, val, etc.) ──
            if (ValidadorSemantico3.esFuncionPredefinida(lex)) {
                int j = i + 1;
                List<Token> stmtTokens = new ArrayList<>();
                stmtTokens.add(t);
                if (j < n && tv.get(j).getLexema().equals("(")) {
                    stmtTokens.add(tv.get(j));
                    j++;
                    int nivelP = 1;
                    List<Token> argsTokens = new ArrayList<>();
                    while (j < n && nivelP > 0) {
                        Token tj = tv.get(j);
                        if (tj.getLexema().equals("(")) nivelP++;
                        else if (tj.getLexema().equals(")")) nivelP--;
                        if (nivelP > 0) argsTokens.add(tj);
                        j++;
                    }
                    List<String> funAudPre = new ArrayList<>();
                    argsTokens = procesarLlamadasUsuarioEnTokens(argsTokens, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudPre);
                    auditarArreglosEnTokens(argsTokens, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudPre);
                    auditarUnariosEnTokens(argsTokens, lin, amb, registros, mapaSimbolos);
                    stmtTokens.addAll(argsTokens);
                    stmtTokens.add(new Token(-73, ")", lin));
                }
                ValidadorSemantico3.procesarExpresionPredefinidas(stmtTokens, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null);
                if (j < n && tv.get(j).getLexema().equals(";")) j++;
                i = j;
                continue;
            }

            // ── DEFINICIÓN DE SUBPROGRAMAS: def <id>(params) ... { ... } (Reglas 11 y 12: 1110, 1120) ──
            if (lexLower.equals("def")) {
                Token tokNom = (i + 1 < n) ? tv.get(i + 1) : null;
                if (tokNom != null && esIdentificadorToken(tokNom)) {
                    String nomSub = tokNom.getLexema();
                    int linDef = tokNom.getLinea();

                    Simbolo sDefSub = buscarSimboloEnAmbito(nomSub, mapaSimbolos, amb);
                    int ambDef = (sDefSub != null) ? sDefSub.getAmbito() : amb;
                    boolean esTipado = nomSub.startsWith("#") || nomSub.startsWith("$")
                            || nomSub.startsWith("@") || nomSub.startsWith("¿")
                            || nomSub.startsWith("\u00bf") || nomSub.startsWith("¡")
                            || nomSub.startsWith("\u00a1");
                    if (esTipado) {
                        // Emitir Regla 12 (1120: FUNCIONES)
                        registros.add(new RegistroSemantica2(linDef, 1120, "-", "func", "FUNCIONES", "Acept", nomSub, ambDef));
                    } else {
                        // Emitir Regla 11 (1110: PROCEDIMIENTO) y Regla 14 (1140: NO RETURN DE PROCEDIMIENTO)
                        registros.add(new RegistroSemantica2(linDef, 1110, "-", "proc", "PROCEDIMIENTO", "Acept", nomSub, ambDef));
                        registros.add(new RegistroSemantica2(linDef, 1140, "-", "TVoid", "NO RETURN DE PROCEDIMIENTO", "Acept", nomSub, amb));
                    }

                    // Avanzar a través de parámetros hasta el cierre del paréntesis
                    int k = i + 2;
                    if (k < n && tv.get(k).getLexema().equals("(")) {
                        int nivelP = 1;
                        k++;
                        while (k < n && nivelP > 0) {
                            if (tv.get(k).getLexema().equals("(")) nivelP++;
                            else if (tv.get(k).getLexema().equals(")")) nivelP--;
                            k++;
                        }
                    }
                    i = k;
                    continue;
                }
            }

            // Saltar declaraciones top-level (var, reg, constantes #DLIM = 5; o variables/arreglos sueltos antes de entrar a bloques)
            if (esInicioDeclaracion(tv, i) || (nivelLlaves == 0 && esIdentificadorToken(t) && i + 1 < n
                    && (tv.get(i + 1).getLexema().equals("[") || tv.get(i + 1).getLexema().equals(",")
                        || tv.get(i + 1).getLexema().equals(";") || tv.get(i + 1).getLexema().equals("=")))) {
                String sec = lexLower;
                if (sec.equals("var")) {
                    // La declaración var termina en ';'
                    i++;
                    while (i < n && !tv.get(i).getLexema().equals(";")) {
                        i++;
                    }
                    if (i < n && tv.get(i).getLexema().equals(";")) {
                        i++;
                    }
                    continue;
                }

                // Para def o reg u otros, avanzar hasta ';' o '{'
                while (i < n && !tv.get(i).getLexema().equals(";") && !tv.get(i).getLexema().equals("{")) {
                    i++;
                }
                if (i < n && tv.get(i).getLexema().equals(";")) {
                    i++;
                }
                continue;
            }

            // ── A) ESTRUCTURAS DE CONTROL CONDICIONALES: IF, ELSEIF, WHILE, DO-WHILE ──
            if (lexLower.equals("if") || lexLower.equals("elseif") || lexLower.equals("while")) {
                int cveRegla = 1010;
                String descRegla = "IF ES LÓGICO";
                if (lexLower.equals("elseif")) {
                    cveRegla = 1011;
                    descRegla = "ELSEIF ES LÓGICO";
                } else if (lexLower.equals("while")) {
                    boolean esDoWhile = veniaDeCierreLlave && !doBraceStack.isEmpty() && doBraceStack.peek() == nivelLlaves;
                    if (esDoWhile) {
                        doBraceStack.pop();
                        cveRegla = 1013;
                        descRegla = "DO WHILE ES LÓGICO";
                    } else {
                        cveRegla = 1012;
                        descRegla = "WHILE ES LÓGICO";
                    }
                }

                int idxParAbre = i + 1;
                while (idxParAbre < n && !tv.get(idxParAbre).getLexema().equals("(") && tv.get(idxParAbre).getLinea() == lin) {
                    idxParAbre++;
                }

                if (idxParAbre < n && tv.get(idxParAbre).getLexema().equals("(")) {
                    List<Token> expCond = new ArrayList<>();
                    int nivel = 1;
                    int j = idxParAbre + 1;
                    while (j < n && nivel > 0) {
                        Token tj = tv.get(j);
                        if (tj.getLexema().equals("(")) nivel++;
                        else if (tj.getLexema().equals(")")) nivel--;

                        if (nivel > 0) {
                            expCond.add(tj);
                        }
                        j++;
                    }

                    // 0. Procesar llamadas de usuario, arreglos y unarios dentro de la condición
                    List<String> funAudCond = new ArrayList<>();
                    expCond = procesarLlamadasUsuarioEnTokens(expCond, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudCond);
                    auditarArreglosEnTokens(expCond, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudCond);
                    auditarUnariosEnTokens(expCond, lin, amb, registros, mapaSimbolos);

                    // 1. Procesar funciones predefinidas dentro de la condición
                    expCond = ValidadorSemantico3.procesarExpresionPredefinidas(expCond, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null);

                    // 2. Auditar cada identificador usado dentro de la condición (Regla 10, 1100)
                    for (Token tokC : expCond) {
                        if (tokC.getToken() != -999 && esIdentificadorUsuario(tokC.getLexema())) {
                            emitirRegla10(registros, tokC.getLinea(), tokC.getLexema(), mapaSimbolos, amb, cntUndeclared);
                        }
                    }

                    // 3. Evaluar la condición completa (Regla 1)
                    if (!expCond.isEmpty()) {
                        boolean esLogica = evaluarEsExpresionLogica(expCond, mapaSimbolos, amb);
                        String lexCond;
                        if (expCond.size() == 1 && esIdentificadorToken(expCond.get(0))) {
                            lexCond = expCond.get(0).getLexema();
                        } else {
                            int nOps = Math.max(1, contarOperadoresBooleanos(expCond));
                            cntTBool[0] += nOps;
                            lexCond = "TBoolean" + cntTBool[0];
                        }

                        String sit = esLogica
                                ? "ACEPT - Condición evalúa a tipo Booleano"
                                : "ERROR - Condición no evalúa a tipo Booleano";
                        registros.add(new RegistroSemantica2(lin, cveRegla, "-", "TBoolean", descRegla, sit, lexCond, amb));
                    }
                    i = j;
                    if (i < n && tv.get(i).getLexema().equals(";")) i++;
                    continue;
                }
            }

            // ── B) SWITCH: TIPO DEL SWITCH (1060) ──
            if (lexLower.equals("switch")) {
                int idxParAbre = i + 1;
                while (idxParAbre < n && !tv.get(idxParAbre).getLexema().equals("(") && tv.get(idxParAbre).getLinea() == lin) {
                    idxParAbre++;
                }
                if (idxParAbre < n && tv.get(idxParAbre).getLexema().equals("(")) {
                    List<Token> expSwitch = new ArrayList<>();
                    int nivel = 1;
                    int j = idxParAbre + 1;
                    while (j < n && nivel > 0) {
                        Token tj = tv.get(j);
                        if (tj.getLexema().equals("(")) nivel++;
                        else if (tj.getLexema().equals(")")) nivel--;
                        if (nivel > 0) expSwitch.add(tj);
                        j++;
                    }

                    // Procesar llamadas de usuario, arreglos, unarios y funciones predefinidas en el switch
                    List<String> funAudSw = new ArrayList<>();
                    expSwitch = procesarLlamadasUsuarioEnTokens(expSwitch, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudSw);
                    auditarArreglosEnTokens(expSwitch, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudSw);
                    auditarUnariosEnTokens(expSwitch, lin, amb, registros, mapaSimbolos);
                    expSwitch = ValidadorSemantico3.procesarExpresionPredefinidas(expSwitch, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, erroresGlobales);

                    // 1. Auditar variables del switch (Regla 10)
                    for (Token tokSw : expSwitch) {
                        if (tokSw.getToken() != -999 && esIdentificadorUsuario(tokSw.getLexema())) {
                            emitirRegla10(registros, tokSw.getLinea(), tokSw.getLexema(), mapaSimbolos, amb, cntUndeclared);
                        }
                    }

                    // 2. Emitir Regla 6 (1060: TIPO)
                    tipoSwitchActivo = deducirTipoExpresion(expSwitch, mapaSimbolos, amb);
                    switchTypeStack.push(tipoSwitchActivo);
                    switchBraceStack.push(nivelLlaves);
                    if (expSwitch.size() == 1 && esIdentificadorToken(expSwitch.get(0))) {
                        lexSwitchActivo = expSwitch.get(0).getLexema();
                    } else if (!expSwitch.isEmpty() && expSwitch.get(0).getLexema().startsWith("T")) {
                        lexSwitchActivo = expSwitch.get(0).getLexema();
                    } else {
                        cntTDec[0]++;
                        lexSwitchActivo = "TDec" + cntTDec[0];
                    }

                    boolean okSwitch = esTipoEntero(tipoSwitchActivo)
                            || esTipoCadena(tipoSwitchActivo)
                            || ValidadorSemantico1.T_VARIANT.equalsIgnoreCase(tipoSwitchActivo);
                    String sitSwitch = okSwitch ? "Acept" : "ERROR";
                    registros.add(new RegistroSemantica2(lin, 1060, "-", "TDec/TCadena", "TIPO", sitSwitch, lexSwitchActivo, amb));
                    if (!okSwitch && erroresGlobales != null) {
                        erroresGlobales.add(new ErrorSintactico(550, "Tipo inválido en switch: se esperaba entero o cadena", lexSwitchActivo, lin, "Semántica 2"));
                    }

                    i = j;
                    continue;
                }
            }

            // ── C) CASE: CASE DEL MISMO TIPO (1061) ──
            if (lexLower.equals("case")) {
                int linCase = lin;
                int k = i + 1;
                List<Token> expCase = new ArrayList<>();
                while (k < n && !tv.get(k).getLexema().equals(":") && !tv.get(k).getLexema().equals("{") && !tv.get(k).getLexema().equals(";")) {
                    expCase.add(tv.get(k));
                    k++;
                }

                if (!expCase.isEmpty()) {
                    expCase = ValidadorSemantico3.procesarExpresionPredefinidas(expCase, linCase, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, erroresGlobales);

                    // Auditar variables en case si las hay
                    for (Token tokCs : expCase) {
                        if (tokCs.getToken() != -999 && esIdentificadorUsuario(tokCs.getLexema())) {
                            emitirRegla10(registros, tokCs.getLinea(), tokCs.getLexema(), mapaSimbolos, amb, cntUndeclared);
                        }
                    }

                    String valCaseStr = construirCadenaTokens(expCase);
                    String tipoSw = (tipoSwitchActivo != null) ? tipoSwitchActivo : "Dec";
                    String topePila1061 = "T" + normalizarTipo(tipoSw);
                    String tipoCase = deducirTipoExpresion(expCase, mapaSimbolos, amb);
                    boolean okCase = ValidadorSemantico1.T_VARIANT.equalsIgnoreCase(tipoSw)
                            || ValidadorSemantico1.T_VARIANT.equalsIgnoreCase(tipoCase)
                            || (esTipoEntero(tipoSw) && esTipoEntero(tipoCase))
                            || (esTipoCadena(tipoSw) && esTipoCadena(tipoCase))
                            || normalizarTipo(tipoSw).equalsIgnoreCase(normalizarTipo(tipoCase));
                    String sitCase = okCase ? "Acept" : "ERROR";

                    registros.add(new RegistroSemantica2(linCase, 1061, "-", topePila1061, "CASE", sitCase, valCaseStr, amb));
                    if (!okCase && erroresGlobales != null) {
                        erroresGlobales.add(new ErrorSintactico(551, "Tipo de case incompatible con el switch", valCaseStr, linCase, "Semántica 2"));
                    }
                }

                i = k;
                if (i < n && tv.get(i).getLexema().equals(":")) i++;
                continue;
            }

            // ── C.2) ESTRUCTURAS FOR (Regla 8: 1080 - 1084) ──
            if (lexLower.equals("for")) {
                int idxParAbre = i + 1;
                while (idxParAbre < n && !tv.get(idxParAbre).getLexema().equals("(") && tv.get(idxParAbre).getLinea() == lin) {
                    idxParAbre++;
                }
                if (idxParAbre < n && tv.get(idxParAbre).getLexema().equals("(")) {
                    List<Token> cuerpoFor = new ArrayList<>();
                    int nivel = 1;
                    int j = idxParAbre + 1;
                    while (j < n && nivel > 0) {
                        Token tj = tv.get(j);
                        if (tj.getLexema().equals("(")) nivel++;
                        else if (tj.getLexema().equals(")")) nivel--;
                        if (nivel > 0) cuerpoFor.add(tj);
                        j++;
                    }

                    // Verificar si es For-each (tiene ':' en el nivel 0)
                    int idxColon = -1;
                    int nivelParentesis = 0;
                    for (int k = 0; k < cuerpoFor.size(); k++) {
                        String lxk = cuerpoFor.get(k).getLexema();
                        if (lxk.equals("(") || lxk.equals("[")) nivelParentesis++;
                        else if (lxk.equals(")") || lxk.equals("]")) nivelParentesis--;
                        else if (nivelParentesis == 0 && lxk.equals(":")) {
                            idxColon = k;
                            break;
                        }
                    }

                    if (idxColon != -1) {
                        // FOR-EACH: for ( valor1 : valor2 )
                        List<Token> val1Tokens = cuerpoFor.subList(0, idxColon);
                        List<Token> val2Tokens = cuerpoFor.subList(idxColon + 1, cuerpoFor.size());

                        // Auditar únicamente la colección (val2); val1 se declara en el encabezado del for
                        for (Token to : val2Tokens) {
                            if (esIdentificadorToken(to)) {
                                emitirRegla10(registros, to.getLinea(), to.getLexema(), mapaSimbolos, amb);
                            }
                        }

                        String tipoVal1 = deducirTipoExpresion(val1Tokens, mapaSimbolos, amb);
                        String tipoVal2 = deducirTipoExpresion(val2Tokens, mapaSimbolos, amb);
                        String strVal1 = construirCadenaTokens(val1Tokens);
                        String strVal2 = construirCadenaTokens(val2Tokens);

                        boolean val2EsArreglo = false;
                        if (!val2Tokens.isEmpty() && esIdentificadorToken(val2Tokens.get(0))) {
                            Simbolo s2 = buscarSimboloEnAmbito(val2Tokens.get(0).getLexema(), mapaSimbolos, amb);
                            if (s2 != null && "arr".equalsIgnoreCase(s2.getClase())) {
                                val2EsArreglo = true;
                            }
                        }

                        if (esTipoCadena(tipoVal2) && !val2EsArreglo) {
                            // Diapositiva 3:
                            // "1083: Si el valor2 es cadena, el valor1 debe ser entero (#D)"
                            // "Si el valor 1 fuera Variant se acepta. Si ambos valores son Variant, se acepta."
                            boolean ok1083 = esTipoEntero(tipoVal1)
                                    || ValidadorSemantico1.T_VARIANT.equalsIgnoreCase(tipoVal1)
                                    || ValidadorSemantico1.T_VARIANT.equalsIgnoreCase(tipoVal2);
                            String sit1083 = ok1083
                                    ? "ACEPT - For de cadenas: valor1 es entero (#D) y valor2 es cadena"
                                    : "ERROR - En for de cadenas, el valor1 debe ser entero (#D) y valor2 una cadena";
                            registros.add(new RegistroSemantica2(lin, 1083, "Manejo de cadenas", sit1083, strVal1 + " : " + strVal2, amb));
                        } else {
                            // Diapositiva 4:
                            // "1084: EL valor 2 debe ser un arreglo y el valor 1 debe ser del mismo tipo que el 2."
                            // "Si el valor 2 es Variant, se convierte (se toma) como un arreglo del mismo tipo que valor 1."
                            // "Si ambos valores son Variant, se aceptan ambas reglas."
                            boolean v1Var = ValidadorSemantico1.T_VARIANT.equalsIgnoreCase(tipoVal1);
                            boolean v2Var = ValidadorSemantico1.T_VARIANT.equalsIgnoreCase(tipoVal2);
                            boolean ok1084 = false;

                            if (v1Var && v2Var) {
                                ok1084 = true;
                            } else if (v2Var) {
                                ok1084 = true;
                            } else if (v1Var && val2EsArreglo) {
                                ok1084 = true;
                            } else if (val2EsArreglo) {
                                ok1084 = tipoVal1.equalsIgnoreCase(tipoVal2) || ValidadorSemantico1.esAsignacionCompatible(tipoVal1, tipoVal2);
                            }

                            String sit1084 = ok1084
                                    ? "ACEPT - For de arreglos: tipos compatibles entre elemento y arreglo"
                                    : "ERROR - El valor 2 debe ser un arreglo y el valor 1 debe ser del mismo tipo";
                            registros.add(new RegistroSemantica2(lin, 1084, "Manejo de arreglos", sit1084, strVal1 + " : " + strVal2, amb));
                        }
                    } else {
                        // FOR CLÁSICO: for ( init ; cond ; incr )
                        List<List<Token>> partes = new ArrayList<>();
                        List<Token> parteActual = new ArrayList<>();
                        int nivelP = 0;
                        for (Token tok : cuerpoFor) {
                            String lxt = tok.getLexema();
                            if (lxt.equals("(") || lxt.equals("[")) nivelP++;
                            else if (lxt.equals(")") || lxt.equals("]")) nivelP--;
                            else if (nivelP == 0 && lxt.equals(";")) {
                                partes.add(new ArrayList<>(parteActual));
                                parteActual.clear();
                                continue;
                            }
                            parteActual.add(tok);
                        }
                        partes.add(parteActual);

                        if (partes.size() >= 3) {
                            List<Token> pInit = partes.get(0);
                            List<Token> pCond = partes.get(1);
                            List<Token> pIncr = partes.get(2);

                            int ambFor = mapaAmbitosPorLinea.getOrDefault(lin, amb);

                            // 1. 1080: FOR INICIALIZACION (soporta múltiples inicializaciones separadas por coma)
                            List<List<Token>> initsFor = new ArrayList<>();
                            List<Token> curInit = new ArrayList<>();
                            int npI = 0, ncI = 0;
                            for (Token ti : pInit) {
                                String lxi = ti.getLexema();
                                if (lxi.equals("(")) npI++; else if (lxi.equals(")")) npI--;
                                else if (lxi.equals("[")) ncI++; else if (lxi.equals("]")) ncI--;
                                if (npI == 0 && ncI == 0 && lxi.equals(",")) {
                                    if (!curInit.isEmpty()) initsFor.add(curInit);
                                    curInit = new ArrayList<>();
                                } else {
                                    curInit.add(ti);
                                }
                            }
                            if (!curInit.isEmpty()) initsFor.add(curInit);

                            String idInit = "id";
                            for (List<Token> subInit : initsFor) {
                                String idSub = "id";
                                for (Token ti : subInit) {
                                    if (esIdentificadorUsuario(ti.getLexema())) {
                                        idSub = ti.getLexema();
                                        break;
                                    }
                                }
                                if ("id".equals(idSub) && !subInit.isEmpty() && esIdentificadorToken(subInit.get(0))) {
                                    idSub = subInit.get(0).getLexema();
                                }
                                if ("id".equals(idInit)) idInit = idSub;
                                registros.add(new RegistroSemantica2(lin, 1080, "-", "id", "FOR INICIALIZACION", "Acept", idSub, ambFor));

                                int idxEqInit = -1;
                                for (int kInit = 0; kInit < subInit.size(); kInit++) {
                                    if (GeneradorPrefijo.esOperadorAsignacion(subInit.get(kInit).getLexema())) {
                                        idxEqInit = kInit;
                                        break;
                                    }
                                }
                                if (idxEqInit >= 0 && idxEqInit + 1 < subInit.size()) {
                                    List<Token> initRhs = new ArrayList<>(subInit.subList(idxEqInit + 1, subInit.size()));
                                    List<String> funAudInit = new ArrayList<>();
                                    initRhs = procesarLlamadasUsuarioEnTokens(initRhs, lin, ambFor, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudInit);
                                    auditarArreglosEnTokens(initRhs, lin, ambFor, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudInit);
                                    auditarUnariosEnTokens(initRhs, lin, ambFor, registros, mapaSimbolos);
                                    initRhs = ValidadorSemantico3.procesarExpresionPredefinidas(initRhs, lin, ambFor, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, erroresGlobales);
                                    for (Token tr : initRhs) {
                                        if (tr.getToken() != -999 && esIdentificadorUsuario(tr.getLexema())) {
                                            emitirRegla10(registros, tr.getLinea(), tr.getLexema(), mapaSimbolos, ambFor, cntUndeclared);
                                        }
                                    }
                                }
                            }

                            // 2. pCond: Evaluar llamadas, arreglos, unarios, predefinidas y auditar identificadores
                            List<String> funAudForC = new ArrayList<>();
                            pCond = procesarLlamadasUsuarioEnTokens(pCond, lin, ambFor, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudForC);
                            auditarArreglosEnTokens(pCond, lin, ambFor, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudForC);
                            auditarUnariosEnTokens(pCond, lin, ambFor, registros, mapaSimbolos);
                            pCond = ValidadorSemantico3.procesarExpresionPredefinidas(pCond, lin, ambFor, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null);
                            for (Token tcFor : pCond) {
                                if (tcFor.getToken() != -999 && esIdentificadorUsuario(tcFor.getLexema())) {
                                    emitirRegla10(registros, tcFor.getLinea(), tcFor.getLexema(), mapaSimbolos, ambFor, cntUndeclared);
                                }
                            }

                            // 1081: ID COMPARACION
                            cntTBool[0]++;
                            String valCond = "TBoolean" + cntTBool[0];
                            boolean okCondFor = pCond.isEmpty() || evaluarEsExpresionLogica(pCond, mapaSimbolos, ambFor);
                            registros.add(new RegistroSemantica2(lin, 1081, "-", "TBoolean", "ID COMPARACION", okCondFor ? "Acept" : "ERROR", valCond, ambFor));
                            if (!okCondFor && erroresGlobales != null) {
                                erroresGlobales.add(new ErrorSintactico(555, "La condición del for debe ser booleana", valCond, lin, "Semántica 2"));
                            }

                            // 3. pIncr: Incremento del for (ej. ++ #DC)
                            String idIncr = idInit;
                            boolean tieneOpIncr = false;
                            for (Token ti : pIncr) {
                                String lxi = ti.getLexema();
                                if (lxi.equals("++") || lxi.equals("--") || GeneradorPrefijo.esOperadorAsignacion(lxi)) {
                                    tieneOpIncr = true;
                                }
                                if (esIdentificadorUsuario(lxi) && idIncr.equals(idInit)) {
                                    idIncr = lxi;
                                }
                            }
                            emitirRegla10(registros, lin, idIncr, mapaSimbolos, ambFor, cntUndeclared);

                            // 1070: UTILIZACION DE UN OPERADOR UNARIO EN UN VALOR NUMERICO
                            String tipoIncr = deducirTipoIdentificador(idIncr, mapaSimbolos, ambFor);
                            String topePila1070 = "T" + normalizarTipo(tipoIncr);
                            boolean okUnarioFor = esTipoEntero(tipoIncr) || ValidadorSemantico1.T_VARIANT.equalsIgnoreCase(tipoIncr);
                            registros.add(new RegistroSemantica2(lin, 1070, "-", topePila1070, "UTILIZACION DE UN OPERADOR UNARIO EN UN VALOR NUMERICO", okUnarioFor ? "Acept" : "ERROR", idIncr, ambFor));

                            // 1082: INCREMENTO O DECREMENTO
                            boolean okIncrFor = tieneOpIncr && okUnarioFor;
                            registros.add(new RegistroSemantica2(lin, 1082, "-", "++/--", "INCREMENTO O DECREMENTO", okIncrFor ? "Acept" : "ERROR", idIncr, ambFor));
                            if (!okIncrFor && erroresGlobales != null) {
                                erroresGlobales.add(new ErrorSintactico(556, "Incremento/decremento inválido en for", idIncr, lin, "Semántica 2"));
                            }
                        }
                    }

                    i = j;
                    continue;
                }
            }

            // ── D) ARREGLOS: USO INDEXADO (Reglas 3, 4, 5: 1030, 1040, 1050) ──
            if (esIdentificadorToken(t) && i + 1 < n && tv.get(i + 1).getLexema().equals("[")) {
                String idArr = lex;
                // Auditar variable del arreglo
                emitirRegla10(registros, lin, idArr, mapaSimbolos, amb);

                Simbolo simArr = buscarSimboloEnAmbito(idArr, mapaSimbolos, amb);

                int j = i + 1;
                List<List<Token>> listaIndices = new ArrayList<>();
                while (j < n && tv.get(j).getLexema().equals("[")) {
                    j++;
                    List<Token> idxTokens = new ArrayList<>();
                    int nivel = 1;
                    int nivelPar = 0;
                    while (j < n && nivel > 0) {
                        Token tj = tv.get(j);
                        if (tj.getLexema().equals("(")) nivelPar++;
                        else if (tj.getLexema().equals(")")) nivelPar--;
                        else if (tj.getLexema().equals("[")) nivel++;
                        else if (tj.getLexema().equals("]")) nivel--;

                        if (nivel == 1 && nivelPar == 0 && tj.getLexema().equals(",")) {
                            if (!idxTokens.isEmpty()) {
                                listaIndices.add(new ArrayList<>(idxTokens));
                                idxTokens.clear();
                            }
                            j++;
                            continue;
                        }

                        if (nivel > 0) idxTokens.add(tj);
                        j++;
                    }
                    if (!idxTokens.isEmpty()) {
                        listaIndices.add(new ArrayList<>(idxTokens));
                    }
                }

                // Auditar llamadas de usuario, arreglos anidados y variables dentro de los índices
                for (int d = 0; d < listaIndices.size(); d++) {
                    List<Token> tokDim = listaIndices.get(d);
                    List<String> funAudDim = new ArrayList<>();
                    tokDim = procesarLlamadasUsuarioEnTokens(tokDim, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudDim);
                    auditarArreglosEnTokens(tokDim, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudDim);
                    auditarUnariosEnTokens(tokDim, lin, amb, registros, mapaSimbolos);
                    tokDim = ValidadorSemantico3.procesarExpresionPredefinidas(tokDim, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null);
                    for (Token tokIdx : tokDim) {
                        if (esIdentificadorUsuario(tokIdx.getLexema()) && !funAudDim.contains(tokIdx.getLexema())) {
                            emitirRegla10(registros, tokIdx.getLinea(), tokIdx.getLexema(), mapaSimbolos, amb, cntUndeclared);
                        }
                    }
                    listaIndices.set(d, tokDim);
                }

                int numDimsUsadas = listaIndices.size();
                int numDimsDeclaradas = 1;
                List<Integer> limitesDeclarados = new ArrayList<>();
                if (simArr != null) {
                    try {
                        numDimsDeclaradas = Integer.parseInt(simArr.getDimArr());
                    } catch (Exception e) {
                        numDimsDeclaradas = 1;
                    }
                    limitesDeclarados = parsearLimitesDeclarados(simArr.getTarr());
                }

                // Regla 3 (1030), Regla 4 (1040) y Regla 5 (1050) por cada dimensión utilizada
                boolean esArregloDeclarado = (simArr == null)
                        || ("arr".equalsIgnoreCase(simArr.getClase()) || "arreglo".equalsIgnoreCase(simArr.getClase()));
                boolean dimOk = esArregloDeclarado && (numDimsUsadas == numDimsDeclaradas);
                String sitDim = dimOk
                        ? "ACEPT - Dimensiones válidas en el arreglo"
                        : "ERROR - Número incorrecto de dimensiones";

                for (int d = 0; d < listaIndices.size(); d++) {
                    // AR-DIM (1030) por cada dimensión / par de índices
                    registros.add(new RegistroSemantica2(lin, 1030, "AR-DIM", sitDim, idArr, amb));
                    List<Token> tokDim = listaIndices.get(d);
                    String lexDim = construirCadenaTokens(tokDim);

                    // 4) AR-ENT (1040)
                    boolean esEntero = evaluarIndiceEsEntero(tokDim, mapaSimbolos, amb);
                    String sitEnt = esEntero
                            ? "ACEPT - Índice de tipo entero"
                            : "ERROR - El índice no es de tipo entero";
                    registros.add(new RegistroSemantica2(lin, 1040, "AR-ENT", sitEnt, lexDim, amb));

                    // 5) AR-RANG (1050)
                    int limiteDeclarado = (d < limitesDeclarados.size()) ? limitesDeclarados.get(d) : -1;
                    boolean rangoOk = true;
                    if (limiteDeclarado > 0) {
                        Integer valConst = intentarEvaluarConstanteEntera(tokDim, mapaSimbolos, amb);
                        if (valConst != null) {
                            if (valConst >= limiteDeclarado || valConst < 0) {
                                rangoOk = false;
                            }
                        }
                    }
                    String sitRang = rangoOk
                            ? "ACEPT - Índice dentro del rango permitido"
                            : "ERROR - Índice fuera de los límites del arreglo";
                    registros.add(new RegistroSemantica2(lin, 1050, "AR-RANG", sitRang, lexDim, amb));
                }

                // Si a continuación viene un operador de asignación (ej. = 25;)
                if (j < n && GeneradorPrefijo.esOperadorAsignacion(tv.get(j).getLexema())) {
                    String opAsig = tv.get(j).getLexema();
                    int cveRegla = getCveAsignacion(opAsig);
                    String descRegla = (cveRegla == 1020) ? "ASIGNACIÓN BÁSICA" : "ASIGNACIÓN COMPUESTA";

                    // Regla 9 (1090: TIPOS VALIDOS)
                    registros.add(new RegistroSemantica2(lin, 1090, "TIPOS VALIDOS",
                            "ACEPT - Tipo válido para recibir valor (arreglo)", idArr, amb));

                    j++;
                    List<Token> rhsTokens = new ArrayList<>();
                    int nivelPA = 0;
                    int nivelCA = 0;
                    while (j < n) {
                        Token tj = tv.get(j);
                        String lx = tj.getLexema();
                        if (lx.equals("(")) nivelPA++;
                        else if (lx.equals(")")) nivelPA--;
                        else if (lx.equals("[")) nivelCA++;
                        else if (lx.equals("]")) nivelCA--;

                        if (nivelPA < 0 || nivelCA < 0) break;
                        if (nivelPA == 0 && nivelCA == 0 && (lx.equals(";") || lx.equals(",") || lx.equals("}")
                                || lx.equalsIgnoreCase("break") || lx.equalsIgnoreCase("case")
                                || lx.equalsIgnoreCase("default") || lx.equalsIgnoreCase("while")
                                || lx.equalsIgnoreCase("else") || lx.equalsIgnoreCase("elseif"))) {
                            break;
                        }
                        rhsTokens.add(tj);
                        j++;
                    }

                    List<String> funAudArrRhs = new ArrayList<>();
                    rhsTokens = procesarLlamadasUsuarioEnTokens(rhsTokens, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudArrRhs);
                    auditarArreglosEnTokens(rhsTokens, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudArrRhs);
                    auditarUnariosEnTokens(rhsTokens, lin, amb, registros, mapaSimbolos);
                    rhsTokens = ValidadorSemantico3.procesarExpresionPredefinidas(rhsTokens, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null);

                    for (Token tokR : rhsTokens) {
                        if (esIdentificadorUsuario(tokR.getLexema()) && !funAudArrRhs.contains(tokR.getLexema())) {
                            emitirRegla10(registros, tokR.getLinea(), tokR.getLexema(), mapaSimbolos, amb, cntUndeclared);
                        }
                    }

                    String tipoBaseArr = (simArr != null && simArr.getTipo() != null)
                            ? normalizarTipo(simArr.getTipo()) : deducirTipoIdentificador(idArr, mapaSimbolos, amb);
                    String tipoRHS = deducirTipoExpresion(rhsTokens, mapaSimbolos, amb);
                    boolean compatible = ValidadorSemantico1.esAsignacionCompatible(tipoBaseArr, tipoRHS);

                    String sitAsig = compatible
                            ? "ACEPT - Tipos compatibles en la asignación"
                            : "ERROR - Tipos incompatibles en la asignación";
                    String lexAsig = idArr + " " + opAsig + " " + construirCadenaTokens(rhsTokens);
                    registros.add(new RegistroSemantica2(lin, cveRegla, descRegla, sitAsig, lexAsig, amb));

                    if (j < n && tv.get(j).getLexema().equals(";")) j++;
                    i = j;
                    continue;
                }

                i = j;
                continue;
            }

            // ── E) LLAMADAS A FUNCIONES / PROCEDIMIENTOS (Reglas 15 y 16: 1150, 1160) ──
            if (esIdentificadorToken(t) && esLlamadaAFuncion(tv, i)) {
                String nomFun = lex;
                int idxParAbre = i + 1;
                i = procesarLlamadaAFuncion(tv, i, nomFun, idxParAbre, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3);
                continue;
            }

            // ── F) OPERADORES UNARIOS PREFIX: ++id, --id (Reglas 10 y 7: 1070) ──
            if ((lex.equals("++") || lex.equals("--")) && i + 1 < n && esIdentificadorToken(tv.get(i + 1))) {
                Token tokId = tv.get(i + 1);
                emitirRegla10(registros, lin, tokId.getLexema(), mapaSimbolos, amb, cntUndeclared);

                String tipoId = deducirTipoIdentificador(tokId.getLexema(), mapaSimbolos, amb);
                boolean esEntero = esTipoEntero(tipoId);
                String sitUnario = esEntero
                        ? "ACEPT - Operador unario en valor numérico entero (#D)"
                        : "ERROR - Operador unario solo aplicable a enteros (#D)";
                registros.add(new RegistroSemantica2(lin, 1070, "UTILIZACION DE UN OPERADOR UNARIO EN UN VALOR NUMERICO", sitUnario, tokId.getLexema(), amb));
                i += 2;
                continue;
            }

            // ── G) OPERADORES UNARIOS POSTFIX: id++, id-- (Reglas 10 y 7: 1070) ──
            if (esIdentificadorToken(t) && i + 1 < n && (tv.get(i + 1).getLexema().equals("++") || tv.get(i + 1).getLexema().equals("--"))) {
                emitirRegla10(registros, lin, lex, mapaSimbolos, amb, cntUndeclared);

                String tipoId = deducirTipoIdentificador(lex, mapaSimbolos, amb);
                boolean esEntero = esTipoEntero(tipoId);
                String sitUnario = esEntero
                        ? "ACEPT - Operador unario en valor numérico entero (#D)"
                        : "ERROR - Operador unario solo aplicable a enteros (#D)";
                registros.add(new RegistroSemantica2(lin, 1070, "UTILIZACION DE UN OPERADOR UNARIO EN UN VALOR NUMERICO", sitUnario, lex, amb));
                i += 2;
                continue;
            }

            // ── G.2) OPERADORES UNARIOS ! y ~ (Regla 7: 1070) ──
            if ((lex.equals("!") && i + 1 < n && !tv.get(i + 1).getLexema().equals("=")) || lex.equals("~")) {
                boolean esNegacion = lex.equals("!");
                int j = i + 1;
                List<Token> opTokens = new ArrayList<>();
                if (j < n && tv.get(j).getLexema().equals("(")) {
                    int nivel = 1;
                    j++;
                    while (j < n && nivel > 0) {
                        Token tj = tv.get(j);
                        if (tj.getLexema().equals("(")) nivel++;
                        else if (tj.getLexema().equals(")")) nivel--;
                        if (nivel > 0) opTokens.add(tj);
                        j++;
                    }
                } else if (j < n && (esIdentificadorToken(tv.get(j)) || tv.get(j).getToken() > 0)) {
                    opTokens.add(tv.get(j));
                    j++;
                }

                List<String> auditadasUnario = new ArrayList<>();
                opTokens = procesarLlamadasUsuarioEnTokens(opTokens, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, auditadasUnario);
                auditarArreglosEnTokens(opTokens, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, auditadasUnario);
                auditarUnariosEnTokens(opTokens, lin, amb, registros, mapaSimbolos);
                opTokens = ValidadorSemantico3.procesarExpresionPredefinidas(opTokens, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null);

                for (Token to : opTokens) {
                    if (esIdentificadorToken(to) && !auditadasUnario.contains(to.getLexema())) {
                        emitirRegla10(registros, to.getLinea(), to.getLexema(), mapaSimbolos, amb);
                    }
                }

                String tipoOp = deducirTipoExpresion(opTokens, mapaSimbolos, amb);
                boolean ok;
                String sit;
                String lexTotal = lex + " (" + construirCadenaTokens(opTokens) + ")";

                if (esNegacion) {
                    // Diapositiva 1: "Si es un !, el valor de ( OR ) a lado del operador debe ser booleano."
                    ok = ValidadorSemantico1.T_BOOLEAN.equalsIgnoreCase(tipoOp)
                            || ValidadorSemantico1.T_VARIANT.equalsIgnoreCase(tipoOp);
                    sit = ok
                            ? "ACEPT - Operador lógico ! en valor booleano"
                            : "ERROR - Operador ! solo puede ser utilizado con valores booleanos";
                } else {
                    // Diapositiva 1: "Si es un ~, el valor de ( OR ) a lado del operador debe ser (#Decimal, #Octal, #Binario, #XHexadecimal)."
                    ok = esTipoEntero(tipoOp)
                            || ValidadorSemantico1.T_VARIANT.equalsIgnoreCase(tipoOp);
                    sit = ok
                            ? "ACEPT - Operador de bits ~ en valor numérico entero"
                            : "ERROR - Operador ~ solo puede ser utilizado con valores enteros (#D, #O, #B, #H)";
                }

                registros.add(new RegistroSemantica2(lin, 1070, "UTILIZACION DE UN OPERADOR UNARIO EN UN VALOR NUMERICO", sit, lexTotal, amb));
                if (j < n && tv.get(j).getLexema().equals(";")) j++;
                i = j;
                continue;
            }

            // ── H) ASIGNACIONES: =, +=, -=, *=, /=, %= (Reglas 10, 9, 2) ──
            if (esIdentificadorToken(t) && i + 1 < n && GeneradorPrefijo.esOperadorAsignacion(tv.get(i + 1).getLexema())) {
                String idDestino = lex;
                Token tokOp = tv.get(i + 1);
                String opAsig = tokOp.getLexema();

                // 1. Regla 10 (1100): Identificador receptor declarado
                emitirRegla10(registros, lin, idDestino, mapaSimbolos, amb, cntUndeclared);

                // 2. Regla 9 (1090): TIPOS VALIDOS (rechazar asignación a FUNC, PROC o CONST)
                Simbolo simTarget1090 = buscarSimboloEnAmbito(idDestino, mapaSimbolos, amb);
                boolean targetValido1090 = true;
                if (simTarget1090 != null && simTarget1090.getClase() != null) {
                    String cl = simTarget1090.getClase().toLowerCase();
                    if (cl.equals("fun") || cl.equals("func") || cl.equals("funcion")
                            || cl.equals("proc") || cl.equals("prod") || cl.equals("procedimiento")
                            || cl.equals("cons") || cl.equals("const") || cl.equals("constante")) {
                        targetValido1090 = false;
                    }
                }
                registros.add(new RegistroSemantica2(lin, 1090, "-", "Var/Par/Arr", "TIPOS VALIDOS", targetValido1090 ? "Acept" : "ERROR", idDestino, amb));
                if (!targetValido1090 && erroresGlobales != null) {
                    erroresGlobales.add(new ErrorSintactico(558, "No se puede asignar un valor a '" + idDestino + "' (función o constante)", idDestino, lin, "Semántica 2"));
                }

                // 3. Recolectar lado derecho (RHS) hasta ';' o palabras clave
                List<Token> rhs = new ArrayList<>();
                int j = i + 2;
                int nivelP = 0;
                int nivelC = 0;
                while (j < n) {
                    Token tj = tv.get(j);
                    String lx = tj.getLexema();
                    if (lx.equals("(")) nivelP++;
                    else if (lx.equals(")")) nivelP--;
                    else if (lx.equals("[")) nivelC++;
                    else if (lx.equals("]")) nivelC--;

                    if (nivelP < 0 || nivelC < 0) {
                        break;
                    }
                    if (nivelP == 0 && nivelC == 0 && (lx.equals(";") || lx.equals(",") || lx.equals("}")
                            || lx.equalsIgnoreCase("break") || lx.equalsIgnoreCase("case")
                            || lx.equalsIgnoreCase("default") || lx.equalsIgnoreCase("while")
                            || lx.equalsIgnoreCase("else") || lx.equalsIgnoreCase("elseif"))) {
                        break;
                    }
                    rhs.add(tj);
                    j++;
                }

                // 4. Procesar llamadas a funciones de usuario, arreglos y unarios en el lado derecho
                List<String> funcionesAuditadas = new ArrayList<>();
                rhs = procesarLlamadasUsuarioEnTokens(rhs, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funcionesAuditadas);
                auditarArreglosEnTokens(rhs, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funcionesAuditadas);
                auditarUnariosEnTokens(rhs, lin, amb, registros, mapaSimbolos);

                // 5. Procesar funciones predefinidas en el lado derecho
                rhs = ValidadorSemantico3.procesarExpresionPredefinidas(rhs, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null);

                // 5.1. Auditar variables restantes en RHS
                for (Token tokR : rhs) {
                    if (esIdentificadorUsuario(tokR.getLexema()) && !funcionesAuditadas.contains(tokR.getLexema())) {
                        emitirRegla10(registros, tokR.getLinea(), tokR.getLexema(), mapaSimbolos, amb, cntUndeclared);
                    }
                }

                // 6. Evaluar Regla 2 (1020: ASIGNACIÓN)
                Simbolo simDest = buscarSimboloEnAmbito(idDestino, mapaSimbolos, amb);
                String tipoDestino = (simDest != null && simDest.getTipo() != null)
                        ? normalizarTipo(simDest.getTipo())
                        : deducirTipoIdentificador(idDestino, mapaSimbolos, amb);
                String topePila1020 = "T" + normalizarTipo(tipoDestino);

                String rhsStr;
                String tipoRHS;

                if (rhs.size() == 1) {
                    Token tokUnico = rhs.get(0);
                    String lxUnico = tokUnico.getLexema();
                    if (lxUnico.startsWith("T")) {
                        rhsStr = lxUnico;
                        tipoRHS = deducirTipoIdentificador(lxUnico, mapaSimbolos, amb);
                    } else if (esIdentificadorUsuario(lxUnico) && buscarSimboloEnAmbito(lxUnico, mapaSimbolos, amb) == null) {
                        int numVar = cntUndeclared[0] > 0 ? cntUndeclared[0] : 1;
                        rhsStr = "TVariant" + numVar;
                        tipoRHS = ValidadorSemantico1.T_VARIANT;
                    } else {
                        rhsStr = lxUnico;
                        tipoRHS = deducirTipoTokenSimple(tokUnico, mapaSimbolos, amb);
                    }
                } else if (esAccesoArregloUnico(rhs)) {
                    String idArrRHS = rhs.get(0).getLexema();
                    Simbolo sArr = buscarSimboloEnAmbito(idArrRHS, mapaSimbolos, amb);
                    tipoRHS = (sArr != null && sArr.getTipo() != null) ? normalizarTipo(sArr.getTipo()) : deducirTipoIdentificador(idArrRHS, mapaSimbolos, amb);
                    rhsStr = idArrRHS;
                } else {
                    String tipoDed = deducirTipoExpresion(rhs, mapaSimbolos, amb);
                    List<Token> rhsTop = filtrarTokensTopLevel(rhs);
                    boolean tieneLogica = false;
                    boolean tieneDivision = false;
                    for (Token tokR : rhsTop) {
                        if (esOperadorBooleano(tokR.getLexema())) tieneLogica = true;
                        if (tokR.getLexema().equals("/")) tieneDivision = true;
                    }

                    if (tieneLogica || ValidadorSemantico1.T_BOOLEAN.equalsIgnoreCase(tipoDed)) {
                        int nOps = Math.max(1, contarOperadoresBooleanos(rhs));
                        cntTBool[0] += nOps;
                        rhsStr = "TBoolean" + cntTBool[0];
                        tipoRHS = ValidadorSemantico1.T_BOOLEAN;
                    } else if (ValidadorSemantico1.T_CADENA.equalsIgnoreCase(tipoDed)) {
                        cntTCadena[0]++;
                        rhsStr = "TCadena" + cntTCadena[0];
                        tipoRHS = ValidadorSemantico1.T_CADENA;
                    } else if (ValidadorSemantico1.T_EXP.equalsIgnoreCase(tipoDed)) {
                        cntTExp[0]++;
                        rhsStr = "Texp" + cntTExp[0];
                        tipoRHS = ValidadorSemantico1.T_EXP;
                    } else if (tieneDivision || ValidadorSemantico1.T_REAL.equalsIgnoreCase(tipoDed)) {
                        cntTReal[0]++;
                        rhsStr = "TReal" + cntTReal[0];
                        tipoRHS = ValidadorSemantico1.T_REAL;
                    } else if (ValidadorSemantico1.T_BIN.equalsIgnoreCase(tipoDed)) {
                        cntTBin[0]++;
                        rhsStr = "TBin" + cntTBin[0];
                        tipoRHS = ValidadorSemantico1.T_BIN;
                    } else if (ValidadorSemantico1.T_OCT.equalsIgnoreCase(tipoDed)) {
                        cntTOct[0]++;
                        rhsStr = "TOct" + cntTOct[0];
                        tipoRHS = ValidadorSemantico1.T_OCT;
                    } else if (ValidadorSemantico1.T_HEX.equalsIgnoreCase(tipoDed)) {
                        cntTHex[0]++;
                        rhsStr = "THex" + cntTHex[0];
                        tipoRHS = ValidadorSemantico1.T_HEX;
                    } else if (lineaTieneVariableNoDeclarada(rhs, mapaSimbolos, amb)) {
                        int numVar = cntUndeclared[0] > 0 ? cntUndeclared[0] : 1;
                        rhsStr = "TVariant" + numVar;
                        tipoRHS = ValidadorSemantico1.T_VARIANT;
                    } else {
                        cntTDec[0]++;
                        rhsStr = "TDec" + cntTDec[0];
                        tipoRHS = ValidadorSemantico1.T_DEC;
                    }
                }

                boolean compatible;
                if (opAsig.equals("=") || opAsig.equals(":=")) {
                    compatible = ValidadorSemantico1.esAsignacionCompatible(tipoDestino, tipoRHS);
                } else {
                    String opBase = opAsig.substring(0, 1);
                    String tOp = ValidadorSemantico1.evaluarOperacion(opBase, tipoDestino, tipoRHS);
                    if (ValidadorSemantico1.T_ERROR.equals(tOp)) {
                        compatible = false;
                    } else {
                        compatible = ValidadorSemantico1.esAsignacionCompatible(tipoDestino, tOp);
                    }
                }

                int cveAsig = getCveAsignacion(opAsig);
                String descAsig = (cveAsig == 1020) ? "ASIGNACIÓN BÁSICA"
                        : (cveAsig == 1021 ? "ASIGNACIÓN +=" : "ASIGNACIÓN COMPUESTA");
                String sitAsig = compatible ? "Acept" : "ERROR";
                RegistroSemantica2 reg1020 = new RegistroSemantica2(lin, cveAsig, "-", topePila1020, descAsig, sitAsig, rhsStr, amb);
                reg1020.setIdDestino(idDestino);
                registros.add(reg1020);

                i = j;
                if (i < n && tv.get(i).getLexema().equals(";")) i++;
                continue;
            }

            // ── G.3) SENTENCIA RETURN (Reglas 11, 13, 14: 1110, 1130, 1131, 1140) ──
            if (lexLower.equals("return")) {
                int linRet = lin;
                int ambRet = amb;
                int j = i + 1;
                List<Token> expRet = new ArrayList<>();
                while (j < n && !tv.get(j).getLexema().equals(";") && !tv.get(j).getLexema().equals("}")) {
                    expRet.add(tv.get(j));
                    j++;
                }

                // 1. Auditar llamadas de usuario, arreglos, unarios, predefinidas y variables en return
                List<String> funAudRet = new ArrayList<>();
                expRet = procesarLlamadasUsuarioEnTokens(expRet, linRet, ambRet, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudRet);
                auditarArreglosEnTokens(expRet, linRet, ambRet, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudRet);
                auditarUnariosEnTokens(expRet, linRet, ambRet, registros, mapaSimbolos);
                expRet = ValidadorSemantico3.procesarExpresionPredefinidas(expRet, linRet, ambRet, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null);
                for (Token tokR : expRet) {
                    if (esIdentificadorUsuario(tokR.getLexema()) && !funAudRet.contains(tokR.getLexema())) {
                        emitirRegla10(registros, tokR.getLinea(), tokR.getLexema(), mapaSimbolos, ambRet, cntUndeclared);
                    }
                }

                Simbolo sFun = obtenerFuncionDeAmbito(ambRet, simbolos);
                String nomFun = (sFun != null) ? sFun.getId() : "func";
                boolean esProc = (sFun != null && sFun.getClase() != null
                        && (sFun.getClase().equalsIgnoreCase("proc") || sFun.getClase().equalsIgnoreCase("prod")));

                if (esProc) {
                    registros.add(new RegistroSemantica2(linRet, 1140, "-", "TVoid", "NO RETURN DE PROCEDIMIENTO", "ERROR", nomFun, ambRet));
                    if (erroresGlobales != null) {
                        erroresGlobales.add(new ErrorSintactico(559, "El procedimiento '" + nomFun + "' no debe tener return", nomFun, linRet, "Semántica 2"));
                    }
                } else {
                    String tipoFun = (sFun != null && sFun.getTipo() != null) ? normalizarTipo(sFun.getTipo()) : "Dec";
                    String topePila1131 = "T" + tipoFun;

                    // 1130: RETURN DE FUNCIÓN (una vez por función)
                    String keyFunRet = nomFun + "@" + ambRet;
                    if (funcionesConReturn.add(keyFunRet)) {
                        registros.add(new RegistroSemantica2(linRet, 1130, "-", "return", "RETURN DE FUNCIÓN", "Acept", nomFun, ambRet));
                    }

                    // 1131: TIPO DE RETORNO IGUAL
                    String valReal1131 = (!expRet.isEmpty()) ? expRet.get(0).getLexema() : nomFun;
                    String tipoRet = expRet.isEmpty() ? "void" : deducirTipoExpresion(expRet, mapaSimbolos, ambRet);
                    boolean okRet = ValidadorSemantico1.esAsignacionCompatible(tipoFun, tipoRet);
                    registros.add(new RegistroSemantica2(linRet, 1131, "-", topePila1131, "TIPO DE RETORNO IGUAL", okRet ? "Acept" : "ERROR", valReal1131, ambRet));
                    if (!okRet && erroresGlobales != null) {
                        erroresGlobales.add(new ErrorSintactico(560, "Tipo de retorno incompatible en '" + nomFun + "'", valReal1131, linRet, "Semántica 2"));
                    }
                }

                i = j;
                if (i < n && tv.get(i).getLexema().equals(";")) i++;
                continue;
            }

            // ── I) IDENTIFICADOR SUELTO O REFERENCIA EN SENTENCIA (Regla 10: 1100) ──
            if (esIdentificadorToken(t)) {
                emitirRegla10(registros, lin, lex, mapaSimbolos, amb, cntUndeclared);
                i++;
                if (i < n && tv.get(i).getLexema().equals(";")) {
                    i++;
                }
                continue;
            }

            i++;
        }

        boolean hayErroresSem2 = false;
        for (RegistroSemantica2 r : registros) {
            if (r.esError()) {
                hayErroresSem2 = true;
                break;
            }
        }
        if (!hayErroresSem2 && (erroresGlobales == null || erroresGlobales.isEmpty())) {
            return GeneradorSemantica2.generar(tokens, simbolos, regAmbitos);
        }

        return registros;
    }

    static void emitirRegla10(List<RegistroSemantica2> registros, int lin, String id, Map<String, List<Simbolo>> mapa, int amb, int[] cntUndeclared) {
        if (id == null || id.isEmpty()) return;
        if (!esIdentificadorUsuario(id)) return;
        Simbolo s = buscarSimboloEnAmbito(id, mapa, amb);
        boolean declarada = (s != null);
        if (!declarada && cntUndeclared != null) {
            cntUndeclared[0]++;
        }
        String sit = declarada
                ? "ACEPT - Identificador declarado previamente"
                : "ERROR - Variable no declarada en el ámbito visible";
        String sitCorta = declarada ? "Acept" : "ERROR";
        registros.add(new RegistroSemantica2(lin, 1100, "-", "id", "VARIABLE DECLARADA", sitCorta, id, amb));
    }

    static void emitirRegla10(List<RegistroSemantica2> registros, int lin, String id, Map<String, List<Simbolo>> mapa, int amb) {
        emitirRegla10(registros, lin, id, mapa, amb, null);
    }

    public static boolean esIdentificadorUsuario(String id) {
        if (id == null) return false;
        String s = id.trim();
        if (s.isEmpty() || s.equals("#")) return false;
        // Temporales del compilador
        if (s.matches("^T(exp|Dec|Real|Cadena|Boolean|Bin|Oct|Hex|Variant|Void|D|R|B|C|E)[0-9]*$")
                || s.matches("^T[A-Z][a-zA-Z0-9]*[0-9]+$")
                || s.equals("TVoid") || s.equals("Texp") || s.equals("TDec") || s.equals("TReal")
                || s.equals("TCadena") || s.equals("TBoolean") || s.equals("TBin") || s.equals("TOct") || s.equals("THex")) {
            return false;
        }
        if (s.startsWith("Texp") || s.startsWith("TDec") || s.startsWith("TReal")
                || s.startsWith("TCadena") || s.startsWith("TBoolean") || s.startsWith("TBin")
                || s.startsWith("TOct") || s.startsWith("THex") || s.startsWith("TVariant")
                || s.startsWith("TBi")) {
            return false;
        }
        // Literales numéricos especiales de la gramática: Xb/xb..., Xo/xo..., Xl/xl...
        String sLow = s.toLowerCase();
        if (sLow.startsWith("xb") || sLow.startsWith("xo") || sLow.startsWith("xl")) {
            return false;
        }
        // Constantes booleanas y palabras reservadas
        if (s.equalsIgnoreCase("true") || s.equalsIgnoreCase("false") || s.equalsIgnoreCase("null")
                || s.equalsIgnoreCase("void") || s.equalsIgnoreCase("break") || s.equalsIgnoreCase("case")
                || s.equalsIgnoreCase("default") || s.equalsIgnoreCase("inicio") || s.equalsIgnoreCase("fin")
                || s.equalsIgnoreCase("main") || s.equalsIgnoreCase("def") || s.equalsIgnoreCase("var")
                || s.equalsIgnoreCase("reg") || s.equalsIgnoreCase("return")) {
            return false;
        }
        if (s.matches("^[0-9]+(\\.[0-9]+)?$") || s.matches("^[0-9]+(\\^[0-9]+)?$")) {
            return false;
        }
        // Predefinidas
        if (ValidadorSemantico3.esFuncionPredefinida(s) || s.equalsIgnoreCase("CLEAR") || s.equalsIgnoreCase("console") || s.equalsIgnoreCase("log") || s.equalsIgnoreCase("read")) {
            return false;
        }
        // Identificadores de usuario: deben comenzar con #, $, @, ¡, ¿ o letra
        char c = s.charAt(0);
        return c == '#' || c == '$' || c == '@' || c == '¡' || c == '¿' || Character.isLetter(c);
    }

    private static Simbolo obtenerFuncionDeAmbito(int amb, List<Simbolo> simbolos) {
        if (simbolos == null) return null;
        for (Simbolo s : simbolos) {
            if ("fun".equalsIgnoreCase(s.getClase()) || "proc".equalsIgnoreCase(s.getClase())) {
                if (s.getTParr() != null && !"-".equals(s.getTParr())) {
                    try {
                        int a = Integer.parseInt(s.getTParr().trim());
                        if (a == amb) return s;
                    } catch (Exception ignored) {}
                }
            }
        }
        return null;
    }

    private static List<Token> procesarLlamadasUsuarioEnTokens(
            List<Token> tokens,
            int lin,
            int amb,
            List<RegistroSemantica2> registros,
            Map<String, List<Simbolo>> mapaSimbolos,
            List<Simbolo> simbolos,
            int[] cntUndeclared,
            ValidadorSemantico3.ContadoresTemporales countersSem3,
            List<String> funcionesAuditadas) {
        if (tokens == null || tokens.isEmpty()) return tokens;

        List<Token> resultado = new ArrayList<>();
        int n = tokens.size();
        int i = 0;
        while (i < n) {
            Token t = tokens.get(i);
            String lx = t.getLexema();

            // Verificar si es llamada a función de usuario: id seguido de ( y no predefinida
            if (i + 1 < n && tokens.get(i + 1).getLexema().equals("(")
                    && esIdentificadorUsuario(lx)
                    && !ValidadorSemantico3.esFuncionPredefinida(lx)) {

                String nomFun = lx;
                Simbolo sFun = buscarSimboloEnAmbito(nomFun, mapaSimbolos, amb);

                // Auditar nombre de función (Regla 10: 1100)
                emitirRegla10(registros, lin, nomFun, mapaSimbolos, amb, cntUndeclared);
                if (funcionesAuditadas != null) {
                    funcionesAuditadas.add(nomFun);
                }

                int idxAbre = i + 1;
                List<List<Token>> args = extraerArgumentosLlamada(tokens, idxAbre);

                int j = idxAbre + 1;
                int nivel = 1;
                while (j < n && nivel > 0) {
                    Token tj = tokens.get(j);
                    if (tj.getLexema().equals("(") || tj.getLexema().equals("[")) nivel++;
                    else if (tj.getLexema().equals(")") || tj.getLexema().equals("]")) nivel--;
                    j++;
                }

                // Si la función NO es accesible en este ámbito (ej. #DLongitud o ¿Raiz en ámbito 0),
                // procesar predefinidas y variables en los argumentos, pero no emitir 1150/1160
                if (sFun == null) {
                    for (int k = 0; k < args.size(); k++) {
                        List<Token> argToks = args.get(k);
                        argToks = ValidadorSemantico3.procesarExpresionPredefinidas(
                                argToks, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null
                        );
                        for (Token at : argToks) {
                            if (esIdentificadorUsuario(at.getLexema())) {
                                emitirRegla10(registros, lin, at.getLexema(), mapaSimbolos, amb, cntUndeclared);
                            }
                        }
                    }
                    int numVar = cntUndeclared[0] > 0 ? cntUndeclared[0] : 1;
                    resultado.add(new Token(nomFun.hashCode(), "TVariant" + numVar, lin));
                    i = j;
                    continue;
                }

                List<Simbolo> paramsFormales = obtenerParametrosFormales(nomFun, simbolos);
                List<String> valoresEvaluadosArgs = new ArrayList<>();
                List<String> tiposEvaluadosArgs = new ArrayList<>();

                for (int k = 0; k < args.size(); k++) {
                    List<Token> argToks = args.get(k);

                    // 0. Procesar llamadas de usuario, arreglos y unarios anidados dentro del argumento
                    List<String> subFunAud = new ArrayList<>();
                    argToks = procesarLlamadasUsuarioEnTokens(
                            argToks, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, subFunAud
                    );
                    auditarArreglosEnTokens(argToks, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, subFunAud);
                    auditarUnariosEnTokens(argToks, lin, amb, registros, mapaSimbolos);

                    // 1. Procesar funciones predefinidas dentro del argumento
                    argToks = ValidadorSemantico3.procesarExpresionPredefinidas(
                            argToks, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null
                    );

                    // 2. Auditar variables dentro del argumento
                    for (Token at : argToks) {
                        if (esIdentificadorUsuario(at.getLexema()) && !subFunAud.contains(at.getLexema())) {
                            emitirRegla10(registros, lin, at.getLexema(), mapaSimbolos, amb, cntUndeclared);
                        }
                    }

                    String valArg;
                    String tipoArg;
                    if (argToks.size() == 1) {
                        Token unico = argToks.get(0);
                        valArg = unico.getLexema();
                        tipoArg = deducirTipoTokenSimple(unico, mapaSimbolos, amb);
                    } else {
                        valArg = construirCadenaTokens(argToks);
                        tipoArg = deducirTipoExpresion(argToks, mapaSimbolos, amb);
                    }

                    valoresEvaluadosArgs.add(valArg);
                    tiposEvaluadosArgs.add(tipoArg);
                }

                // Emitir 1150 y 1160 para cada parámetro formal (detectando faltantes y sobrantes)
                int maxArgs = Math.max(paramsFormales.size(), args.size());
                for (int k = 0; k < maxArgs; k++) {
                    if (k < paramsFormales.size()) {
                        Simbolo pf = paramsFormales.get(k);
                        String nomFormal = pf.getId();
                        String tipoEsperado = normalizarTipo(pf.getTipo());
                        String topePila1160 = "T" + tipoEsperado;

                        boolean presente = (k < valoresEvaluadosArgs.size());
                        String valArg = presente ? valoresEvaluadosArgs.get(k) : "-";
                        String tipoArg = presente ? tiposEvaluadosArgs.get(k) : "void";

                        // 1150: PARAMETROS DECLARADOS
                        registros.add(new RegistroSemantica2(lin, 1150, "-", nomFormal, "PARAMETROS DECLARADOS", presente ? "Acept" : "ERROR", valArg, amb));

                        // 1160: PARAMETROS DE TIPO
                        boolean compatible = presente && ValidadorSemantico1.esAsignacionCompatible(tipoEsperado, tipoArg);
                        String sit1160 = compatible ? "Acept" : "ERROR";
                        registros.add(new RegistroSemantica2(lin, 1160, "-", topePila1160, "PARAMETROS DE TIPO", sit1160, valArg, amb));
                    } else {
                        // Argumento sobrante
                        String valExtra = valoresEvaluadosArgs.get(k);
                        registros.add(new RegistroSemantica2(lin, 1150, "-", "Parámetro extra", "PARAMETROS DECLARADOS", "ERROR", valExtra, amb));
                    }
                }

                Token tokRetorno = new Token(-999, nomFun, lin);
                resultado.add(tokRetorno);

                i = j;
                continue;
            }

            resultado.add(t);
            i++;
        }

        return resultado;
    }

    /**
     * Audita todos los accesos a arreglos id[...] dentro de una lista de tokens de expresión,
     * de forma recursiva para índices anidados (ej. #Dv[#Dv[0]]) y llamadas dentro de índices.
     */
    private static void auditarArreglosEnTokens(
            List<Token> tokens,
            int lin,
            int amb,
            List<RegistroSemantica2> registros,
            Map<String, List<Simbolo>> mapaSimbolos,
            List<Simbolo> simbolos,
            int[] cntUndeclared,
            ValidadorSemantico3.ContadoresTemporales countersSem3,
            List<String> funcionesAuditadas) {
        if (tokens == null || tokens.size() < 3) return;
        int n = tokens.size();
        int i = 0;
        while (i < n) {
            Token t = tokens.get(i);
            String lx = t.getLexema();
            if (esIdentificadorToken(t) && i + 1 < n && tokens.get(i + 1).getLexema().equals("[")) {
                String idArr = lx;
                Simbolo simArr = buscarSimboloEnAmbito(idArr, mapaSimbolos, amb);

                // Extraer dimensiones entre '[' y ']'
                List<List<Token>> listaIndices = new ArrayList<>();
                int j = i + 1;
                while (j < n && tokens.get(j).getLexema().equals("[")) {
                    int nivel = 1;
                    int nivelPar = 0;
                    j++;
                    List<Token> idxTokens = new ArrayList<>();
                    while (j < n && nivel > 0) {
                        Token tj = tokens.get(j);
                        String lxt = tj.getLexema();
                        if (lxt.equals("(")) nivelPar++;
                        else if (lxt.equals(")")) nivelPar--;
                        else if (lxt.equals("[")) nivel++;
                        else if (lxt.equals("]")) nivel--;

                        if (nivel == 1 && nivelPar == 0 && lxt.equals(",")) {
                            if (!idxTokens.isEmpty()) {
                                listaIndices.add(new ArrayList<>(idxTokens));
                                idxTokens.clear();
                            }
                            j++;
                            continue;
                        }
                        if (nivel > 0) idxTokens.add(tj);
                        j++;
                    }
                    if (!idxTokens.isEmpty()) {
                        listaIndices.add(idxTokens);
                    }
                }

                int numDimsUsadas = listaIndices.size();
                int numDimsDeclaradas = 1;
                List<Integer> limitesDeclarados = new ArrayList<>();
                if (simArr != null) {
                    try {
                        numDimsDeclaradas = Integer.parseInt(simArr.getDimArr());
                    } catch (Exception e) {
                        numDimsDeclaradas = 1;
                    }
                    limitesDeclarados = parsearLimitesDeclarados(simArr.getTarr());
                }

                boolean esArregloDeclarado = (simArr == null)
                        || ("arr".equalsIgnoreCase(simArr.getClase()) || "arreglo".equalsIgnoreCase(simArr.getClase()));
                boolean dimOk = esArregloDeclarado && (numDimsUsadas == numDimsDeclaradas);
                String sitDim = dimOk
                        ? "ACEPT - Dimensiones válidas en el arreglo"
                        : "ERROR - Número incorrecto de dimensiones";

                for (int d = 0; d < listaIndices.size(); d++) {
                    List<Token> tokDim = listaIndices.get(d);
                    // Recursión para arreglos anidados dentro del índice
                    auditarArreglosEnTokens(tokDim, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funcionesAuditadas);

                    registros.add(new RegistroSemantica2(lin, 1030, "AR-DIM", sitDim, idArr, amb));
                    String lexDim = construirCadenaTokens(tokDim);

                    boolean esEntero = evaluarIndiceEsEntero(tokDim, mapaSimbolos, amb);
                    String sitEnt = esEntero
                            ? "ACEPT - Índice de tipo entero"
                            : "ERROR - El índice no es de tipo entero";
                    registros.add(new RegistroSemantica2(lin, 1040, "AR-ENT", sitEnt, lexDim, amb));

                    int limiteDeclarado = (d < limitesDeclarados.size()) ? limitesDeclarados.get(d) : -1;
                    boolean rangoOk = true;
                    if (limiteDeclarado > 0) {
                        Integer valConst = intentarEvaluarConstanteEntera(tokDim, mapaSimbolos, amb);
                        if (valConst != null && (valConst >= limiteDeclarado || valConst < 0)) {
                            rangoOk = false;
                        }
                    }
                    String sitRang = rangoOk
                            ? "ACEPT - Índice dentro del rango permitido"
                            : "ERROR - Índice fuera de los límites del arreglo";
                    registros.add(new RegistroSemantica2(lin, 1050, "AR-RANG", sitRang, lexDim, amb));
                }

                i = j;
                continue;
            }
            i++;
        }
    }

    /**
     * Audita operadores unarios numéricos (~, ++, --) dentro de expresiones (Regla 1070).
     */
    private static void auditarUnariosEnTokens(
            List<Token> tokens,
            int lin,
            int amb,
            List<RegistroSemantica2> registros,
            Map<String, List<Simbolo>> mapaSimbolos) {
        if (tokens == null || tokens.isEmpty()) return;
        int n = tokens.size();
        for (int i = 0; i < n; i++) {
            String lx = tokens.get(i).getLexema();
            if (lx.equals("~") || lx.equals("!") || lx.equals("++") || lx.equals("--")) {
                Token tokOp = (i + 1 < n) ? tokens.get(i + 1) : (i > 0 ? tokens.get(i - 1) : null);
                boolean ok = true;
                if (tokOp != null && !tokOp.getLexema().equals("(") && !tokOp.getLexema().equals("!") && !tokOp.getLexema().equals("~")) {
                    String tipoOp = deducirTipoTokenSimple(tokOp, mapaSimbolos, amb);
                    if (!ValidadorSemantico1.T_VARIANT.equalsIgnoreCase(tipoOp)) {
                        if (lx.equals("!")) {
                            ok = ValidadorSemantico1.T_BOOLEAN.equalsIgnoreCase(tipoOp);
                        } else {
                            ok = esTipoEntero(tipoOp);
                        }
                    }
                }
                registros.add(new RegistroSemantica2(lin, 1070,
                        "UTILIZACION DE UN OPERADOR UNARIO EN UN VALOR NUMERICO",
                        ok ? "ACEPT - Operador unario aplicado sobre valor numérico" : "ERROR - Tipo inválido para operador unario", lx, amb));
            }
        }
    }

    private static boolean esInicioDeclaracion(List<Token> tokens, int idx) {
        String lx = tokens.get(idx).getLexema().toLowerCase();
        if (lx.equals("var") || lx.equals("reg") || lx.equals("def")) return true;
        if (lx.equals("int") || lx.equals("real") || lx.equals("void") || lx.equals("float")) {
            // Checar si el siguiente es un identificador
            if (idx + 1 < tokens.size() && esIdentificadorToken(tokens.get(idx + 1))) {
                return true;
            }
        }
        return false;
    }

    private static boolean lineaTieneVariableNoDeclarada(List<Token> tokens, Map<String, List<Simbolo>> mapa, int amb) {
        for (Token t : tokens) {
            if (esIdentificadorToken(t)) {
                if (buscarSimboloEnAmbito(t.getLexema(), mapa, amb) == null) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean esTipoReal(String t) { return t != null && (t.toLowerCase().startsWith("real") || t.startsWith("$") || t.equals("float") || t.equals("double")); }

    private static boolean esTipoEntero(String tipo) {
        if (tipo == null) return false;
        String s = tipo.trim().toLowerCase();
        return s.startsWith("dec") || s.startsWith("bin") || s.startsWith("oct")
                || s.startsWith("hex") || s.equals("int") || s.equals("entero") || s.startsWith("#");
    }

    private static boolean esTipoCadena(String tipo) {
        if (tipo == null) return false;
        String s = tipo.trim().toLowerCase();
        return s.startsWith("cad") || s.equals("string") || s.startsWith("@");
    }

    // ── Métodos auxiliares de detección léxica y sintáctica ───────────────────────

    private static boolean esDoWhile(List<Token> tokens, int idxWhile) {
        if (idxWhile <= 0) return false;
        int k = idxWhile - 1;
        if (!tokens.get(k).getLexema().equals("}")) return false;

        int nivel = 1;
        k--;
        while (k >= 0 && nivel > 0) {
            String lx = tokens.get(k).getLexema();
            if (lx.equals("}")) nivel++;
            else if (lx.equals("{")) nivel--;

            if (nivel == 0) {
                if (k > 0 && tokens.get(k - 1).getLexema().equalsIgnoreCase("do")) {
                    return true;
                }
            }
            k--;
        }
        return false;
    }

    private static int contarOperadoresBooleanos(List<Token> tokens) {
        if (tokens == null) return 0;
        int count = 0;
        for (Token t : tokens) {
            if (esOperadorBooleano(t.getLexema())) count++;
        }
        return count;
    }

    private static int contarOperacionesReales(List<Token> tokens, Map<String, List<Simbolo>> mapa, int amb) {
        if (tokens == null) return 0;
        int count = 0;
        for (Token t : tokens) {
            String lx = t.getLexema();
            if (lx.equals("/") || lx.equals("//")) count++;
            else if (lx.equals("+") || lx.equals("-") || lx.equals("*")) {
                // Si involucra operando real
                count++;
            }
        }
        return Math.max(1, count);
    }

    private static boolean esOperadorBooleano(String op) {
        if (op == null) return false;
        switch (op) {
            case "<":
            case ">":
            case "<=":
            case ">=":
            case "==":
            case "!=":
            case "<>":
            case "===":
            case "!==":
            case "&&":
            case "||":
            case "!":
                return true;
            default:
                return false;
        }
    }

    private static boolean lineaTieneTipo(List<Token> tokens, int linea, String tipoBuscado, Map<String, List<Simbolo>> mapa, int amb) {
        for (Token t : tokens) {
            if (t.getLinea() == linea && esIdentificadorToken(t)) {
                String tipo = deducirTipoIdentificador(t.getLexema(), mapa, amb);
                if (tipoBuscado.equalsIgnoreCase(tipo)) return true;
            }
        }
        return false;
    }

    private static boolean lineaTieneTipo(List<Token> tokens, String tipoBuscado, Map<String, List<Simbolo>> mapa, int amb) {
        for (Token t : tokens) {
            if (esIdentificadorToken(t)) {
                String tipo = deducirTipoIdentificador(t.getLexema(), mapa, amb);
                if (tipoBuscado.equalsIgnoreCase(tipo)) return true;
            } else if (t.getToken() == -12 && ValidadorSemantico1.T_REAL.equalsIgnoreCase(tipoBuscado)) {
                return true;
            }
        }
        return false;
    }

    private static boolean esAccesoArregloUnico(List<Token> rhs) {
        if (rhs == null || rhs.size() < 4) return false;
        if (!esIdentificadorToken(rhs.get(0)) || !rhs.get(1).getLexema().equals("[")) return false;
        int idx = 1;
        int sz = rhs.size();
        while (idx < sz && rhs.get(idx).getLexema().equals("[")) {
            int niv = 1;
            idx++;
            while (idx < sz && niv > 0) {
                String lx = rhs.get(idx).getLexema();
                if (lx.equals("[")) niv++;
                else if (lx.equals("]")) niv--;
                idx++;
            }
            if (niv != 0) return false;
        }
        return idx == sz;
    }

    private static int getCveAsignacion(String op) {
        if ("=".equals(op) || ":=".equals(op)) return 1020;
        if ("+=".equals(op)) return 1021;
        return 1022; // -=, *=, /=, %=
    }

    private static boolean evaluarEsExpresionLogica(List<Token> exp, Map<String, List<Simbolo>> mapa, int amb) {
        if (exp == null || exp.isEmpty()) return false;

        for (Token t : exp) {
            String lex = t.getLexema();
            if (esOperadorBooleano(lex)) return true;
            if ("true".equalsIgnoreCase(lex) || "false".equalsIgnoreCase(lex)) return true;
            if (lex.startsWith("¡")) return true;
        }

        if (exp.size() == 1) {
            Token t = exp.get(0);
            String tipo = deducirTipoIdentificador(t.getLexema(), mapa, amb);
            return ValidadorSemantico1.T_BOOLEAN.equalsIgnoreCase(tipo);
        }

        return false;
    }

    private static boolean evaluarIndiceEsEntero(List<Token> tokensIndice, Map<String, List<Simbolo>> mapa, int amb) {
        if (tokensIndice == null || tokensIndice.isEmpty()) return false;
        if (tokensIndice.size() >= 3 && tokensIndice.get(0).getLexema().equalsIgnoreCase("pow")
                && tokensIndice.get(1).getLexema().equals("(")) {
            List<Token> firstArg = new ArrayList<>();
            int niv = 0;
            for (int k = 2; k < tokensIndice.size(); k++) {
                String lx = tokensIndice.get(k).getLexema();
                if (lx.equals("(") || lx.equals("[")) niv++;
                else if (lx.equals(")") || lx.equals("]")) {
                    if (niv == 0) break;
                    niv--;
                } else if (lx.equals(",") && niv == 0) {
                    break;
                }
                firstArg.add(tokensIndice.get(k));
            }
            if (!firstArg.isEmpty()) {
                return esTipoEntero(deducirTipoExpresion(firstArg, mapa, amb));
            }
        }
        String tipo = deducirTipoExpresion(tokensIndice, mapa, amb);
        return esTipoEntero(tipo);
    }

    private static Integer intentarEvaluarConstanteEntera(List<Token> tokensIndice, Map<String, List<Simbolo>> mapa, int amb) {
        try {
            if (tokensIndice == null || tokensIndice.isEmpty()) return null;
            if (tokensIndice.size() == 1) {
                return Integer.parseInt(tokensIndice.get(0).getLexema());
            }
            if (tokensIndice.size() == 2 && tokensIndice.get(0).getLexema().equals("-")) {
                return -Integer.parseInt(tokensIndice.get(1).getLexema());
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static boolean esLlamadaAFuncion(List<Token> tokens, int idx) {
        if (idx + 1 >= tokens.size()) return false;
        if (!tokens.get(idx + 1).getLexema().equals("(")) return false;
        if (idx > 0 && tokens.get(idx - 1).getLexema().equalsIgnoreCase("def")) return false;
        if (idx > 1 && tokens.get(idx - 2).getLexema().equalsIgnoreCase("def")) return false;

        String lx = tokens.get(idx).getLexema().toLowerCase();
        // Palabras de control que usan paréntesis
        if (lx.equals("if") || lx.equals("elseif") || lx.equals("while")
                || lx.equals("for") || lx.equals("switch") || lx.equals("return")
                || lx.equals("console.log") || lx.equals("console.read") || lx.equals("main")) {
            return false;
        }
        return true;
    }

    private static int contarArgumentosLlamada(List<Token> tokens, int idxAbrePar) {
        int n = tokens.size();
        int j = idxAbrePar + 1;
        int nivel = 1;
        int comas = 0;
        boolean tieneContenido = false;

        while (j < n && nivel > 0) {
            Token tj = tokens.get(j);
            String lx = tj.getLexema();
            if (lx.equals("(") || lx.equals("[")) nivel++;
            else if (lx.equals(")") || lx.equals("]")) {
                nivel--;
                if (nivel == 0) break;
            }

            if (nivel == 1 && lx.equals(",")) {
                comas++;
            } else if (nivel == 1 && !lx.equals(";") && !lx.trim().isEmpty()) {
                tieneContenido = true;
            }
            j++;
        }

        if (!tieneContenido) return 0;
        return comas + 1;
    }

    private static Simbolo buscarSimboloFuncion(String nombre, Map<String, List<Simbolo>> mapa) {
        if (nombre == null || mapa == null) return null;
        // 1. Búsqueda directa por id
        List<Simbolo> lista = mapa.get(nombre);
        if (lista != null) {
            for (Simbolo s : lista) {
                if ("fun".equalsIgnoreCase(s.getClase()) || "proc".equalsIgnoreCase(s.getClase())
                        || (s.getNoPar() != null && !"-".equals(s.getNoPar()))) {
                    return s;
                }
            }
        }
        // 2. Búsqueda sin prefijos de tipo (ej. fun1 vs #Dfun1)
        for (Map.Entry<String, List<Simbolo>> entry : mapa.entrySet()) {
            String k = entry.getKey();
            if (k.equalsIgnoreCase(nombre) || k.endsWith(nombre) || nombre.endsWith(k)) {
                for (Simbolo s : entry.getValue()) {
                    if ("fun".equalsIgnoreCase(s.getClase()) || "proc".equalsIgnoreCase(s.getClase())
                            || (s.getNoPar() != null && !"-".equals(s.getNoPar()))) {
                        return s;
                    }
                }
            }
        }
        return null;
    }

    private static Integer obtenerAridadFuncionPredefinida(String nombre) {
        if (nombre == null) return null;
        String s = nombre.trim().toLowerCase();
        switch (s) {
            case "sqrt":
            case "strlen":
            case "sin":
            case "cos":
            case "tan":
            case "chr":
            case "pred":
            case "succ":
            case "inc":
            case "dec":
            case "sqr":
                return 1;
            case "pow":
            case "sqrtv":
            case "copy":
            case "str":
                return 2;
            case "val":
                return 3;
            case "clear":
                return 0;
            default:
                return null;
        }
    }

    private static List<Integer> parsearLimitesDeclarados(String tarr) {
        List<Integer> res = new ArrayList<>();
        if (tarr == null || tarr.trim().isEmpty() || "-".equals(tarr)) return res;
        String[] partes = tarr.split(",");
        for (String p : partes) {
            try {
                res.add(Integer.parseInt(p.trim()));
            } catch (Exception ignored) {}
        }
        return res;
    }

    private static String deducirTipoTokenSimple(Token t, Map<String, List<Simbolo>> mapa, int amb) {
        if (t == null) return ValidadorSemantico1.T_DEC;
        String lx = t.getLexema();
        if (lx == null || lx.isEmpty()) return ValidadorSemantico1.T_DEC;

        // Deducción directa por sintaxis del literal
        if (lx.startsWith("\"") || lx.startsWith("'")) return ValidadorSemantico1.T_CADENA;
        if (lx.equalsIgnoreCase("true") || lx.equalsIgnoreCase("false")) return ValidadorSemantico1.T_BOOLEAN;
        if (lx.matches("(?i)^[01]+b$") || lx.matches("(?i)^0b[01]+$") || lx.matches("(?i)^xb[01]+$")) return ValidadorSemantico1.T_BIN;
        if (lx.matches("(?i)^0c[0-7]+$") || lx.matches("(?i)^[0-7]+[co]$") || lx.matches("(?i)^xo[0-7]+$")) return ValidadorSemantico1.T_OCT;
        if (lx.matches("(?i)^0x[0-9a-f]+$") || lx.matches("(?i)^[0-9a-f]+h$") || lx.matches("(?i)^xl[0-9a-f]+$")) return ValidadorSemantico1.T_HEX;
        if (lx.matches("^[0-9]+$")) return ValidadorSemantico1.T_DEC;
        if (lx.matches("^[0-9]+\\.[0-9]+$")) return ValidadorSemantico1.T_REAL;

        int tok = t.getToken();
        if (tok == -12) return ValidadorSemantico1.T_REAL;
        if (tok == -5 || tok == -6) return ValidadorSemantico1.T_CADENA;
        if (tok == -90 || tok == -91) return ValidadorSemantico1.T_BOOLEAN;
        if (tok == -13 || tok == -14) return ValidadorSemantico1.T_EXP;
        if (tok == -7) return ValidadorSemantico1.T_BIN;
        if (tok == -8) return ValidadorSemantico1.T_OCT;
        if (tok == -9) return ValidadorSemantico1.T_HEX;
        if (tok == -11) return ValidadorSemantico1.T_DEC;

        if (esIdentificadorToken(t)) {
            return deducirTipoIdentificador(lx, mapa, amb);
        }
        return ValidadorSemantico1.T_DEC;
    }

    /**
     * Devuelve los tokens de nivel superior de una expresión, omitiendo los argumentos
     * internos de llamadas a funciones id(...) / func(...) y los índices de arreglos [...].
     */
    public static List<Token> filtrarTokensTopLevel(List<Token> exp) {
        List<Token> res = new ArrayList<>();
        if (exp == null) return res;
        int sz = exp.size();
        for (int k = 0; k < sz; k++) {
            Token tk = exp.get(k);
            String lx = tk.getLexema();
            if ((esIdentificadorToken(tk) || esFuncionPredefinida(lx))
                    && k + 1 < sz && exp.get(k + 1).getLexema().equals("(")) {
                res.add(tk);
                int niv = 1;
                k += 2;
                while (k < sz && niv > 0) {
                    String s = exp.get(k).getLexema();
                    if (s.equals("(")) niv++;
                    else if (s.equals(")")) niv--;
                    if (niv > 0) k++;
                }
            } else if (lx.equals("[")) {
                int niv = 1;
                k++;
                while (k < sz && niv > 0) {
                    String s = exp.get(k).getLexema();
                    if (s.equals("[")) niv++;
                    else if (s.equals("]")) niv--;
                    if (niv > 0) k++;
                }
            } else {
                res.add(tk);
            }
        }
        return res;
    }

    private static String deducirTipoExpresion(List<Token> exp, Map<String, List<Simbolo>> mapa, int amb) {
        if (exp == null || exp.isEmpty()) return ValidadorSemantico1.T_DEC;

        List<Token> top = filtrarTokensTopLevel(exp);
        if (top.isEmpty()) top = exp;

        if (top.size() == 1) {
            Token u = top.get(0);
            String lx = u.getLexema();
            if (esFuncionPredefinida(lx)) return obtenerTipoRetornoPredefinida(lx);
            if (lx.startsWith("T")) return deducirTipoIdentificador(lx, mapa, amb);
            if (lx.matches("(?i)^[01]+b$") || lx.matches("(?i)^0b[01]+$") || lx.matches("(?i)^xb[01]+$")) return ValidadorSemantico1.T_BIN;
            if (lx.matches("(?i)^0c[0-7]+$") || lx.matches("(?i)^[0-7]+[co]$") || lx.matches("(?i)^xo[0-7]+$")) return ValidadorSemantico1.T_OCT;
            if (lx.matches("(?i)^0x[0-9a-f]+$") || lx.matches("(?i)^[0-9a-f]+h$") || lx.matches("(?i)^xl[0-9a-f]+$")) return ValidadorSemantico1.T_HEX;
            return deducirTipoTokenSimple(u, mapa, amb);
        }

        // Detectar si hay operación entre tipos incompatibles (ej. Entero / Cadena)
        boolean tieneCadena = false;
        boolean tieneEntero = false;
        boolean tieneOpArit = false;
        boolean tieneVarNoDec = false;

        for (Token t : top) {
            String lx = t.getLexema();
            if (lx.equals("+") || lx.equals("-") || lx.equals("*") || lx.equals("/") || lx.equals("%")) {
                tieneOpArit = true;
            }
            if (t.getToken() == -5 || t.getToken() == -6 || lx.startsWith("\"") || lx.startsWith("'")) {
                tieneCadena = true;
            } else if (esIdentificadorToken(t) || lx.startsWith("T")) {
                if (lx.startsWith("T")) {
                    String tipoT = deducirTipoIdentificador(lx, mapa, amb);
                    if (esTipoEntero(tipoT)) tieneEntero = true;
                    if (esTipoCadena(tipoT)) tieneCadena = true;
                    continue;
                }
                if (esFuncionPredefinida(lx)) {
                    String ret = obtenerTipoRetornoPredefinida(lx);
                    if (esTipoEntero(ret)) tieneEntero = true;
                    if (esTipoCadena(ret)) tieneCadena = true;
                    continue;
                }
                Simbolo s = buscarSimboloEnAmbito(lx, mapa, amb);
                if (s == null) {
                    tieneVarNoDec = true;
                } else {
                    String tipo = normalizarTipo(s.getTipo());
                    if (esTipoEntero(tipo)) tieneEntero = true;
                    if (esTipoCadena(tipo)) tieneCadena = true;
                }
            } else if (t.getToken() == -11 || lx.matches("^[0-9]+$")) {
                tieneEntero = true;
            }
        }

        if (tieneOpArit && ((tieneCadena && tieneEntero) || tieneVarNoDec)) {
            return ValidadorSemantico1.T_VARIANT;
        }

        // Si la expresión contiene operadores de comparación relacional o lógicos, es de tipo Booleano
        for (Token t : top) {
            String lx = t.getLexema();
            if (lx.equals("<") || lx.equals(">") || lx.equals("<=") || lx.equals(">=")
                    || lx.equals("==") || lx.equals("!=") || lx.equals("&&") || lx.equals("||")) {
                return ValidadorSemantico1.T_BOOLEAN;
            }
        }

        boolean tieneReal = false;
        boolean tieneBool = false;
        boolean tieneExp = false;
        boolean tieneBin = false;
        boolean tieneOct = false;
        boolean tieneHex = false;

        for (Token t : top) {
            String lex = t.getLexema();
            if (t.getToken() == -12) tieneReal = true;
            else if (t.getToken() == -5 || t.getToken() == -6) tieneCadena = true;
            else if (t.getToken() == -90 || t.getToken() == -91) tieneBool = true;
            else if (t.getToken() == -13 || t.getToken() == -14) tieneExp = true;
            else if (lex.matches("(?i)^[01]+b$") || lex.matches("(?i)^0b[01]+$") || lex.matches("(?i)^xb[01]+$")) tieneBin = true;
            else if (lex.matches("(?i)^0c[0-7]+$") || lex.matches("(?i)^[0-7]+[co]$") || lex.matches("(?i)^xo[0-7]+$")) tieneOct = true;
            else if (lex.matches("(?i)^0x[0-9a-f]+$") || lex.matches("(?i)^[0-9a-f]+h$") || lex.matches("(?i)^xl[0-9a-f]+$")) tieneHex = true;
            else if (esIdentificadorToken(t) || lex.startsWith("T")) {
                String tipoId = deducirTipoIdentificador(lex, mapa, amb);
                if (ValidadorSemantico1.T_REAL.equalsIgnoreCase(tipoId)) tieneReal = true;
                if (ValidadorSemantico1.T_CADENA.equalsIgnoreCase(tipoId)) tieneCadena = true;
                if (ValidadorSemantico1.T_BOOLEAN.equalsIgnoreCase(tipoId)) tieneBool = true;
                if (ValidadorSemantico1.T_EXP.equalsIgnoreCase(tipoId)) tieneExp = true;
                if (ValidadorSemantico1.T_BIN.equalsIgnoreCase(tipoId)) tieneBin = true;
                if (ValidadorSemantico1.T_OCT.equalsIgnoreCase(tipoId)) tieneOct = true;
                if (ValidadorSemantico1.T_HEX.equalsIgnoreCase(tipoId)) tieneHex = true;
            }
        }

        if (tieneCadena) return ValidadorSemantico1.T_CADENA;
        if (tieneBool) return ValidadorSemantico1.T_BOOLEAN;
        if (tieneExp) return ValidadorSemantico1.T_EXP;
        if (tieneReal) return ValidadorSemantico1.T_REAL;
        if (tieneBin) return ValidadorSemantico1.T_BIN;
        if (tieneOct) return ValidadorSemantico1.T_OCT;
        if (tieneHex) return ValidadorSemantico1.T_HEX;
        return ValidadorSemantico1.T_DEC;
    }

    private static String deducirTipoIdentificador(String id, Map<String, List<Simbolo>> mapa, int amb) {
        if (id == null) return ValidadorSemantico1.T_DEC;
        if (id.startsWith("TDec")) return ValidadorSemantico1.T_DEC;
        if (id.startsWith("TBin")) return ValidadorSemantico1.T_BIN;
        if (id.startsWith("TOct")) return ValidadorSemantico1.T_OCT;
        if (id.startsWith("THex")) return ValidadorSemantico1.T_HEX;
        if (id.startsWith("TReal")) return ValidadorSemantico1.T_REAL;
        if (id.startsWith("Texp")) return ValidadorSemantico1.T_EXP;
        if (id.startsWith("TCadena")) return ValidadorSemantico1.T_CADENA;
        if (id.startsWith("TBoolean")) return ValidadorSemantico1.T_BOOLEAN;
        if (id.equals("TVoid")) return "void";

        if (esFuncionPredefinida(id)) {
            return obtenerTipoRetornoPredefinida(id);
        }

        Simbolo s = buscarSimboloEnAmbito(id, mapa, amb);
        if (s != null && s.getTipo() != null) {
            return normalizarTipo(s.getTipo());
        }
        return normalizarTipo(Simbolo.deducirTipo(id));
    }

    static Simbolo buscarSimboloEnAmbito(String id, Map<String, List<Simbolo>> mapa, int ambActual) {
        if (id == null || mapa == null) return null;
        List<Simbolo> lista = mapa.get(id);
        if (lista == null || lista.isEmpty()) {
            for (Map.Entry<String, List<Simbolo>> entry : mapa.entrySet()) {
                String k = entry.getKey();
                if (k.equalsIgnoreCase(id)) {
                    lista = entry.getValue();
                    break;
                }
            }
        }
        if (lista == null || lista.isEmpty()) return null;

        Simbolo mejor = null;
        for (Simbolo s : lista) {
            if (s.getAmbito() == ambActual) return s;
            if (s.getAmbito() <= ambActual) {
                if (mejor == null || s.getAmbito() > mejor.getAmbito()) {
                    mejor = s;
                }
            }
        }
        return mejor;
    }

    private static String normalizarTipo(String t) {
        if (t == null) return ValidadorSemantico1.T_DEC;
        String s = t.trim().toLowerCase();
        if (s.startsWith("bin")) return ValidadorSemantico1.T_BIN;
        if (s.startsWith("dec") || s.equals("int") || s.equals("entero")) return ValidadorSemantico1.T_DEC;
        if (s.startsWith("oct")) return ValidadorSemantico1.T_OCT;
        if (s.startsWith("hex")) return ValidadorSemantico1.T_HEX;
        if (s.startsWith("real") || s.startsWith("float") || s.startsWith("double")) return ValidadorSemantico1.T_REAL;
        if (s.startsWith("exp")) return ValidadorSemantico1.T_EXP;
        if (s.startsWith("cad") || s.startsWith("str")) return ValidadorSemantico1.T_CADENA;
        if (s.startsWith("bool")) return ValidadorSemantico1.T_BOOLEAN;
        if (s.startsWith("var")) return ValidadorSemantico1.T_VARIANT;
        return ValidadorSemantico1.T_DEC;
    }

    static boolean esIdentificadorToken(Token t) {
        if (t == null) return false;
        String lx = t.getLexema();
        if (lx == null || lx.isEmpty()) return false;
        if (PalabrasReservadas.esPalabraReservada(lx)) return false;
        String lxLower = lx.toLowerCase();
        if (lxLower.equals("console") || lxLower.equals("console.log") || lxLower.equals("console.read")
                || lxLower.equals("log") || lxLower.equals("read") || lxLower.equals("write")
                || lxLower.equals("print") || lxLower.equals("println") || lxLower.equals("system")
                || lxLower.equals("out") || lxLower.equals("main")) {
            return false;
        }
        int tok = t.getToken();
        if (tok == -72) return true;
        if (tok >= -100 && tok <= -73) return true;
        char c0 = lx.charAt(0);
        if (c0 == '#') return lx.length() > 1;
        return c0 == '$' || c0 == '@' || c0 == '¿' || c0 == '¡'
                || Character.isLetter(c0) || c0 == '_';
    }

    static String construirCadenaTokens(List<Token> tokens) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < tokens.size(); i++) {
            if (i > 0) sb.append(" ");
            sb.append(tokens.get(i).getLexema());
        }
        return sb.toString();
    }

    private static Map<Integer, Integer> calcularAmbitosPorLinea(List<Token> tokens, List<RegistroAmbito> regAmbitos) {
        Map<Integer, Integer> mapa = new HashMap<>();
        if (tokens == null || tokens.isEmpty()) return mapa;

        Deque<Integer> stack = new ArrayDeque<>();
        stack.push(0); // Ámbito 0 global siempre en la base de la pila

        List<RegistroAmbito> regsOrdenados = new ArrayList<>();
        if (regAmbitos != null) {
            regsOrdenados.addAll(regAmbitos);
            regsOrdenados.sort(Comparator.comparingInt(RegistroAmbito::getLinea));
        }
        int nReg = regsOrdenados.size();
        int idxReg = 0;

        for (Token t : tokens) {
            int lin = t.getLinea();
            int ambOpenedOnLine = -1;
            while (idxReg < nReg && regsOrdenados.get(idxReg).getLinea() <= lin) {
                RegistroAmbito ra = regsOrdenados.get(idxReg);
                if (ra.esCreacion()) {
                    stack.push(ra.getIdAmbito());
                    if (ra.getLinea() == lin) ambOpenedOnLine = ra.getIdAmbito();
                } else {
                    // Salida del ámbito ra.getIdAmbito()
                    if (stack.size() > 1) {
                        stack.remove(ra.getIdAmbito());
                    }
                }
                idxReg++;
            }
            int ambActual = stack.isEmpty() ? 0 : stack.peek();
            mapa.putIfAbsent(lin, (ambOpenedOnLine != -1 && ambActual != ambOpenedOnLine) ? ambOpenedOnLine : ambActual);
        }
        return mapa;
    }

    // ── 3. EXPORTACIÓN A TXT ──
    public static boolean exportarATexto(List<RegistroSemantica2> lista, File archivoDestino) {
        if (archivoDestino == null) return false;
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(archivoDestino), StandardCharsets.UTF_8))) {
            if (lista == null || lista.isEmpty()) {
                pw.println("No hay registros de Semántica 2.");
                return true;
            }

            int wLin = "LÍNEA".length();
            int wReg = "REGLA".length();
            int wSit = "SITUACIÓN".length();
            int wLex = "LEXEMA".length();
            int wAmb = "ÁMBITO".length();

            for (RegistroSemantica2 r : lista) {
                wLin = Math.max(wLin, ("Línea " + r.getLinea()).length());
                wReg = Math.max(wReg, r.getReglaStr().length());
                wSit = Math.max(wSit, r.getSituacion().length());
                wLex = Math.max(wLex, r.getLexema().length());
                wAmb = Math.max(wAmb, String.valueOf(r.getAmbito()).length());
            }

            int totalAncho = wLin + wReg + wSit + wLex + wAmb + 12;
            StringBuilder sep = new StringBuilder();
            for (int k = 0; k < totalAncho; k++) sep.append("-");
            String lineaSeparadora = sep.toString();

            String fmt = String.format("%%-%ds | %%-%ds | %%-%ds | %%-%ds | %%-%ds%%n",
                    wLin, wReg, wSit, wLex, wAmb);
            pw.println("Avance 3");
            pw.println(lineaSeparadora);
            pw.printf(fmt, "LÍNEA", "REGLA", "SITUACIÓN", "LEXEMA", "ÁMBITO");
            pw.println(lineaSeparadora);

            for (RegistroSemantica2 reg : lista) {
                pw.printf(fmt,
                        "Línea " + reg.getLinea(),
                        reg.getReglaStr(),
                        reg.getSituacion(),
                        reg.getLexema(),
                        String.valueOf(reg.getAmbito()));
            }

            pw.println(lineaSeparadora);
            return true;
        } catch (IOException e) {
            System.err.println("Error al exportar Semántica 2 a TXT: " + e.getMessage());
            return false;
        }
    }

    // ── MÉTODOS AUXILIARES PARA REGLAS 11, 12, 13, 14, 15, 16 ──

    private static class SubprogramaActivo {
        final String nombre;
        final String tipoRetorno;
        final boolean esProcedimiento;
        final int lineaDef;
        final int ambito;
        int llavesAbiertas = 0;
        boolean tieneReturn = false;
        boolean tieneReturnConValor = false;

        SubprogramaActivo(String nombre, String tipoRetorno, boolean esProcedimiento, int lineaDef, int ambito) {
            this.nombre = nombre;
            this.tipoRetorno = tipoRetorno;
            this.esProcedimiento = esProcedimiento;
            this.lineaDef = lineaDef;
            this.ambito = ambito;
        }
    }

    private static boolean esIdentificadorTipado(String id) {
        if (id == null || id.isEmpty()) return false;
        char c = id.charAt(0);
        return c == '#' || c == '$' || c == '@' || c == '¿' || c == '\u00bf' || c == '¡' || c == '\u00a1';
    }

    private static List<List<Token>> extraerArgumentosLlamada(List<Token> tokens, int idxAbrePar) {
        List<List<Token>> args = new ArrayList<>();
        int n = tokens.size();
        int j = idxAbrePar + 1;
        int nivel = 1;
        List<Token> actual = new ArrayList<>();

        while (j < n && nivel > 0) {
            Token tj = tokens.get(j);
            String lx = tj.getLexema();
            if (lx.equals("(") || lx.equals("[")) {
                nivel++;
                actual.add(tj);
            } else if (lx.equals(")") || lx.equals("]")) {
                nivel--;
                if (nivel == 0) {
                    if (!actual.isEmpty()) {
                        args.add(new ArrayList<>(actual));
                    }
                    break;
                }
                actual.add(tj);
            } else if (nivel == 1 && lx.equals(",")) {
                args.add(new ArrayList<>(actual));
                actual.clear();
            } else {
                actual.add(tj);
            }
            j++;
        }
        return args;
    }

    private static List<Simbolo> obtenerParametrosFormales(String nomFun, List<Simbolo> simbolos) {
        List<Simbolo> params = new ArrayList<>();
        if (nomFun == null || simbolos == null) return params;

        String nomLimpio = nomFun.replaceAll("^[#$@¿¡\u00bf\u00a1]", "");

        for (Simbolo s : simbolos) {
            if ("par".equalsIgnoreCase(s.getClase())) {
                String tparr = s.getTParr();
                if (tparr != null && !"-".equals(tparr)) {
                    String tparrLimpio = tparr.replaceAll("^[#$@¿¡\u00bf\u00a1]", "");
                    if (tparr.equalsIgnoreCase(nomFun) || tparrLimpio.equalsIgnoreCase(nomLimpio)) {
                        params.add(s);
                    }
                }
            }
        }

        params.sort((p1, p2) -> {
            int n1 = 0, n2 = 0;
            try { n1 = Integer.parseInt(p1.getNoPar()); } catch (Exception ignored) {}
            try { n2 = Integer.parseInt(p2.getNoPar()); } catch (Exception ignored) {}
            return Integer.compare(n1, n2);
        });

        return params;
    }

    private static List<String> obtenerTiposParametrosPredefinidos(String nombre) {
        if (nombre == null) return null;
        switch (nombre.toLowerCase()) {
            case "sqrt":
            case "sin":
            case "cos":
            case "tan":
                return Collections.singletonList(ValidadorSemantico1.T_REAL);
            case "pow":
            case "sqrtv":
                return Arrays.asList(ValidadorSemantico1.T_REAL, ValidadorSemantico1.T_REAL);
            case "strlen":
                return Collections.singletonList(ValidadorSemantico1.T_CADENA);
            case "chr":
            case "inc":
            case "dec":
            case "pred":
            case "succ":
            case "sqr":
                return Collections.singletonList(ValidadorSemantico1.T_DEC);
            case "concat":
            case "copy":
                return Arrays.asList(ValidadorSemantico1.T_CADENA, ValidadorSemantico1.T_CADENA);
            default:
                return null;
        }
    }

    private static int procesarLlamadaAFuncion(
            List<Token> tv,
            int idxNomFun,
            String nomFun,
            int idxParAbre,
            int lin,
            int amb,
            List<RegistroSemantica2> registros,
            Map<String, List<Simbolo>> mapaSimbolos,
            List<Simbolo> simbolos,
            int[] cntUndeclared,
            ValidadorSemantico3.ContadoresTemporales countersSem3) {

        int n = tv.size();

        // Si es función predefinida de Semántica 3, evaluarla con el catálogo oficial
        ValidadorSemantico3.DefinicionFuncion defPredef = ValidadorSemantico3.obtener(nomFun);
        if (defPredef != null) {
            int j = idxParAbre + 1;
            int nivelP = 1;
            while (j < n && nivelP > 0) {
                Token tj = tv.get(j);
                if (tj.getLexema().equals("(")) nivelP++;
                else if (tj.getLexema().equals(")")) nivelP--;
                j++;
            }
            List<Token> callTokens = new ArrayList<>(tv.subList(idxNomFun, j));
            ValidadorSemantico3.procesarExpresionPredefinidas(callTokens, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null);
            if (j < n && tv.get(j).getLexema().equals(";")) j++;
            return j;
        }

        // 1. Auditar el nombre de la función invocada (Regla 10: 1100)
        emitirRegla10(registros, lin, nomFun, mapaSimbolos, amb, cntUndeclared);

        List<List<Token>> listaArgs = extraerArgumentosLlamada(tv, idxParAbre);
        int cantArgs = listaArgs.size();

        // Auditar llamadas anidadas, arreglos, unarios, predefinidas e identificadores dentro de cada argumento
        for (int k = 0; k < cantArgs; k++) {
            List<Token> tokArg = listaArgs.get(k);
            List<String> funAudArg = new ArrayList<>();
            tokArg = procesarLlamadasUsuarioEnTokens(tokArg, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudArg);
            auditarArreglosEnTokens(tokArg, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, funAudArg);
            auditarUnariosEnTokens(tokArg, lin, amb, registros, mapaSimbolos);
            tokArg = ValidadorSemantico3.procesarExpresionPredefinidas(tokArg, lin, amb, registros, mapaSimbolos, simbolos, cntUndeclared, countersSem3, null);
            listaArgs.set(k, tokArg);
            for (Token tj : tokArg) {
                if (tj.getToken() != -999 && esIdentificadorUsuario(tj.getLexema())) {
                    emitirRegla10(registros, tj.getLinea(), tj.getLexema(), mapaSimbolos, amb, cntUndeclared);
                }
            }
        }

        // Determinar índice de cierre del paréntesis de la llamada
        int j = idxParAbre + 1;
        int nivelP = 1;
        while (j < n && nivelP > 0) {
            Token tj = tv.get(j);
            if (tj.getLexema().equals("(")) nivelP++;
            else if (tj.getLexema().equals(")")) nivelP--;
            j++;
        }

        Simbolo simFun = buscarSimboloFuncion(nomFun, mapaSimbolos);
        Integer esperados = null;
        if (simFun != null && simFun.getNoPar() != null && !"-".equals(simFun.getNoPar())) {
            try {
                esperados = (int) Double.parseDouble(simFun.getNoPar());
            } catch (Exception ignored) {}
        }
        if (esperados == null) {
            esperados = obtenerAridadFuncionPredefinida(nomFun);
        }

        List<Simbolo> paramsFormales = obtenerParametrosFormales(nomFun, simbolos);
        List<String> tiposPredef = (paramsFormales.isEmpty()) ? obtenerTiposParametrosPredefinidos(nomFun) : null;
        int totalFormales = (esperados != null) ? esperados : (!paramsFormales.isEmpty() ? paramsFormales.size() : (tiposPredef != null ? tiposPredef.size() : 0));

        // 2. Evaluar argumento por argumento en pares (Regla 15 y Regla 16)
        for (int k = 0; k < cantArgs; k++) {
            List<Token> argToks = listaArgs.get(k);
            String strArg = construirCadenaTokens(argToks);

            if (k < totalFormales) {
                // El parámetro existe: Regla 15 Acept
                registros.add(new RegistroSemantica2(lin, 1150, "PARAMETROS DECLARADOS",
                        "ACEPT - Parámetro declarado", nomFun, amb));

                // Obtener parámetro formal y comparar tipos: Regla 16
                String nomFormal = "p" + (k + 1);
                String tipoEsperado = ValidadorSemantico1.T_DEC;
                if (!paramsFormales.isEmpty() && k < paramsFormales.size()) {
                    Simbolo pf = paramsFormales.get(k);
                    nomFormal = pf.getId();
                    tipoEsperado = normalizarTipo(pf.getTipo());
                } else if (tiposPredef != null && k < tiposPredef.size()) {
                    tipoEsperado = tiposPredef.get(k);
                }

                String tipoArg = deducirTipoExpresion(argToks, mapaSimbolos, amb);
                boolean compatible = ValidadorSemantico1.esAsignacionCompatible(tipoEsperado, tipoArg);

                String valorArg = strArg;
                if (argToks.size() > 1) {
                    if (esTipoEntero(tipoArg)) {
                        valorArg = "TD1";
                    } else if (ValidadorSemantico1.T_BOOLEAN.equalsIgnoreCase(tipoArg) || (tipoArg != null && tipoArg.toLowerCase().startsWith("bool"))) {
                        valorArg = "TB1";
                    } else if (esTipoReal(tipoArg)) {
                        valorArg = "TR1";
                    } else if (esTipoCadena(tipoArg)) {
                        valorArg = "TC1";
                    }
                }

                String lexTipo = nomFormal + " = " + valorArg;
                if (compatible) {
                    registros.add(new RegistroSemantica2(lin, 1160, "PARAMETROS DE TIPO",
                            "ACEPT - Tipo de parámetro compatible (" + tipoEsperado + ")", lexTipo, amb));
                } else {
                    registros.add(new RegistroSemantica2(lin, 1160, "PARAMETROS DE TIPO",
                            "ERROR - Incompatibilidad en parámetro (esperado " + tipoEsperado + ", recibido " + tipoArg + ")", lexTipo, amb));
                }
            } else {
                // Argumento excedente: Regla 15 Error (no se evalúa la 1160)
                registros.add(new RegistroSemantica2(lin, 1150, "PARAMETROS DECLARADOS",
                        "ERROR - Parámetro no declarado (exceso de argumentos)", nomFun, amb));
            }
        }

        // Si faltaron argumentos por enviar: emitir Regla 15 Error al final
        if (esperados != null && cantArgs < esperados) {
            registros.add(new RegistroSemantica2(lin, 1150, "PARAMETROS DECLARADOS",
                    "ERROR - Cantidad de parámetros insuficiente (enviados " + cantArgs + ", declarados " + esperados + ")", nomFun, amb));
        }

        if (j < n && tv.get(j).getLexema().equals(";")) j++;
        return j;
    }

    public static boolean esFuncionPredefinida(String id) {
        if (id == null) return false;
        String s = id.toLowerCase();
        return s.equals("clear") || s.equals("chr") || s.equals("concat") || s.equals("copy") ||
               s.equals("cos") || s.equals("dec") || s.equals("inc") || s.equals("pow") ||
               s.equals("pred") || s.equals("sin") || s.equals("sqr") || s.equals("sqrt") ||
               s.equals("sqrtv") || s.equals("str") || s.equals("strlen") || s.equals("succ") ||
               s.equals("tan") || s.equals("val") || s.equals("isbool") || s.equals("len");
    }

    public static String obtenerTipoRetornoPredefinida(String id) {
        if (id == null) return ValidadorSemantico1.T_DEC;
        String s = id.toLowerCase();
        if (s.equals("strlen") || s.equals("dec") || s.equals("inc") || s.equals("pred") || s.equals("succ") || s.equals("val") || s.equals("len")) {
            return ValidadorSemantico1.T_DEC;
        }
        if (s.equals("chr") || s.equals("concat") || s.equals("copy")) {
            return ValidadorSemantico1.T_CADENA;
        }
        if (s.equals("cos") || s.equals("sin") || s.equals("tan")) {
            return ValidadorSemantico1.T_REAL;
        }
        if (s.equals("sqr") || s.equals("sqrt") || s.equals("sqrtv") || s.equals("pow")) {
            return ValidadorSemantico1.T_EXP;
        }
        if (s.equals("isbool") || s.equals("str")) {
            return ValidadorSemantico1.T_BOOLEAN;
        }
        if (s.equals("clear")) {
            return "void";
        }
        return ValidadorSemantico1.T_DEC;
    }

}
