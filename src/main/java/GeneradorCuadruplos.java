import java.util.*;

public class GeneradorCuadruplos {

    public static class ResultadoCuadruplos {
        private final List<Cuadruplo> cuadruplos;
        private final Map<Integer, ConteoAmbitoCI> conteosPorAmbito;
        private final ConteoAmbitoCI total;

        public ResultadoCuadruplos(List<Cuadruplo> cuadruplos, Map<Integer, ConteoAmbitoCI> conteosPorAmbito, ConteoAmbitoCI total) {
            this.cuadruplos = cuadruplos;
            this.conteosPorAmbito = conteosPorAmbito;
            this.total = total;
        }

        public List<Cuadruplo> getCuadruplos() { return cuadruplos; }
        public Map<Integer, ConteoAmbitoCI> getConteosPorAmbito() { return conteosPorAmbito; }
        public ConteoAmbitoCI getTotal() { return total; }
    }

    private final List<Token> tokens;
    private final List<Simbolo> simbolos;
    private final List<RegistroAmbito> regAmbitos;
    private final Map<Integer, Integer> mapaAmbitosPorLinea;
    private final Map<String, List<Simbolo>> mapaSimbolos;

    private final List<Cuadruplo> listaCuadruplos = new ArrayList<>();
    private final Map<Integer, ConteoAmbitoCI> conteosPorAmbito = new LinkedHashMap<>();

    // Contadores correlativos de Temporales tipados (1-based)
    private int cntTBin = 1;
    private int cntTDec = 1;
    private int cntTOct = 1;
    private int cntTHex = 1;
    private int cntTReal = 1;
    private int cntTExp = 1;
    private int cntTCadena = 1;
    private int cntTBoolean = 1;

    // Contadores correlativos de Etiquetas tipadas (1-based)
    private int cntIfE = 1;
    private int cntForE = 1;
    private int cntWhiE = 1;
    private int cntDoE = 1;
    private int cntSwitchE = 1;

    private int maxAmbito = 0;
    private int ultimaLinea = 1;
    private int ultimoAmbito = 0;
    private String funcionActiva = null;
    private final Set<String> funcionesRetornoContadas = new HashSet<>();

    public GeneradorCuadruplos(List<Token> tokens, List<Simbolo> simbolos, List<RegistroAmbito> regAmbitos) {
        this.tokens = tokens != null ? tokens : Collections.emptyList();
        this.simbolos = simbolos != null ? simbolos : Collections.emptyList();
        this.regAmbitos = regAmbitos != null ? regAmbitos : Collections.emptyList();

        this.mapaSimbolos = new HashMap<>();
        for (Simbolo s : this.simbolos) {
            this.mapaSimbolos.computeIfAbsent(s.getId(), k -> new ArrayList<>()).add(s);
            if (s.getAmbito() > this.maxAmbito) {
                this.maxAmbito = s.getAmbito();
            }
        }
        if (regAmbitos != null) {
            for (RegistroAmbito ra : regAmbitos) {
                if (ra.getIdAmbito() > this.maxAmbito) {
                    this.maxAmbito = ra.getIdAmbito();
                }
            }
        }

        this.mapaAmbitosPorLinea = calcularAmbitosPorLinea(this.tokens, this.regAmbitos);

        for (int a = 0; a <= maxAmbito; a++) {
            conteosPorAmbito.put(a, new ConteoAmbitoCI(a));
        }
    }

    public static ResultadoCuadruplos generar(List<Token> tokens, List<Simbolo> simbolos, List<RegistroAmbito> regAmbitos) {
        GeneradorCuadruplos gen = new GeneradorCuadruplos(tokens, simbolos, regAmbitos);
        return gen.procesar();
    }

    public ResultadoCuadruplos procesar() {
        List<Token> tv = new ArrayList<>();
        for (Token t : tokens) {
            if (t.getToken() != -1 && t.getToken() != -2) {
                tv.add(t);
            }
        }

        procesarBloqueSentencias(tv, 0, tv.size());

        // Calcular fila de totales
        ConteoAmbitoCI total = new ConteoAmbitoCI(-1);
        for (ConteoAmbitoCI c : conteosPorAmbito.values()) {
            total.acumular(c);
        }

        return new ResultadoCuadruplos(listaCuadruplos, conteosPorAmbito, total);
    }

    private void procesarBloqueSentencias(List<Token> tv, int inicio, int fin) {
        int i = inicio;
        while (i < fin) {
            Token t = tv.get(i);
            int lin = t.getLinea();
            int amb = getAmbito(lin);
            this.ultimaLinea = lin;
            this.ultimoAmbito = amb;
            String lex = t.getLexema();
            String lexLower = lex.toLowerCase();

            // Saltar palabras delimitadoras sueltas
            if (lex.equals(";") || lex.equals(",") || lex.equals("{") || lex.equals("}") ||
                lexLower.equals("inicio") || lexLower.equals("fin")) {
                i++;
                continue;
            }

            // Saltar declaraciones puras de variables y constantes top-level (fuera de def/main)
            if (lexLower.equals("var") || lexLower.equals("reg") || lexLower.equals("fvar")) {
                i = saltarDeclaracion(tv, i, fin);
                continue;
            }
            if ((this.funcionActiva == null || this.funcionActiva.isEmpty())
                    && esIdentificadorToken(t) && i + 1 < fin && tv.get(i + 1).getLexema().equals("=")) {
                i = saltarDeclaracion(tv, i, fin);
                continue;
            }

            // 1. Definición de Función / Método: def nombre(params) { cuerpo }
            if (lexLower.equals("def")) {
                i = procesarDefinicionFuncion(tv, i, fin);
                continue;
            }

            // 2. Punto de entrada main: main() { cuerpo }
            if (lexLower.equals("main")) {
                i = procesarMain(tv, i, fin);
                continue;
            }

            // 3. Estructura IF: if (cond) { ... } [else { ... }]
            if (lexLower.equals("if")) {
                i = procesarIf(tv, i, fin);
                continue;
            }

            // 4. Estructura WHILE: while (cond) { ... }
            if (lexLower.equals("while")) {
                i = procesarWhile(tv, i, fin);
                continue;
            }

            // 5. Estructura DO-WHILE: do { ... } while (cond);
            if (lexLower.equals("do")) {
                i = procesarDoWhile(tv, i, fin);
                continue;
            }

            // 6. Estructura FOR: for (init; cond; inc) { ... } o for (x : arr) { ... }
            if (lexLower.equals("for")) {
                i = procesarFor(tv, i, fin);
                continue;
            }

            // 7. Estructura SWITCH: switch (exp) { case ... default ... }
            if (lexLower.equals("switch")) {
                i = procesarSwitch(tv, i, fin);
                continue;
            }

            // 8. Sentencias de retorno: return expr;
            if (lexLower.equals("return")) {
                i = procesarReturn(tv, i, fin);
                continue;
            }

            // 9. Llamadas I/O: Console.log(...) o Console.read(...)
            if (lexLower.startsWith("console")) {
                i = procesarConsoleIO(tv, i, fin);
                continue;
            }

            // 10. Asignaciones y expresiones sueltas (ej. x = ..., x += ..., a[i] = ...)
            int finSentencia = buscarFinSentencia(tv, i, fin);
            List<Token> sent = tv.subList(i, finSentencia);
            if (!sent.isEmpty()) {
                procesarSentenciaAsignacionOExpresion(sent, amb, lin);
            }
            i = finSentencia;
            if (i < fin && tv.get(i).getLexema().equals(";")) {
                i++;
            }
        }
    }

    private int procesarDefinicionFuncion(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);
        ConteoAmbitoCI conteo = getConteo(amb);

        String nomFun = "func";
        if (i + 1 < fin && esIdentificadorToken(tv.get(i + 1))) {
            nomFun = tv.get(i + 1).getLexema();
            i += 2;
        } else {
            i++;
        }

        conteo.def++;
        String antFun = this.funcionActiva;
        this.funcionActiva = nomFun;

        // Saltar lista de parámetros entre '(' y ')'
        if (i < fin && tv.get(i).getLexema().equals("(")) {
            int nivel = 1;
            i++;
            while (i < fin && nivel > 0) {
                if (tv.get(i).getLexema().equals("(")) nivel++;
                else if (tv.get(i).getLexema().equals(")")) nivel--;
                i++;
            }
        }

        // Saltar declaraciones locales (var, const, reg) y procesar defs anidados antes de main() { o {
        while (i < fin) {
            String lx = tv.get(i).getLexema();
            if (lx.equalsIgnoreCase("main") || lx.equals("{")) {
                break;
            }
            if (lx.equals(";")) {
                i++;
                continue;
            }
            if (lx.equalsIgnoreCase("def")) {
                i = procesarDefinicionFuncion(tv, i, fin);
                continue;
            }
            if (lx.equalsIgnoreCase("var") || lx.equalsIgnoreCase("const") || lx.equalsIgnoreCase("reg")) {
                i++;
                while (i < fin && !tv.get(i).getLexema().equals(";") && !tv.get(i).getLexema().equals("{")) {
                    i++;
                }
                if (i < fin && tv.get(i).getLexema().equals("{")) {
                    i = buscarCierreLlave(tv, i, fin) + 1;
                } else if (i < fin && tv.get(i).getLexema().equals(";")) {
                    i++;
                }
                continue;
            }
            break;
        }

        // Si después viene 'main() {' (como en prueba2.txt: def #Dsuma(...) main() { ... })
        if (i < fin && tv.get(i).getLexema().equalsIgnoreCase("main")) {
            int ambMain = getAmbito(tv.get(i).getLinea());
            getConteo(ambMain).main++;
            i++;
            if (i < fin && tv.get(i).getLexema().equals("(")) {
                while (i < fin && !tv.get(i).getLexema().equals(")")) i++;
                if (i < fin && tv.get(i).getLexema().equals(")")) i++;
            }
        }

        int ambCuerpo = (i < fin) ? getAmbito(tv.get(i).getLinea()) : amb;
        emitirCuadruplo("Metodo", nomFun, "", "", ambCuerpo, lin);

        // Bloque del cuerpo entre '{' y '}'
        if (i < fin && tv.get(i).getLexema().equals("{")) {
            int iniCuerpo = i + 1;
            int finCuerpo = buscarCierreLlave(tv, i, fin);
            procesarBloqueSentencias(tv, iniCuerpo, finCuerpo);
            emitirCuadruplo("FINMET", nomFun, "", "", ambCuerpo, lin);
            this.funcionActiva = antFun;
            return finCuerpo + 1;
        }
        this.funcionActiva = antFun;
        return i;
    }

    private int procesarMain(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);
        ConteoAmbitoCI conteo = getConteo(amb);
        conteo.main++;
        String antFun = this.funcionActiva;
        this.funcionActiva = "main";

        i++; // saltar 'main'
        if (i < fin && tv.get(i).getLexema().equals("(")) {
            while (i < fin && !tv.get(i).getLexema().equals(")")) i++;
            if (i < fin && tv.get(i).getLexema().equals(")")) i++;
        }

        emitirCuadruplo("Metodo", "main", "", "", amb, lin);

        if (i < fin && tv.get(i).getLexema().equals("{")) {
            int iniCuerpo = i + 1;
            int finCuerpo = buscarCierreLlave(tv, i, fin);
            procesarBloqueSentencias(tv, iniCuerpo, finCuerpo);
            emitirCuadruplo("FINMET", "main", "", "", amb, lin);
            this.funcionActiva = antFun;
            return finCuerpo + 1;
        }
        this.funcionActiva = antFun;
        return i;
    }

    private int procesarIf(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);

        // Extraer condición entre '(' y ')'
        int idxAbre = i + 1;
        while (idxAbre < fin && !tv.get(idxAbre).getLexema().equals("(")) idxAbre++;

        List<Token> condTokens = new ArrayList<>();
        int idxCierra = idxAbre;
        if (idxAbre < fin) {
            int nivel = 1;
            int j = idxAbre + 1;
            while (j < fin && nivel > 0) {
                Token tk = tv.get(j);
                if (tk.getLexema().equals("(")) nivel++;
                else if (tk.getLexema().equals(")")) nivel--;
                if (nivel > 0) condTokens.add(tk);
                j++;
            }
            idxCierra = j;
        }

        String resCond = evaluarCondicionBooleana(condTokens, amb, lin);

        String lblElse = nuevaEtiqueta("if-E", amb);
        emitirCuadruplo("JF", resCond, "", lblElse, amb, lin);
        getConteo(amb).jf++;

        // Cuerpo THEN
        int k = idxCierra;
        while (k < fin && !tv.get(k).getLexema().equals("{") && !esFinSentencia(tv.get(k).getLexema())) k++;

        if (k < fin && tv.get(k).getLexema().equals("{")) {
            int iniThen = k + 1;
            int finThen = buscarCierreLlave(tv, k, fin);
            procesarBloqueSentencias(tv, iniThen, finThen);
            k = finThen + 1;
        }

        // Comprobar si hay ELSEIF / ELSE
        while (k < fin && tv.get(k).getLexema().equals(";")) k++;
        boolean tieneRamaAlterna = (k < fin && (tv.get(k).getLexema().equalsIgnoreCase("elseif")
                || tv.get(k).getLexema().equalsIgnoreCase("else")));

        if (tieneRamaAlterna) {
            String lblEnd = nuevaEtiqueta("if-E", amb);
            emitirCuadruplo("JMP", "", "", lblEnd, amb, lin);
            getConteo(amb).jmp++;
            emitirEtiqueta(lblElse, amb, lin);

            while (k < fin && tv.get(k).getLexema().equalsIgnoreCase("elseif")) {
                int linEI = tv.get(k).getLinea();
                int ambEI = getAmbito(linEI);
                int idxAbreEI = k + 1;
                while (idxAbreEI < fin && !tv.get(idxAbreEI).getLexema().equals("(")) idxAbreEI++;

                List<Token> condEI = new ArrayList<>();
                int idxCierraEI = idxAbreEI;
                if (idxAbreEI < fin) {
                    int nivel = 1;
                    int j = idxAbreEI + 1;
                    while (j < fin && nivel > 0) {
                        Token tk = tv.get(j);
                        if (tk.getLexema().equals("(")) nivel++;
                        else if (tk.getLexema().equals(")")) nivel--;
                        if (nivel > 0) condEI.add(tk);
                        j++;
                    }
                    idxCierraEI = j;
                }

                // Determinar el bloque del elseif y mirar si después viene otro elseif o else
                int bodyStart = idxCierraEI;
                while (bodyStart < fin && !tv.get(bodyStart).getLexema().equals("{") && !esFinSentencia(tv.get(bodyStart).getLexema())) bodyStart++;
                int bodyEnd = bodyStart;
                int afterBody = bodyStart;
                if (bodyStart < fin && tv.get(bodyStart).getLexema().equals("{")) {
                    bodyEnd = buscarCierreLlave(tv, bodyStart, fin);
                    afterBody = bodyEnd + 1;
                }
                int peekNext = afterBody;
                while (peekNext < fin && tv.get(peekNext).getLexema().equals(";")) peekNext++;
                boolean hayMasRamas = (peekNext < fin && (tv.get(peekNext).getLexema().equalsIgnoreCase("elseif")
                        || tv.get(peekNext).getLexema().equalsIgnoreCase("else")));

                String resCondEI = evaluarCondicionBooleana(condEI, ambEI, linEI);
                String lblFalsoEI = hayMasRamas ? nuevaEtiqueta("if-E", ambEI) : lblEnd;
                emitirCuadruplo("JF", resCondEI, "", lblFalsoEI, ambEI, linEI);
                getConteo(ambEI).jf++;

                if (bodyStart < fin && tv.get(bodyStart).getLexema().equals("{")) {
                    procesarBloqueSentencias(tv, bodyStart + 1, bodyEnd);
                }

                if (hayMasRamas) {
                    emitirCuadruplo("JMP", "", "", lblEnd, ambEI, linEI);
                    getConteo(ambEI).jmp++;
                    emitirEtiqueta(lblFalsoEI, ambEI, linEI);
                }
                k = peekNext;
            }

            if (k < fin && tv.get(k).getLexema().equalsIgnoreCase("else")) {
                k++;
                if (k < fin && tv.get(k).getLexema().equals("{")) {
                    int iniElse = k + 1;
                    int finElse = buscarCierreLlave(tv, k, fin);
                    procesarBloqueSentencias(tv, iniElse, finElse);
                    k = finElse + 1;
                }
            }
            emitirEtiqueta(lblEnd, amb, lin);
        } else {
            emitirEtiqueta(lblElse, amb, lin);
        }

        return k;
    }

    private int procesarWhile(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);

        String lblStart = nuevaEtiqueta("Whi-E", amb);
        String lblEnd = nuevaEtiqueta("Whi-E", amb);

        emitirEtiqueta(lblStart, amb, lin);

        // Extraer condición
        int idxAbre = i + 1;
        while (idxAbre < fin && !tv.get(idxAbre).getLexema().equals("(")) idxAbre++;

        List<Token> condTokens = new ArrayList<>();
        int idxCierra = idxAbre;
        if (idxAbre < fin) {
            int nivel = 1;
            int j = idxAbre + 1;
            while (j < fin && nivel > 0) {
                Token tk = tv.get(j);
                if (tk.getLexema().equals("(")) nivel++;
                else if (tk.getLexema().equals(")")) nivel--;
                if (nivel > 0) condTokens.add(tk);
                j++;
            }
            idxCierra = j;
        }

        String resCond = evaluarCondicionBooleana(condTokens, amb, lin);
        emitirCuadruplo("JF", resCond, "", lblEnd, amb, lin);
        getConteo(amb).jf++;

        int k = idxCierra;
        while (k < fin && !tv.get(k).getLexema().equals("{")) k++;

        if (k < fin && tv.get(k).getLexema().equals("{")) {
            int iniCuerpo = k + 1;
            int finCuerpo = buscarCierreLlave(tv, k, fin);
            procesarBloqueSentencias(tv, iniCuerpo, finCuerpo);
            k = finCuerpo + 1;
        }

        emitirCuadruplo("JMP", "", "", lblStart, amb, lin);
        getConteo(amb).jmp++;

        emitirEtiqueta(lblEnd, amb, lin);
        return k;
    }

    private int procesarDoWhile(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);

        String lblStart = nuevaEtiqueta("do-E", amb);
        emitirEtiqueta(lblStart, amb, lin);

        int k = i + 1;
        while (k < fin && !tv.get(k).getLexema().equals("{")) k++;

        if (k < fin && tv.get(k).getLexema().equals("{")) {
            int iniCuerpo = k + 1;
            int finCuerpo = buscarCierreLlave(tv, k, fin);
            procesarBloqueSentencias(tv, iniCuerpo, finCuerpo);
            k = finCuerpo + 1;
        }

        // Debe seguir 'while (cond);'
        while (k < fin && !tv.get(k).getLexema().equalsIgnoreCase("while")) k++;
        if (k < fin && tv.get(k).getLexema().equalsIgnoreCase("while")) {
            k++;
            if (k < fin && tv.get(k).getLexema().equals("(")) {
                List<Token> condTokens = new ArrayList<>();
                int nivel = 1;
                k++;
                while (k < fin && nivel > 0) {
                    Token tk = tv.get(k);
                    if (tk.getLexema().equals("(")) nivel++;
                    else if (tk.getLexema().equals(")")) nivel--;
                    if (nivel > 0) condTokens.add(tk);
                    k++;
                }
                String resCond = evaluarCondicionBooleana(condTokens, amb, lin);
                emitirCuadruplo("JT", resCond, "", lblStart, amb, lin);
                getConteo(amb).jmp++;
            }
        }
        if (k < fin && tv.get(k).getLexema().equals(";")) k++;
        return k;
    }

    private int procesarFor(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);

        int idxAbre = i + 1;
        while (idxAbre < fin && !tv.get(idxAbre).getLexema().equals("(")) idxAbre++;

        List<Token> cuerpoHeader = new ArrayList<>();
        int idxCierra = idxAbre;
        if (idxAbre < fin) {
            int nivel = 1;
            int j = idxAbre + 1;
            while (j < fin && nivel > 0) {
                Token tk = tv.get(j);
                if (tk.getLexema().equals("(")) nivel++;
                else if (tk.getLexema().equals(")")) nivel--;
                if (nivel > 0) cuerpoHeader.add(tk);
                j++;
            }
            idxCierra = j;
        }

        // Verificar si es For-each: for ( elem : arr )
        int idxColon = -1;
        int nivelP = 0;
        for (int m = 0; m < cuerpoHeader.size(); m++) {
            String lx = cuerpoHeader.get(m).getLexema();
            if (lx.equals("(") || lx.equals("[")) nivelP++;
            else if (lx.equals(")") || lx.equals("]")) nivelP--;
            else if (nivelP == 0 && lx.equals(":")) {
                idxColon = m;
                break;
            }
        }

        if (idxColon != -1) {
            // FOR-EACH: for (elem : arr)
            List<Token> elemTokens = cuerpoHeader.subList(0, idxColon);
            List<Token> arrTokens = cuerpoHeader.subList(idxColon + 1, cuerpoHeader.size());
            String elemVar = elemTokens.isEmpty() ? "#elem" : elemTokens.get(elemTokens.size() - 1).getLexema();
            String arrVar = arrTokens.isEmpty() ? "#arr" : arrTokens.get(0).getLexema();

            // 1. Asignar índice interno = 0.0
            String tempIdx = nuevoTemporal("Dec", amb);
            emitirCuadruplo("=", tempIdx, "", "0.0", amb, lin);
            getConteo(amb).asig++;

            String lbl1 = nuevaEtiqueta("For-E", amb);
            String lbl2 = nuevaEtiqueta("For-E", amb);
            String lbl3 = nuevaEtiqueta("For-E", amb);
            String lbl4 = nuevaEtiqueta("For-E", amb);

            emitirEtiqueta(lbl1, amb, lin);

            // CALL len(arr) -> tempLen
            emitirCuadruplo("CALL", "len", "", "", amb, lin);
            getConteo(amb).call++;
            String tempLen = nuevoTemporal("Dec", amb);
            emitirCuadruplo("", arrVar, "", tempLen, amb, lin);

            // tempIdx < tempLen -> tempBool
            String tempBool = nuevoTemporal("Boolean", amb);
            emitirCuadruplo("<", tempIdx, tempLen, tempBool, amb, lin);
            getConteo(amb).opRel++;

            emitirCuadruplo("JF", tempBool, "", lbl2, amb, lin);
            getConteo(amb).jf++;
            emitirCuadruplo("JMP", "", "", lbl3, amb, lin);
            getConteo(amb).jmp++;

            // For-E4: incremento
            emitirEtiqueta(lbl4, amb, lin);
            emitirCuadruplo("inc", tempIdx, "", "1.0", amb, lin);
            getConteo(amb).operArit++;
            emitirCuadruplo("JMP", "", "", lbl1, amb, lin);
            getConteo(amb).jmp++;

            // For-E3: inicio del cuerpo
            emitirEtiqueta(lbl3, amb, lin);
            // ARR arr[tempIdx] -> tempElem (usa el tipo del elemento: en for(#De : @c) es Dec)
            emitirCuadruplo("ARR", arrVar, "", "", amb, lin);
            getConteo(amb).arr++;
            String tempElem = nuevoTemporal(deducirTipoIdentificadorOValor(elemVar), amb);
            emitirCuadruplo("", tempIdx, "", tempElem, amb, lin);

            emitirCuadruplo("=", elemVar, "", tempElem, amb, lin);
            getConteo(amb).asig++;

            // Procesar cuerpo
            int k = idxCierra;
            while (k < fin && !tv.get(k).getLexema().equals("{")) k++;
            if (k < fin && tv.get(k).getLexema().equals("{")) {
                int iniCuerpo = k + 1;
                int finCuerpo = buscarCierreLlave(tv, k, fin);
                procesarBloqueSentencias(tv, iniCuerpo, finCuerpo);
                k = finCuerpo + 1;
            }

            emitirCuadruplo("JMP", "", "", lbl4, amb, lin);
            getConteo(amb).jmp++;

            emitirEtiqueta(lbl2, amb, lin);
            return k;
        }

        // FOR CLÁSICO: for (init; cond; inc)
        List<List<Token>> partes = new ArrayList<>();
        List<Token> curParte = new ArrayList<>();
        for (Token tk : cuerpoHeader) {
            if (tk.getLexema().equals(";")) {
                partes.add(curParte);
                curParte = new ArrayList<>();
            } else {
                curParte.add(tk);
            }
        }
        partes.add(curParte);

        List<Token> pInit = partes.size() > 0 ? partes.get(0) : Collections.emptyList();
        List<Token> pCond = partes.size() > 1 ? partes.get(1) : Collections.emptyList();
        List<Token> pInc  = partes.size() > 2 ? partes.get(2) : Collections.emptyList();

        // 1. Inicialización (soporta múltiples separadas por coma)
        if (!pInit.isEmpty()) {
            for (List<Token> subInit : dividirPorComaTopLevel(pInit)) {
                procesarSentenciaAsignacionOExpresion(subInit, amb, lin);
            }
        }

        String lbl1 = nuevaEtiqueta("For-E", amb); // Condición
        String lbl2 = nuevaEtiqueta("For-E", amb); // Salida
        String lbl3 = nuevaEtiqueta("For-E", amb); // Cuerpo
        String lbl4 = nuevaEtiqueta("For-E", amb); // Incremento

        emitirEtiqueta(lbl1, amb, lin);

        // 2. Condición
        String resCond = pCond.isEmpty() ? "true" : evaluarCondicionBooleana(pCond, amb, lin);
        emitirCuadruplo("JF", resCond, "", lbl2, amb, lin);
        getConteo(amb).jf++;
        emitirCuadruplo("JMP", "", "", lbl3, amb, lin);
        getConteo(amb).jmp++;

        // 3. Incremento (soporta múltiples separados por coma)
        emitirEtiqueta(lbl4, amb, lin);
        if (!pInc.isEmpty()) {
            for (List<Token> subInc : dividirPorComaTopLevel(pInc)) {
                procesarSentenciaAsignacionOExpresion(subInc, amb, lin);
            }
        }
        emitirCuadruplo("JMP", "", "", lbl1, amb, lin);
        getConteo(amb).jmp++;

        // 4. Cuerpo
        emitirEtiqueta(lbl3, amb, lin);
        int k = idxCierra;
        while (k < fin && !tv.get(k).getLexema().equals("{") && !tv.get(k).getLexema().equals(";")) k++;

        if (k < fin && tv.get(k).getLexema().equals("{")) {
            int iniCuerpo = k + 1;
            int finCuerpo = buscarCierreLlave(tv, k, fin);
            procesarBloqueSentencias(tv, iniCuerpo, finCuerpo);
            k = finCuerpo + 1;
        } else if (k < fin && tv.get(k).getLexema().equals(";")) {
            k++;
        }

        emitirCuadruplo("JMP", "", "", lbl4, amb, lin);
        getConteo(amb).jmp++;

        emitirEtiqueta(lbl2, amb, lin);
        return k;
    }

    private int procesarSwitch(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);

        int idxAbre = i + 1;
        while (idxAbre < fin && !tv.get(idxAbre).getLexema().equals("(")) idxAbre++;

        List<Token> expTokens = new ArrayList<>();
        int idxCierra = idxAbre;
        if (idxAbre < fin) {
            int nivel = 1;
            int j = idxAbre + 1;
            while (j < fin && nivel > 0) {
                Token tk = tv.get(j);
                if (tk.getLexema().equals("(")) nivel++;
                else if (tk.getLexema().equals(")")) nivel--;
                if (nivel > 0) expTokens.add(tk);
                j++;
            }
            idxCierra = j;
        }

        String valSwitch = evaluarExpresionCompleta(expTokens, amb, lin);
        String lblEndSwitch = nuevaEtiqueta("Switch-E", amb);

        int k = idxCierra;
        while (k < fin && !tv.get(k).getLexema().equals("{")) k++;

        if (k < fin && tv.get(k).getLexema().equals("{")) {
            int finSwitch = buscarCierreLlave(tv, k, fin);
            int m = k + 1;

            while (m < finSwitch) {
                Token tm = tv.get(m);
                String lx = tm.getLexema().toLowerCase();

                if (lx.equals("case")) {
                    m++;
                    List<Token> valCaseTokens = new ArrayList<>();
                    while (m < finSwitch && !tv.get(m).getLexema().equals(":") && !tv.get(m).getLexema().equals("{")) {
                        valCaseTokens.add(tv.get(m));
                        m++;
                    }
                    if (m < finSwitch && tv.get(m).getLexema().equals(":")) m++;

                    String valCase = evaluarExpresionCompleta(valCaseTokens, amb, tm.getLinea());
                    String tempCmp = nuevoTemporal("Boolean", amb);
                    emitirCuadruplo("==", valSwitch, valCase, tempCmp, amb, tm.getLinea());
                    getConteo(amb).opRel++;

                    String lblNextCase = nuevaEtiqueta("Switch-E", amb);
                    emitirCuadruplo("JF", tempCmp, "", lblNextCase, amb, tm.getLinea());
                    getConteo(amb).jf++;

                    int iniCaseBody = m;
                    int nivCase = 0;
                    while (m < finSwitch) {
                        String lm = tv.get(m).getLexema();
                        if (lm.equals("{")) nivCase++;
                        else if (lm.equals("}")) nivCase--;
                        else if (nivCase == 0 && (lm.equalsIgnoreCase("case")
                                || lm.equalsIgnoreCase("default")
                                || lm.equalsIgnoreCase("break"))) {
                            break;
                        }
                        m++;
                    }
                    procesarBloqueSentencias(tv, iniCaseBody, m);

                    if (m < finSwitch && tv.get(m).getLexema().equalsIgnoreCase("break")) {
                        emitirCuadruplo("JMP", "", "", lblEndSwitch, amb, tv.get(m).getLinea());
                        getConteo(amb).jmp++;
                        m++;
                        if (m < finSwitch && tv.get(m).getLexema().equals(";")) m++;
                    }
                    emitirEtiqueta(lblNextCase, amb, tm.getLinea());

                } else if (lx.equals("default")) {
                    m++;
                    if (m < finSwitch && tv.get(m).getLexema().equals(":")) m++;
                    int iniDefBody = m;
                    int nivDef = 0;
                    while (m < finSwitch) {
                        String lm = tv.get(m).getLexema();
                        if (lm.equals("{")) nivDef++;
                        else if (lm.equals("}")) nivDef--;
                        else if (nivDef == 0 && (lm.equalsIgnoreCase("break")
                                || lm.equalsIgnoreCase("case"))) {
                            break;
                        }
                        m++;
                    }
                    procesarBloqueSentencias(tv, iniDefBody, m);
                    if (m < finSwitch && tv.get(m).getLexema().equalsIgnoreCase("break")) {
                        m++;
                        if (m < finSwitch && tv.get(m).getLexema().equals(";")) m++;
                    }
                } else {
                    m++;
                }
            }
            k = finSwitch + 1;
        }

        emitirEtiqueta(lblEndSwitch, amb, lin);
        return k;
    }

    private int procesarReturn(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);

        i++; // saltar 'return'
        List<Token> retTokens = new ArrayList<>();
        while (i < fin && !tv.get(i).getLexema().equals(";")) {
            retTokens.add(tv.get(i));
            i++;
        }
        if (i < fin && tv.get(i).getLexema().equals(";")) i++;

        String res = retTokens.isEmpty() ? "" : evaluarExpresionCompleta(retTokens, amb, lin);
        String prefTipo = obtenerPrefijoTemporalFuncion(funcionActiva);
        String resHolder = (funcionActiva != null && !funcionActiva.isEmpty()) ? "TD" + funcionActiva : "";

        // Formato oficial de 2 renglones: CALL | return y renglón con valor
        emitirCuadruplo("CALL", "return", "", "", amb, lin);
        emitirCuadruplo("", res, "", resHolder, amb, lin);
        getConteo(amb).call++;

        if (resHolder != null && !resHolder.isEmpty() && funcionesRetornoContadas.add(resHolder)) {
            if (prefTipo.equals("TBoo")) {
                getConteo(amb).tBoolean++;
            } else if (prefTipo.equals("TB")) {
                getConteo(amb).tBin++;
            } else if (prefTipo.equals("TO")) {
                getConteo(amb).tOct++;
            } else if (prefTipo.equals("TH")) {
                getConteo(amb).tHex++;
            } else if (prefTipo.equals("TD")) {
                getConteo(amb).tDec++;
            } else if (prefTipo.equals("TR")) {
                getConteo(amb).tReal++;
            } else if (prefTipo.equals("TC")) {
                getConteo(amb).tCadena++;
            } else if (prefTipo.equals("TE")) {
                getConteo(amb).tExp++;
            }
        }
        return i;
    }

    private int procesarConsoleIO(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);

        StringBuilder nombreIO = new StringBuilder(tv.get(i).getLexema());
        i++;
        while (i < fin && (tv.get(i).getLexema().equals(".") ||
                           tv.get(i).getLexema().equalsIgnoreCase("log") ||
                           tv.get(i).getLexema().equalsIgnoreCase("read"))) {
            nombreIO.append(tv.get(i).getLexema());
            i++;
        }

        List<List<Token>> listaArgs = new ArrayList<>();
        if (i < fin && tv.get(i).getLexema().equals("(")) {
            int nivel = 1;
            int nc = 0;
            i++;
            List<Token> curArg = new ArrayList<>();
            while (i < fin && nivel > 0) {
                Token tk = tv.get(i);
                String lxk = tk.getLexema();
                if (lxk.equals("(")) nivel++;
                else if (lxk.equals(")")) nivel--;
                else if (lxk.equals("[")) nc++;
                else if (lxk.equals("]")) nc--;
                if (nivel == 1 && nc == 0 && lxk.equals(",")) {
                    if (!curArg.isEmpty()) listaArgs.add(curArg);
                    curArg = new ArrayList<>();
                    i++;
                    continue;
                }
                if (nivel > 0) curArg.add(tk);
                i++;
            }
            if (!curArg.isEmpty()) listaArgs.add(curArg);
        }

        List<String> argsEval = new ArrayList<>();
        for (List<Token> aToks : listaArgs) {
            argsEval.add(evaluarExpresionCompleta(aToks, amb, lin));
        }

        emitirCuadruplo("CALL", nombreIO.toString(), "", "", amb, lin);
        getConteo(amb).call++;
        if (argsEval.isEmpty()) {
            emitirCuadruplo("", "", "", "void", amb, lin);
        } else if (argsEval.size() == 1) {
            emitirCuadruplo("", argsEval.get(0), "", "void", amb, lin);
        } else if (argsEval.size() == 2) {
            emitirCuadruplo("", argsEval.get(0), argsEval.get(1), "void", amb, lin);
        } else {
            for (int k = 0; k < argsEval.size(); k += 2) {
                String v1 = argsEval.get(k);
                String v2 = (k + 1 < argsEval.size()) ? argsEval.get(k + 1) : "";
                String res = (k + 2 >= argsEval.size()) ? "void" : "";
                emitirCuadruplo("", v1, v2, res, amb, lin);
            }
        }

        if (i < fin && tv.get(i).getLexema().equals(";")) i++;
        return i;
    }

    private void procesarSentenciaAsignacionOExpresion(List<Token> sent, int amb, int lin) {
        if (sent == null || sent.isEmpty()) return;

        // Detectar si hay operador de asignación (=, +=, -=, *=, /=, %=)
        int idxAsig = -1;
        for (int i = 0; i < sent.size(); i++) {
            String lx = sent.get(i).getLexema();
            if (GeneradorPrefijo.esOperadorAsignacion(lx)) {
                idxAsig = i;
                break;
            }
        }

        if (idxAsig > 0) {
            String opAsig = sent.get(idxAsig).getLexema();
            List<Token> lhsTokens = sent.subList(0, idxAsig);
            List<Token> rhsTokens = sent.subList(idxAsig + 1, sent.size());

            // LHS puede ser un arreglo: id[idx1, idx2]
            String varDestino;
            if (lhsTokens.size() >= 4 && esIdentificadorToken(lhsTokens.get(0)) && lhsTokens.get(1).getLexema().equals("[")) {
                varDestino = evaluarAccesoArreglo(lhsTokens, amb, lin);
            } else {
                varDestino = construirCadenaTokens(lhsTokens);
            }

            if ("=".equals(opAsig) || ":=".equals(opAsig)) {
                String valRhs = evaluarExpresionCompleta(rhsTokens, amb, lin);
                emitirCuadruplo("=", varDestino, "", valRhs, amb, lin);
                getConteo(amb).asig++;
            } else {
                // Operador compuesto como +=, -=, *=, /=
                String opBase = opAsig.replace("=", "").trim();
                String valRhs = evaluarExpresionCompleta(rhsTokens, amb, lin);

                String tipoTemp = deducirTipoDeOperacion(opBase, varDestino, valRhs);
                String tempComp = nuevoTemporal(tipoTemp, amb);
                emitirCuadruplo(opBase, varDestino, valRhs, tempComp, amb, lin);
                contarOperacion(opBase, amb);

                emitirCuadruplo("=", varDestino, "", tempComp, amb, lin);
                getConteo(amb).asig++;
            }
            return;
        }

        // Operadores unarios ++ o -- (ej. x++ o ++x)
        for (int i = 0; i < sent.size(); i++) {
            String lx = sent.get(i).getLexema();
            if (lx.equals("++") || lx.equals("--")) {
                getConteo(amb).operArit++;
                String idVar = (i > 0) ? sent.get(i - 1).getLexema() : (i + 1 < sent.size() ? sent.get(i + 1).getLexema() : "x");
                emitirCuadruplo(lx.equals("++") ? "inc" : "dec", idVar, "", "1.0", amb, lin);
                return;
            }
        }

        // Llamada a función suelta (ej. imprime("hola"); o CLEAR;)
        if (sent.size() == 1 && (sent.get(0).getLexema().equalsIgnoreCase("clear") || esIdentificadorToken(sent.get(0)))) {
            String nomFun = sent.get(0).getLexema();
            emitirCuadruplo("CALL", nomFun, "", "void", amb, lin);
            getConteo(amb).call++;
            return;
        }

        if (sent.size() >= 3 && esIdentificadorToken(sent.get(0)) && sent.get(1).getLexema().equals("(")) {
            evaluarLlamadaFuncion(sent, amb, lin);
            return;
        }

        // Expresión suelta
        evaluarExpresionCompleta(sent, amb, lin);
    }

    private String evaluarAccesoArreglo(List<Token> arrTokens, int amb, int lin) {
        String idArr = arrTokens.get(0).getLexema();
        List<List<Token>> listaIndices = extraerIndicesArreglo(arrTokens, 1);

        List<String> indicesEvaluados = new ArrayList<>();
        for (List<Token> idxToks : listaIndices) {
            indicesEvaluados.add(evaluarExpresionCompleta(idxToks, amb, lin));
        }

        String tipoBase = deducirTipoArreglo(idArr);
        String tempRes = nuevoTemporal(tipoBase, amb);

        emitirCuadruplo("ARR", idArr, "", "", amb, lin);
        getConteo(amb).arr++;

        if (indicesEvaluados.size() == 1) {
            emitirCuadruplo("", indicesEvaluados.get(0), "", tempRes, amb, lin);
        } else if (indicesEvaluados.size() == 2) {
            emitirCuadruplo("", indicesEvaluados.get(0), indicesEvaluados.get(1), tempRes, amb, lin);
        } else {
            // 3 o más dimensiones: pares de 2 índices por renglón
            for (int k = 0; k < indicesEvaluados.size(); k += 2) {
                String v1 = indicesEvaluados.get(k);
                String v2 = (k + 1 < indicesEvaluados.size()) ? indicesEvaluados.get(k + 1) : "";
                String res = (k + 2 >= indicesEvaluados.size()) ? tempRes : "";
                emitirCuadruplo("", v1, v2, res, amb, lin);
            }
        }

        return tempRes;
    }

    private String evaluarLlamadaFuncion(List<Token> callTokens, int amb, int lin) {
        String nomFun = callTokens.get(0).getLexema();
        List<List<Token>> listaArgs = extraerArgumentosLlamada(callTokens, 1);

        List<String> argsEvaluados = new ArrayList<>();
        for (List<Token> argToks : listaArgs) {
            argsEvaluados.add(evaluarExpresionCompleta(argToks, amb, lin));
        }

        String resCall;
        if (esFuncionPredefinida(nomFun)) {
            String tipoRet = obtenerTipoRetornoPredefinida(nomFun, argsEvaluados);
            if ("void".equalsIgnoreCase(tipoRet)) {
                resCall = "void";
            } else {
                resCall = nuevoTemporal(tipoRet, amb);
            }
        } else {
            Simbolo sf = buscarSimbolo(nomFun);
            if (sf != null && "proc".equalsIgnoreCase(sf.getClase())) {
                resCall = "void";
            } else {
                resCall = "TD" + nomFun;
            }
        }

        emitirCuadruplo("CALL", nomFun, "", "", amb, lin);
        getConteo(amb).call++;

        if (argsEvaluados.isEmpty()) {
            emitirCuadruplo("", "", "", resCall, amb, lin);
        } else if (argsEvaluados.size() == 1) {
            emitirCuadruplo("", argsEvaluados.get(0), "", resCall, amb, lin);
        } else if (argsEvaluados.size() == 2) {
            emitirCuadruplo("", argsEvaluados.get(0), argsEvaluados.get(1), resCall, amb, lin);
        } else {
            for (int k = 0; k < argsEvaluados.size(); k += 2) {
                String v1 = argsEvaluados.get(k);
                String v2 = (k + 1 < argsEvaluados.size()) ? argsEvaluados.get(k + 1) : "";
                String res = (k + 2 >= argsEvaluados.size()) ? resCall : "";
                emitirCuadruplo("", v1, v2, res, amb, lin);
            }
        }

        return resCall;
    }

    private String evaluarCondicionBooleana(List<Token> condTokens, int amb, int lin) {
        if (condTokens != null && condTokens.size() == 1) {
            String val = normalizarLiteral(condTokens.get(0).getLexema());
            String temp = nuevoTemporal("Boolean", amb);
            emitirCuadruplo("==", val, "true", temp, amb, lin);
            getConteo(amb).opRel++;
            return temp;
        }
        return evaluarExpresionCompleta(condTokens, amb, lin);
    }

    private String evaluarExpresionCompleta(List<Token> exprTokens, int amb, int lin) {
        if (exprTokens == null || exprTokens.isEmpty()) return "";
        int[] pos = new int[]{0};
        return parseExprTernario(exprTokens, pos, amb, lin);
    }

    private String parseExprTernario(List<Token> tk, int[] pos, int amb, int lin) {
        String val = parseExprOr(tk, pos, amb, lin);
        if (pos[0] < tk.size() && tk.get(pos[0]).getLexema().equals("?")) {
            // Operador ternario c ? a : b -> consume ramas y retorna el valor de la condición
            pos[0] = tk.size();
        }
        return val;
    }

    private String parseExprOr(List<Token> tk, int[] pos, int amb, int lin) {
        String izq = parseExprAnd(tk, pos, amb, lin);
        while (pos[0] < tk.size()) {
            String op = tk.get(pos[0]).getLexema();
            if (op.equals("||") || op.equals("|")) {
                pos[0]++;
                String der = parseExprAnd(tk, pos, amb, lin);
                izq = emitirOpBinaria(op, izq, der, amb, lin);
            } else break;
        }
        return izq;
    }

    private String parseExprAnd(List<Token> tk, int[] pos, int amb, int lin) {
        String izq = parseExprRel(tk, pos, amb, lin);
        while (pos[0] < tk.size()) {
            String op = tk.get(pos[0]).getLexema();
            if (op.equals("&&") || op.equals("&")) {
                pos[0]++;
                String der = parseExprRel(tk, pos, amb, lin);
                izq = emitirOpBinaria(op, izq, der, amb, lin);
            } else break;
        }
        return izq;
    }

    private String parseExprRel(List<Token> tk, int[] pos, int amb, int lin) {
        String izq = parseExprSimple(tk, pos, amb, lin);
        while (pos[0] < tk.size()) {
            String op = tk.get(pos[0]).getLexema();
            if (op.equals("<") || op.equals("<=") || op.equals(">") || op.equals(">=")
                    || op.equals("==") || op.equals("!=") || op.equals("<>")
                    || op.equals("===") || op.equals("!==")) {
                pos[0]++;
                String der = parseExprSimple(tk, pos, amb, lin);
                izq = emitirOpBinaria(op, izq, der, amb, lin);
            } else break;
        }
        return izq;
    }

    private String parseExprSimple(List<Token> tk, int[] pos, int amb, int lin) {
        String izq = parseExprTermino(tk, pos, amb, lin);
        while (pos[0] < tk.size()) {
            String op = tk.get(pos[0]).getLexema();
            if (op.equals("+") || op.equals("-") || op.equals("<<") || op.equals(">>") || op.equals(">>>")) {
                pos[0]++;
                String der = parseExprTermino(tk, pos, amb, lin);
                izq = emitirOpBinaria(op, izq, der, amb, lin);
            } else break;
        }
        return izq;
    }

    private String parseExprTermino(List<Token> tk, int[] pos, int amb, int lin) {
        String izq = parseExprElevacion(tk, pos, amb, lin);
        while (pos[0] < tk.size()) {
            String op = tk.get(pos[0]).getLexema();
            if (op.equals("*") || op.equals("/") || op.equals("//") || op.equals("%") || op.equals("#")) {
                pos[0]++;
                String der = parseExprElevacion(tk, pos, amb, lin);
                izq = emitirOpBinaria(op, izq, der, amb, lin);
            } else break;
        }
        return izq;
    }

    private String parseExprElevacion(List<Token> tk, int[] pos, int amb, int lin) {
        String izq = parseExprUnario(tk, pos, amb, lin);
        if (pos[0] < tk.size()) {
            String op = tk.get(pos[0]).getLexema();
            if (op.equals("^") || op.equals("**")) {
                pos[0]++;
                String der = parseExprElevacion(tk, pos, amb, lin); // asociativo por la derecha
                return emitirOpBinaria(op, izq, der, amb, lin);
            }
        }
        return izq;
    }

    private String parseExprUnario(List<Token> tk, int[] pos, int amb, int lin) {
        if (pos[0] >= tk.size()) return "";
        String lx = tk.get(pos[0]).getLexema();
        if (lx.equals("!") || lx.equals("~")) {
            pos[0]++;
            String sub = parseExprUnario(tk, pos, amb, lin);
            String tipoTemp = lx.equals("!") ? "Boolean" : deducirTipoIdentificadorOValor(sub);
            String tempRes = nuevoTemporal(tipoTemp, amb);
            emitirCuadruplo(lx, sub, "", tempRes, amb, lin);
            contarOperacion(lx, amb);
            return tempRes;
        }
        if (lx.equals("++") || lx.equals("--")) {
            pos[0]++;
            String sub = parseExprPrimario(tk, pos, amb, lin);
            getConteo(amb).operArit++;
            emitirCuadruplo(lx.equals("++") ? "inc" : "dec", sub, "", "1.0", amb, lin);
            return sub;
        }
        if (lx.equals("+") || lx.equals("-")) {
            pos[0]++;
            String sub = parseExprUnario(tk, pos, amb, lin);
            if (lx.equals("-") && !sub.isEmpty() && !sub.startsWith("-")) {
                return "-" + sub;
            }
            return sub;
        }
        return parseExprPrimario(tk, pos, amb, lin);
    }

    private String parseExprPrimario(List<Token> tk, int[] pos, int amb, int lin) {
        if (pos[0] >= tk.size()) return "";
        Token t = tk.get(pos[0]);
        String lx = t.getLexema();

        // Paréntesis: (expr)
        if (lx.equals("(")) {
            pos[0]++;
            String val = parseExprTernario(tk, pos, amb, lin);
            if (pos[0] < tk.size() && tk.get(pos[0]).getLexema().equals(")")) {
                pos[0]++;
            }
            return val;
        }

        // Llamada a función: func(...)
        if ((esIdentificadorToken(t) || esFuncionPredefinida(lx))
                && pos[0] + 1 < tk.size() && tk.get(pos[0] + 1).getLexema().equals("(")) {
            int cierre = buscarCierreParentesis(tk, pos[0] + 1);
            int finCall = (cierre >= 0) ? cierre + 1 : tk.size();
            List<Token> subCall = tk.subList(pos[0], finCall);
            pos[0] = finCall;
            return evaluarLlamadaFuncion(subCall, amb, lin);
        }

        // Acceso a arreglo: arr[...]
        if (esIdentificadorToken(t) && pos[0] + 1 < tk.size() && tk.get(pos[0] + 1).getLexema().equals("[")) {
            int cierre = buscarCierreCorchete(tk, pos[0] + 1);
            int finArr = (cierre >= 0) ? cierre + 1 : tk.size();
            List<Token> subArr = tk.subList(pos[0], finArr);
            pos[0] = finArr;
            return evaluarAccesoArreglo(subArr, amb, lin);
        }

        pos[0]++;
        return lx;
    }

    private String emitirOpBinaria(String op, String op1, String op2, int amb, int lin) {
        String tipoTemp = deducirTipoDeOperacion(op, op1, op2);
        String temp = nuevoTemporal(tipoTemp, amb);
        emitirCuadruplo(op, op1, op2, temp, amb, lin);
        contarOperacion(op, amb);
        return temp;
    }

    private List<List<Token>> dividirPorComaTopLevel(List<Token> tokens) {
        List<List<Token>> partes = new ArrayList<>();
        List<Token> cur = new ArrayList<>();
        int np = 0, nc = 0;
        for (Token tk : tokens) {
            String lx = tk.getLexema();
            if (lx.equals("(")) np++; else if (lx.equals(")")) np--;
            else if (lx.equals("[")) nc++; else if (lx.equals("]")) nc--;
            if (np == 0 && nc == 0 && lx.equals(",")) {
                if (!cur.isEmpty()) partes.add(cur);
                cur = new ArrayList<>();
            } else {
                cur.add(tk);
            }
        }
        if (!cur.isEmpty()) partes.add(cur);
        return partes;
    }

    private List<Token> simplificarLlamadasYArreglos(List<Token> tokens, int amb, int lin) {
        List<Token> resultado = new ArrayList<>();
        int i = 0;
        int n = tokens.size();

        while (i < n) {
            Token t = tokens.get(i);
            String lx = t.getLexema();

            // Llamada a función
            if ((esIdentificadorToken(t) || esFuncionPredefinida(lx)) && i + 1 < n && tokens.get(i + 1).getLexema().equals("(")) {
                int j = i + 1;
                int nivel = 1;
                j++;
                while (j < n && nivel > 0) {
                    if (tokens.get(j).getLexema().equals("(")) nivel++;
                    else if (tokens.get(j).getLexema().equals(")")) nivel--;
                    j++;
                }
                List<Token> subCall = tokens.subList(i, j);
                String resTemp = evaluarLlamadaFuncion(subCall, amb, lin);
                resultado.add(new Token(t.getToken(), resTemp, lin));
                i = j;
                continue;
            }

            // Acceso a arreglo
            if (esIdentificadorToken(t) && i + 1 < n && tokens.get(i + 1).getLexema().equals("[")) {
                int j = i + 1;
                int nivel = 1;
                j++;
                while (j < n && nivel > 0) {
                    if (tokens.get(j).getLexema().equals("[")) nivel++;
                    else if (tokens.get(j).getLexema().equals("]")) nivel--;
                    j++;
                }
                List<Token> subArr = tokens.subList(i, j);
                String resTemp = evaluarAccesoArreglo(subArr, amb, lin);
                resultado.add(new Token(t.getToken(), resTemp, lin));
                i = j;
                continue;
            }

            resultado.add(t);
            i++;
        }
        return resultado;
    }

    private List<List<Token>> extraerIndicesArreglo(List<Token> tokens, int startIdx) {
        List<List<Token>> indices = new ArrayList<>();
        int i = startIdx;
        if (i < tokens.size() && tokens.get(i).getLexema().equals("[")) i++;

        List<Token> cur = new ArrayList<>();
        int nivelP = 0;
        int nivelC = 0;
        while (i < tokens.size()) {
            Token tk = tokens.get(i);
            String lx = tk.getLexema();
            if (lx.equals("(")) nivelP++;
            else if (lx.equals(")")) nivelP--;
            else if (lx.equals("[")) nivelC++;
            else if (lx.equals("]")) {
                if (nivelC == 0 && nivelP == 0) {
                    if (!cur.isEmpty()) indices.add(cur);
                    break;
                }
                nivelC--;
            } else if (lx.equals(",") && nivelP == 0 && nivelC == 0) {
                indices.add(cur);
                cur = new ArrayList<>();
                i++;
                continue;
            }
            cur.add(tk);
            i++;
        }
        return indices;
    }

    private List<List<Token>> extraerArgumentosLlamada(List<Token> tokens, int startIdx) {
        List<List<Token>> args = new ArrayList<>();
        int i = startIdx;
        if (i < tokens.size() && tokens.get(i).getLexema().equals("(")) i++;

        List<Token> cur = new ArrayList<>();
        int nivelP = 0;
        int nivelC = 0;
        while (i < tokens.size()) {
            Token tk = tokens.get(i);
            String lx = tk.getLexema();
            if (lx.equals("(")) nivelP++;
            else if (lx.equals(")")) {
                if (nivelP == 0 && nivelC == 0) {
                    if (!cur.isEmpty()) args.add(cur);
                    break;
                }
                nivelP--;
            } else if (lx.equals("[")) nivelC++;
            else if (lx.equals("]")) nivelC--;
            else if (lx.equals(",") && nivelP == 0 && nivelC == 0) {
                args.add(cur);
                cur = new ArrayList<>();
                i++;
                continue;
            }
            cur.add(tk);
            i++;
        }
        return args;
    }

    private String nuevoTemporal(String tipo, int amb) {
        ConteoAmbitoCI conteo = getConteo(amb);
        String s = (tipo != null) ? tipo.toLowerCase() : "dec";
        if (s.startsWith("bin")) {
            conteo.tBin++;
            return "TBin" + (cntTBin++);
        } else if (s.startsWith("oct")) {
            conteo.tOct++;
            return "TOct" + (cntTOct++);
        } else if (s.startsWith("hex")) {
            conteo.tHex++;
            return "THex" + (cntTHex++);
        } else if (s.startsWith("real") || s.equals("float") || s.equals("double")) {
            conteo.tReal++;
            return "TReal" + (cntTReal++);
        } else if (s.startsWith("exp")) {
            conteo.tExp++;
            return "Texp" + (cntTExp++);
        } else if (s.startsWith("cad") || s.startsWith("str")) {
            conteo.tCadena++;
            return "TCadena" + (cntTCadena++);
        } else if (s.startsWith("bool")) {
            conteo.tBoolean++;
            return "TBoolean" + (cntTBoolean++);
        } else {
            conteo.tDec++;
            return "TDec" + (cntTDec++);
        }
    }

    private String nuevaEtiqueta(String tipo, int amb) {
        ConteoAmbitoCI conteo = getConteo(amb);
        if ("if-E".equalsIgnoreCase(tipo)) {
            conteo.ifE++;
            return "if-E" + (cntIfE++);
        } else if ("For-E".equalsIgnoreCase(tipo)) {
            conteo.forE++;
            return "For-E" + (cntForE++);
        } else if ("Whi-E".equalsIgnoreCase(tipo)) {
            conteo.whiE++;
            return "Whi-E" + (cntWhiE++);
        } else if ("do-E".equalsIgnoreCase(tipo)) {
            conteo.doE++;
            return "do-E" + (cntDoE++);
        } else if ("Switch-E".equalsIgnoreCase(tipo)) {
            conteo.switchE++;
            return "Switch-E" + (cntSwitchE++);
        } else {
            return "E" + (cntIfE++);
        }
    }

    private void emitirCuadruplo(String accion, String val1, String val2, String result, int ambito, int linea) {
        listaCuadruplos.add(new Cuadruplo("", accion, normalizarLiteral(val1), normalizarLiteral(val2), result, ambito, linea));
    }

    private void emitirEtiqueta(String etiq, int ambito, int linea) {
        listaCuadruplos.add(new Cuadruplo(etiq, "", "", "", "", ambito, linea));
    }

    private void contarOperacion(String op, int amb) {
        ConteoAmbitoCI conteo = getConteo(amb);
        if (op.equals("<") || op.equals("<=") || op.equals(">") || op.equals(">=") ||
            op.equals("==") || op.equals("!=") || op.equals("<>")) {
            conteo.opRel++;
        } else if (op.equals("&&") || op.equals("||") || op.equals("&") || op.equals("|")
                || op.equals("#") || op.equals("!") || op.equals("~")) {
            conteo.opeLog++;
        } else if (op.equals("<<") || op.equals(">>") || op.equals(">>>")) {
            conteo.opTurno++;
        } else {
            conteo.operArit++;
        }
    }

    private boolean esTipoExp(String s) {
        if (s == null) return false;
        return s.toLowerCase().startsWith("texp") || s.startsWith("¿") || s.startsWith("\u00bf")
                || s.startsWith("TD¿") || s.startsWith("TD\u00bf")
                || (s.length() > 1 && s.contains("^"));
    }

    private String deducirTipoDeOperacion(String op, String op1, String op2) {
        if (op.equals("<") || op.equals("<=") || op.equals(">") || op.equals(">=") ||
            op.equals("==") || op.equals("!=") || op.equals("&&") || op.equals("||") ||
            op.equals("&") || op.equals("|") || op.equals("#") || op.equals("!")) {
            return "Boolean";
        }
        if (esTipoCadena(op1) || esTipoCadena(op2)) {
            return "Cadena";
        }
        if (esTipoExp(op1) || esTipoExp(op2)) {
            return "exp";
        }
        if (op.equals("/") || esTipoReal(op1) || esTipoReal(op2)) {
            return "Real";
        }
        if (esTipoHex(op1) || esTipoHex(op2)) return "Hex";
        if (esTipoOctal(op1) || esTipoOctal(op2)) return "Oct";
        if (esTipoBinario(op1) || esTipoBinario(op2)) return "Bin";
        return "Dec";
    }

    private String deducirTipoIdentificadorOValor(String v) {
        if (v == null) return "Dec";
        if (esTipoBinario(v)) return "Bin";
        if (esTipoOctal(v)) return "Oct";
        if (esTipoHex(v)) return "Hex";
        if (esTipoCadena(v)) return "Cadena";
        if (esTipoExp(v)) return "exp";
        if (esTipoReal(v)) return "Real";
        if (v.startsWith("TBoolean") || v.startsWith("¡") || v.startsWith("\u00a1")
                || v.startsWith("TD¡") || v.startsWith("TD\u00a1")
                || v.equals("true") || v.equals("false")) return "Boolean";
        if (v.startsWith("TDec") || v.startsWith("#d") || v.startsWith("#D") || v.startsWith("#")) return "Dec";
        return "Dec";
    }

    private String deducirTipoArreglo(String idArr) {
        Simbolo s = buscarSimbolo(idArr);
        if (s != null && s.getTipo() != null) {
            return s.getTipo();
        }
        return Simbolo.deducirTipo(idArr);
    }

    private Simbolo buscarSimbolo(String id) {
        List<Simbolo> lista = mapaSimbolos.get(id);
        if (lista != null && !lista.isEmpty()) {
            return lista.get(lista.size() - 1);
        }
        return null;
    }

    private String normalizarLiteral(String val) {
        if (val == null) return "";
        if (val.matches("^-?[0-9]+$")) {
            return val + ".0";
        }
        return val;
    }

    private boolean esTipoCadena(String s) {
        if (s == null) return false;
        return s.startsWith("\"") || s.startsWith("'") || s.toLowerCase().startsWith("tcadena")
                || s.startsWith("@") || s.startsWith("TD@");
    }

    private boolean esTipoReal(String s) {
        if (s == null) return false;
        if (s.startsWith("$") || s.startsWith("TD$") || s.toLowerCase().startsWith("treal")) return true;
        if (s.matches("^-?[0-9]+\\.[0-9]+$")) return true;
        return false;
    }

    private boolean esTipoHex(String s) {
        if (s == null) return false;
        String l = s.toLowerCase();
        return l.startsWith("thex") || l.startsWith("0x") || l.startsWith("xl")
                || l.startsWith("#x") || l.startsWith("td#x");
    }

    private boolean esTipoOctal(String s) {
        if (s == null) return false;
        String l = s.toLowerCase();
        return l.startsWith("toct") || l.startsWith("xo") || l.startsWith("0c")
                || l.startsWith("#o") || l.startsWith("td#o");
    }

    private boolean esTipoBinario(String s) {
        if (s == null) return false;
        String l = s.toLowerCase();
        return l.startsWith("tbin") || l.startsWith("xb") || l.startsWith("0b")
                || l.startsWith("#b") || l.startsWith("td#b");
    }

    private boolean esFuncionPredefinida(String id) {
        if (id == null) return false;
        String s = id.toLowerCase();
        return s.equals("clear") || s.equals("chr") || s.equals("concat") || s.equals("copy") ||
               s.equals("cos") || s.equals("dec") || s.equals("inc") || s.equals("pow") ||
               s.equals("pred") || s.equals("sin") || s.equals("tan") || s.equals("sqr") || s.equals("sqrt") ||
               s.equals("sqrtv") || s.equals("str") || s.equals("strlen") || s.equals("succ") ||
               s.equals("val") || s.equals("len") || s.equals("isbool");
    }

    private String inferirTipoArgCI(String a0) {
        if (a0 == null || a0.isEmpty()) return "Dec";
        String l = a0.toLowerCase();
        if (l.startsWith("tbin") || l.startsWith("#b") || l.startsWith("xb") || l.startsWith("0b") || l.startsWith("td#b")) return "Bin";
        if (l.startsWith("toct") || l.startsWith("#o") || l.startsWith("xo") || l.startsWith("0c") || l.startsWith("td#o")) return "Oct";
        if (l.startsWith("thex") || l.startsWith("#x") || l.startsWith("xl") || l.startsWith("0x") || l.startsWith("td#x")) return "Hex";
        if (l.startsWith("texp") || a0.startsWith("¿") || a0.startsWith("\u00bf") || l.startsWith("td¿") || (a0.length() > 1 && a0.contains("^"))) return "exp";
        if (l.startsWith("treal") || a0.startsWith("$") || l.startsWith("td$") || a0.matches("^-?[0-9]+\\.[0-9]+$")) return "Real";
        return "Dec";
    }

    private String obtenerTipoRetornoPredefinida(String id, List<String> args) {
        if (id == null) return "Dec";
        String s = id.toLowerCase();
        if (s.equals("clear") || s.equals("copy") || s.equals("val")) {
            return "void";
        }
        if (s.equals("strlen") || s.equals("len")) {
            return "Dec";
        }
        if (s.equals("inc") || s.equals("dec")) {
            if (args != null && !args.isEmpty()) {
                return inferirTipoArgCI(args.get(0));
            }
            return "Dec";
        }
        if (s.equals("pow")) {
            if (args != null && !args.isEmpty()) {
                String t0 = inferirTipoArgCI(args.get(0));
                return "Real".equals(t0) ? "exp" : t0;
            }
            return "Dec";
        }
        if (s.equals("pred") || s.equals("succ")) {
            if (args != null && !args.isEmpty()) {
                String t0 = inferirTipoArgCI(args.get(0));
                if ("exp".equals(t0)) return "exp";
            }
            return "Real";
        }
        if (s.equals("chr") || s.equals("concat")) {
            return "Cadena";
        }
        if (s.equals("cos") || s.equals("sin") || s.equals("tan") || s.equals("sqr") || s.equals("sqrt") || s.equals("sqrtv")) {
            return "exp";
        }
        if (s.equals("isbool") || s.equals("str")) {
            return "Boolean";
        }
        return "Dec";
    }

    private String obtenerPrefijoTemporalFuncion(String nomFun) {
        if (nomFun == null || nomFun.isEmpty()) return "TD";
        char c0 = nomFun.charAt(0);
        char c1 = nomFun.length() > 1 ? Character.toUpperCase(nomFun.charAt(1)) : ' ';
        if (c0 == '#') {
            if (c1 == 'B') return "TB";
            if (c1 == 'O') return "TO";
            if (c1 == 'X') return "TH";
            return "TD";
        }
        if (c0 == '$') return "TR";
        if (c0 == '@') return "TC";
        if (c0 == '¿' || c0 == '\u00bf') return "TE";
        if (c0 == '¡' || c0 == '\u00a1') return "TBoo";
        return "TD";
    }

    private boolean esIdentificadorToken(Token t) {
        if (t == null) return false;
        String lx = t.getLexema();
        if (lx == null || lx.isEmpty()) return false;
        if (PalabrasReservadas.esPalabraReservada(lx)) return false;
        String lxLower = lx.toLowerCase();
        if (lxLower.equals("console") || lxLower.equals("console.log") || lxLower.equals("console.read")
                || lxLower.equals("log") || lxLower.equals("read") || lxLower.equals("main")) {
            return false;
        }
        char c = lx.charAt(0);
        return c == '#' || c == '$' || c == '@' || c == '¿' || c == '¡' || Character.isLetter(c) || c == '_';
    }

    private boolean esOperadorAdicional(String op) {
        return op.equals("<<") || op.equals(">>") || op.equals(">>>") ||
               op.equals("===") || op.equals("!==") || op.equalsIgnoreCase("is") ||
               op.equalsIgnoreCase("in");
    }

    private int getAmbito(int linea) {
        return mapaAmbitosPorLinea.getOrDefault(linea, 0);
    }

    private ConteoAmbitoCI getConteo(int amb) {
        return conteosPorAmbito.computeIfAbsent(amb, k -> new ConteoAmbitoCI(k));
    }

    private int saltarDeclaracion(List<Token> tv, int idx, int fin) {
        int i = idx;
        while (i < fin && !tv.get(i).getLexema().equals(";")
                && !tv.get(i).getLexema().equals("{")
                && !tv.get(i).getLexema().equalsIgnoreCase("fvar")) {
            i++;
        }
        if (i < fin && tv.get(i).getLexema().equals("{")) {
            i = buscarCierreLlave(tv, i, fin) + 1;
            if (i < fin && tv.get(i).getLexema().equals(";")) i++;
            return i;
        }
        if (i < fin && (tv.get(i).getLexema().equals(";") || tv.get(i).getLexema().equalsIgnoreCase("fvar"))) {
            i++;
        }
        return i;
    }

    private int buscarFinSentencia(List<Token> tv, int idx, int fin) {
        int i = idx;
        int nivelP = 0;
        int nivelL = 0;
        while (i < fin) {
            String lx = tv.get(i).getLexema();
            if (lx.equals("(") || lx.equals("[")) nivelP++;
            else if (lx.equals(")") || lx.equals("]")) nivelP--;
            else if (lx.equals("{")) nivelL++;
            else if (lx.equals("}")) {
                if (nivelL == 0 && nivelP == 0) return i;
                nivelL--;
            } else if (lx.equals(";") && nivelP == 0 && nivelL == 0) {
                return i;
            }
            i++;
        }
        return fin;
    }

    private int buscarCierreParentesis(List<Token> tokens, int idxAbre) {
        int nivel = 1;
        int j = idxAbre + 1;
        while (j < tokens.size() && nivel > 0) {
            String lx = tokens.get(j).getLexema();
            if (lx.equals("(")) nivel++;
            else if (lx.equals(")")) nivel--;
            if (nivel == 0) return j;
            j++;
        }
        return -1;
    }

    private int buscarCierreCorchete(List<Token> tokens, int idxAbre) {
        int nivel = 1;
        int j = idxAbre + 1;
        while (j < tokens.size() && nivel > 0) {
            String lx = tokens.get(j).getLexema();
            if (lx.equals("[")) nivel++;
            else if (lx.equals("]")) nivel--;
            if (nivel == 0) return j;
            j++;
        }
        return -1;
    }

    private int buscarCierreLlave(List<Token> tv, int idxAbre, int fin) {
        int nivel = 1;
        int j = idxAbre + 1;
        while (j < fin && nivel > 0) {
            Token tk = tv.get(j);
            if (tk.getLexema().equals("{")) nivel++;
            else if (tk.getLexema().equals("}")) nivel--;
            j++;
        }
        return j - 1;
    }

    private boolean esFinSentencia(String lx) {
        return lx.equals(";") || lx.equals("}");
    }

    private String construirCadenaTokens(List<Token> lista) {
        if (lista == null || lista.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (Token t : lista) {
            sb.append(t.getLexema());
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
                    if (stack.size() > 1) {
                        stack.pop();
                    }
                }
                idxReg++;
            }
            mapa.putIfAbsent(lin, (ambOpenedOnLine != -1 && stack.peek() != ambOpenedOnLine) ? ambOpenedOnLine : stack.peek());
        }
        return mapa;
    }
}
