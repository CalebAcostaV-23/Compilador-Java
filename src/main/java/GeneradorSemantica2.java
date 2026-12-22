import java.util.*;

public class GeneradorSemantica2 {

    private static class EvalRes {
        final String val;
        final String tipo;
        final boolean esTemporal;
        final String textoFmt;

        EvalRes(String val, String tipo, boolean esTemporal, String textoFmt) {
            this.val = val;
            this.tipo = tipo;
            this.esTemporal = esTemporal;
            this.textoFmt = textoFmt;
        }

        String valorParaParametro() {
            return esTemporal ? val : textoFmt;
        }
    }

    private final List<Token> tokens;
    private final List<Simbolo> simbolos;
    private final List<RegistroAmbito> regAmbitos;
    private final Map<Integer, Integer> mapaAmbitosPorLinea;
    private final Map<String, List<Simbolo>> mapaSimbolos;
    private final List<RegistroSemantica2> registros = new ArrayList<>();

    // Contadores correlativos de Temporales tipados (1-based)
    private int cntTBin = 1;
    private int cntTDec = 1;
    private int cntTOct = 1;
    private int cntTHex = 1;
    private int cntTReal = 1;
    private int cntTExp = 1;
    private int cntTCadena = 1;
    private int cntTBoolean = 1;

    private String funcionActiva = null;
    private String tipoFuncionActiva = null;
    private boolean funcionRetornoEmitido = false;
    private boolean enConsoleIO = false;

    public GeneradorSemantica2(List<Token> tokens, List<Simbolo> simbolos, List<RegistroAmbito> regAmbitos) {
        this.tokens = tokens != null ? tokens : Collections.emptyList();
        this.simbolos = simbolos != null ? simbolos : Collections.emptyList();
        this.regAmbitos = regAmbitos != null ? regAmbitos : Collections.emptyList();

        this.mapaSimbolos = new HashMap<>();
        for (Simbolo s : this.simbolos) {
            this.mapaSimbolos.computeIfAbsent(s.getId(), k -> new ArrayList<>()).add(s);
        }
        this.mapaAmbitosPorLinea = calcularAmbitosPorLinea(this.tokens, this.regAmbitos);
    }

    public static List<RegistroSemantica2> generar(List<Token> tokens, List<Simbolo> simbolos, List<RegistroAmbito> regAmbitos) {
        GeneradorSemantica2 gen = new GeneradorSemantica2(tokens, simbolos, regAmbitos);
        return gen.procesar();
    }

    public List<RegistroSemantica2> procesar() {
        List<Token> tv = new ArrayList<>();
        for (Token t : tokens) {
            if (t.getToken() != -1 && t.getToken() != -2) {
                tv.add(t);
            }
        }
        procesarBloqueSentencias(tv, 0, tv.size());
        return registros;
    }

    private void emitir(int lin, int cve, String funcion, String topePila, String valorReal, int amb) {
        registros.add(new RegistroSemantica2(lin, cve, funcion, topePila, "ACEPT", valorReal, amb));
    }

    private void procesarBloqueSentencias(List<Token> tv, int inicio, int fin) {
        int i = inicio;
        while (i < fin) {
            Token t = tv.get(i);
            int lin = t.getLinea();
            int amb = getAmbito(lin);
            String lex = t.getLexema();
            String lexLower = lex.toLowerCase();

            if (lex.equals(";") || lex.equals(",") || lex.equals("{") || lex.equals("}") ||
                lexLower.equals("inicio") || lexLower.equals("fin")) {
                i++;
                continue;
            }

            if (lexLower.equals("var") || lexLower.equals("reg") || lexLower.equals("fvar")) {
                i = saltarDeclaracion(tv, i, fin);
                continue;
            }
            if ((this.funcionActiva == null || this.funcionActiva.isEmpty())
                    && esIdentificadorToken(t) && i + 1 < fin && tv.get(i + 1).getLexema().equals("=")) {
                i = saltarDeclaracion(tv, i, fin);
                continue;
            }

            if (lexLower.equals("def")) {
                i = procesarDefinicionFuncion(tv, i, fin);
                continue;
            }
            if (lexLower.equals("main")) {
                i = procesarMain(tv, i, fin);
                continue;
            }
            if (lexLower.equals("if")) {
                i = procesarIf(tv, i, fin);
                continue;
            }
            if (lexLower.equals("while")) {
                i = procesarWhile(tv, i, fin);
                continue;
            }
            if (lexLower.equals("do")) {
                i = procesarDoWhile(tv, i, fin);
                continue;
            }
            if (lexLower.equals("for")) {
                i = procesarFor(tv, i, fin);
                continue;
            }
            if (lexLower.equals("switch")) {
                i = procesarSwitch(tv, i, fin);
                continue;
            }
            if (lexLower.equals("return")) {
                i = procesarReturn(tv, i, fin);
                continue;
            }
            if (lexLower.startsWith("console")) {
                i = procesarConsoleIO(tv, i, fin);
                continue;
            }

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

        String nomFun = "func";
        if (i + 1 < fin && esIdentificadorToken(tv.get(i + 1))) {
            nomFun = tv.get(i + 1).getLexema();
            i += 2;
        } else {
            i++;
        }

        Simbolo sf = buscarSimboloFuncion(nomFun);
        boolean esProc = (sf != null && "proc".equalsIgnoreCase(sf.getClase()))
                || (sf == null && !esIdentificadorTipado(nomFun));
        String tipoRet = esProc ? "TVoid" : (sf != null ? normalizarTipo(sf.getTipo()) : deducirTipoIdentificador(nomFun, amb));

        int ambDef = (sf != null) ? sf.getAmbito() : amb;
        if (esProc) {
            emitir(lin, 1110, "-", "proc", nomFun, ambDef);
        } else {
            emitir(lin, 1120, "-", "func", nomFun, ambDef);
        }

        String antFun = this.funcionActiva;
        String antTipo = this.tipoFuncionActiva;
        boolean antRet = this.funcionRetornoEmitido;
        this.funcionActiva = nomFun;
        this.tipoFuncionActiva = tipoRet;
        this.funcionRetornoEmitido = false;

        // Saltar parámetros
        if (i < fin && tv.get(i).getLexema().equals("(")) {
            int nivel = 1;
            i++;
            while (i < fin && nivel > 0) {
                if (tv.get(i).getLexema().equals("(")) nivel++;
                else if (tv.get(i).getLexema().equals(")")) nivel--;
                i++;
            }
        }

        // Saltar declaraciones locales y procesar defs anidados
        while (i < fin) {
            String lx = tv.get(i).getLexema();
            if (lx.equalsIgnoreCase("main") || lx.equals("{")) break;
            if (lx.equals(";")) { i++; continue; }
            if (lx.equalsIgnoreCase("def")) {
                i = procesarDefinicionFuncion(tv, i, fin);
                continue;
            }
            if (lx.equalsIgnoreCase("var") || lx.equalsIgnoreCase("const") || lx.equalsIgnoreCase("reg")) {
                i++;
                while (i < fin && !tv.get(i).getLexema().equals(";") && !tv.get(i).getLexema().equals("{")) i++;
                if (i < fin && tv.get(i).getLexema().equals("{")) {
                    i = buscarCierreLlave(tv, i, fin) + 1;
                } else if (i < fin && tv.get(i).getLexema().equals(";")) {
                    i++;
                }
                continue;
            }
            break;
        }

        if (i < fin && tv.get(i).getLexema().equalsIgnoreCase("main")) {
            i++;
            if (i < fin && tv.get(i).getLexema().equals("(")) {
                while (i < fin && !tv.get(i).getLexema().equals(")")) i++;
                if (i < fin && tv.get(i).getLexema().equals(")")) i++;
            }
        }

        int ambCuerpo = (i < fin) ? getAmbito(tv.get(i).getLinea()) : amb;

        if (i < fin && tv.get(i).getLexema().equals("{")) {
            int iniCuerpo = i + 1;
            int finCuerpo = buscarCierreLlave(tv, i, fin);
            procesarBloqueSentencias(tv, iniCuerpo, finCuerpo);
            if (esProc) {
                emitir(lin, 1140, "-", "TVoid", nomFun, ambCuerpo);
            }
            this.funcionActiva = antFun;
            this.tipoFuncionActiva = antTipo;
            this.funcionRetornoEmitido = antRet;
            return finCuerpo + 1;
        }

        if (esProc) {
            emitir(lin, 1140, "-", "TVoid", nomFun, ambCuerpo);
        }
        this.funcionActiva = antFun;
        this.tipoFuncionActiva = antTipo;
        this.funcionRetornoEmitido = antRet;
        return i;
    }

    private int procesarMain(List<Token> tv, int idx, int fin) {
        int i = idx + 1;
        String antFun = this.funcionActiva;
        this.funcionActiva = "main";

        if (i < fin && tv.get(i).getLexema().equals("(")) {
            while (i < fin && !tv.get(i).getLexema().equals(")")) i++;
            if (i < fin && tv.get(i).getLexema().equals(")")) i++;
        }

        if (i < fin && tv.get(i).getLexema().equals("{")) {
            int iniCuerpo = i + 1;
            int finCuerpo = buscarCierreLlave(tv, i, fin);
            procesarBloqueSentencias(tv, iniCuerpo, finCuerpo);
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

        int idxAbre = i + 1;
        while (idxAbre < fin && !tv.get(idxAbre).getLexema().equals("(")) idxAbre++;
        List<Token> condTokens = new ArrayList<>();
        int idxCierra = extraerEntreParentesis(tv, idxAbre, fin, condTokens);

        EvalRes resCond = evaluarExpresionCompleta(condTokens, amb, lin);
        emitir(lin, 1010, "-", "TBoolean", resCond.val, amb);

        int k = idxCierra;
        while (k < fin && !tv.get(k).getLexema().equals("{") && !esFinSentencia(tv.get(k).getLexema())) k++;
        if (k < fin && tv.get(k).getLexema().equals("{")) {
            int finThen = buscarCierreLlave(tv, k, fin);
            procesarBloqueSentencias(tv, k + 1, finThen);
            k = finThen + 1;
        }

        while (k < fin && tv.get(k).getLexema().equals(";")) k++;
        while (k < fin && tv.get(k).getLexema().equalsIgnoreCase("elseif")) {
            int linEI = tv.get(k).getLinea();
            int ambEI = getAmbito(linEI);
            int idxAbreEI = k + 1;
            while (idxAbreEI < fin && !tv.get(idxAbreEI).getLexema().equals("(")) idxAbreEI++;
            List<Token> condEI = new ArrayList<>();
            int idxCierraEI = extraerEntreParentesis(tv, idxAbreEI, fin, condEI);

            EvalRes resCondEI = evaluarExpresionCompleta(condEI, ambEI, linEI);
            emitir(linEI, 1011, "-", "TBoolean", resCondEI.val, ambEI);

            int bodyStart = idxCierraEI;
            while (bodyStart < fin && !tv.get(bodyStart).getLexema().equals("{") && !esFinSentencia(tv.get(bodyStart).getLexema())) bodyStart++;
            if (bodyStart < fin && tv.get(bodyStart).getLexema().equals("{")) {
                int bodyEnd = buscarCierreLlave(tv, bodyStart, fin);
                procesarBloqueSentencias(tv, bodyStart + 1, bodyEnd);
                k = bodyEnd + 1;
            } else {
                k = bodyStart;
            }
            while (k < fin && tv.get(k).getLexema().equals(";")) k++;
        }

        if (k < fin && tv.get(k).getLexema().equalsIgnoreCase("else")) {
            k++;
            if (k < fin && tv.get(k).getLexema().equals("{")) {
                int finElse = buscarCierreLlave(tv, k, fin);
                procesarBloqueSentencias(tv, k + 1, finElse);
                k = finElse + 1;
            }
        }
        return k;
    }

    private int procesarWhile(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);

        int idxAbre = i + 1;
        while (idxAbre < fin && !tv.get(idxAbre).getLexema().equals("(")) idxAbre++;
        List<Token> condTokens = new ArrayList<>();
        int idxCierra = extraerEntreParentesis(tv, idxAbre, fin, condTokens);

        EvalRes resCond = evaluarExpresionCompleta(condTokens, amb, lin);
        emitir(lin, 1012, "-", "TBoolean", resCond.val, amb);

        int k = idxCierra;
        while (k < fin && !tv.get(k).getLexema().equals("{")) k++;
        if (k < fin && tv.get(k).getLexema().equals("{")) {
            int finCuerpo = buscarCierreLlave(tv, k, fin);
            procesarBloqueSentencias(tv, k + 1, finCuerpo);
            k = finCuerpo + 1;
        }
        return k;
    }

    private int procesarDoWhile(List<Token> tv, int idx, int fin) {
        int k = idx + 1;
        while (k < fin && !tv.get(k).getLexema().equals("{")) k++;
        if (k < fin && tv.get(k).getLexema().equals("{")) {
            int finCuerpo = buscarCierreLlave(tv, k, fin);
            procesarBloqueSentencias(tv, k + 1, finCuerpo);
            k = finCuerpo + 1;
        }

        while (k < fin && !tv.get(k).getLexema().equalsIgnoreCase("while")) k++;
        if (k < fin && tv.get(k).getLexema().equalsIgnoreCase("while")) {
            int linW = tv.get(k).getLinea();
            int ambW = getAmbito(linW);
            k++;
            if (k < fin && tv.get(k).getLexema().equals("(")) {
                List<Token> condTokens = new ArrayList<>();
                k = extraerEntreParentesis(tv, k, fin, condTokens);
                EvalRes resCond = evaluarExpresionCompleta(condTokens, ambW, linW);
                emitir(linW, 1013, "-", "TBoolean", resCond.val, ambW);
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
        int idxCierra = extraerEntreParentesis(tv, idxAbre, fin, cuerpoHeader);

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
            List<Token> elemTokens = cuerpoHeader.subList(0, idxColon);
            List<Token> arrTokens = cuerpoHeader.subList(idxColon + 1, cuerpoHeader.size());
            String elemVar = elemTokens.isEmpty() ? "" : elemTokens.get(elemTokens.size() - 1).getLexema();
            String arrVar = arrTokens.isEmpty() ? "" : arrTokens.get(0).getLexema();

            if (!arrVar.isEmpty()) {
                emitir(lin, 1100, "-", "id", arrVar, amb);
                Simbolo sArr = buscarSimboloEnAmbito(arrVar, amb);
                boolean esArr = sArr != null && sArr.getClase() != null && sArr.getClase().toLowerCase().contains("arr");
                String tipoArr = sArr != null ? normalizarTipo(sArr.getTipo()) : deducirTipoIdentificador(arrVar, amb);
                if (!esArr && "TCadena".equals(tipoArr)) {
                    emitir(lin, 1083, "-", deducirTipoIdentificador(elemVar, amb), elemVar, amb);
                } else {
                    emitir(lin, 1084, "-", "Arr " + tipoArr, arrVar, amb);
                }
            }

            int k = idxCierra;
            while (k < fin && !tv.get(k).getLexema().equals("{")) k++;
            if (k < fin && tv.get(k).getLexema().equals("{")) {
                int finCuerpo = buscarCierreLlave(tv, k, fin);
                procesarBloqueSentencias(tv, k + 1, finCuerpo);
                k = finCuerpo + 1;
            }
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

        if (!pInit.isEmpty()) {
            for (List<Token> subInit : dividirPorComaTopLevel(pInit)) {
                procesarInitFor(subInit, amb, lin);
            }
        }
        if (!pCond.isEmpty()) {
            EvalRes resCond = evaluarExpresionCompleta(pCond, amb, lin);
            emitir(lin, 1081, "-", "TBoolean", resCond.val, amb);
        }
        if (!pInc.isEmpty()) {
            for (List<Token> subInc : dividirPorComaTopLevel(pInc)) {
                procesarIncFor(subInc, amb, lin);
            }
        }

        int k = idxCierra;
        while (k < fin && !tv.get(k).getLexema().equals("{") && !tv.get(k).getLexema().equals(";")) k++;
        if (k < fin && tv.get(k).getLexema().equals("{")) {
            int finCuerpo = buscarCierreLlave(tv, k, fin);
            procesarBloqueSentencias(tv, k + 1, finCuerpo);
            k = finCuerpo + 1;
        } else if (k < fin && tv.get(k).getLexema().equals(";")) {
            k++;
        }
        return k;
    }

    private void procesarInitFor(List<Token> subInit, int amb, int lin) {
        if (subInit == null || subInit.isEmpty()) return;
        int idxAsig = -1;
        for (int i = 0; i < subInit.size(); i++) {
            if (GeneradorPrefijo.esOperadorAsignacion(subInit.get(i).getLexema())) {
                idxAsig = i;
                break;
            }
        }
        if (idxAsig > 0) {
            String lhsId = subInit.get(0).getLexema();
            List<Token> rhs = subInit.subList(idxAsig + 1, subInit.size());
            evaluarExpresionCompleta(rhs, amb, lin);
            emitir(lin, 1080, "-", "id", lhsId, amb);
        } else {
            procesarSentenciaAsignacionOExpresion(subInit, amb, lin);
        }
    }

    private void procesarIncFor(List<Token> subInc, int amb, int lin) {
        if (subInc == null || subInc.isEmpty()) return;
        for (int i = 0; i < subInc.size(); i++) {
            String lx = subInc.get(i).getLexema();
            if (lx.equals("++") || lx.equals("--")) {
                String idVar = (i > 0) ? subInc.get(i - 1).getLexema() : (i + 1 < subInc.size() ? subInc.get(i + 1).getLexema() : "");
                if (!idVar.isEmpty()) {
                    emitir(lin, 1100, "-", "id", idVar, amb);
                    emitir(lin, 1070, "-", deducirTipoIdentificador(idVar, amb), idVar, amb);
                    emitir(lin, 1082, "-", "++/--", idVar, amb);
                }
                return;
            }
        }
        procesarSentenciaAsignacionOExpresion(subInc, amb, lin);
    }

    private int procesarSwitch(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);

        int idxAbre = i + 1;
        while (idxAbre < fin && !tv.get(idxAbre).getLexema().equals("(")) idxAbre++;
        List<Token> expTokens = new ArrayList<>();
        int idxCierra = extraerEntreParentesis(tv, idxAbre, fin, expTokens);

        EvalRes valSwitch = evaluarExpresionCompleta(expTokens, amb, lin);
        emitir(lin, 1060, "-", "TDec/TCadena", valSwitch.val, amb);
        String tipoSwitch = valSwitch.tipo != null ? valSwitch.tipo : "TDec";

        int k = idxCierra;
        while (k < fin && !tv.get(k).getLexema().equals("{")) k++;
        if (k < fin && tv.get(k).getLexema().equals("{")) {
            int finSwitch = buscarCierreLlave(tv, k, fin);
            int m = k + 1;
            while (m < finSwitch) {
                Token tm = tv.get(m);
                String lx = tm.getLexema().toLowerCase();
                if (lx.equals("case")) {
                    int linCase = tm.getLinea();
                    int ambCase = getAmbito(linCase);
                    m++;
                    List<Token> valCaseTokens = new ArrayList<>();
                    while (m < finSwitch && !tv.get(m).getLexema().equals(":") && !tv.get(m).getLexema().equals("{")) {
                        valCaseTokens.add(tv.get(m));
                        m++;
                    }
                    if (m < finSwitch && tv.get(m).getLexema().equals(":")) m++;
                    EvalRes valCase = evaluarExpresionCompleta(valCaseTokens, ambCase, linCase);
                    emitir(linCase, 1061, "-", tipoSwitch, valCase.val, ambCase);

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
                        m++;
                        if (m < finSwitch && tv.get(m).getLexema().equals(";")) m++;
                    }
                } else if (lx.equals("default")) {
                    m++;
                    if (m < finSwitch && tv.get(m).getLexema().equals(":")) m++;
                    int iniDefBody = m;
                    int nivDef = 0;
                    while (m < finSwitch) {
                        String lm = tv.get(m).getLexema();
                        if (lm.equals("{")) nivDef++;
                        else if (lm.equals("}")) nivDef--;
                        else if (nivDef == 0 && (lm.equalsIgnoreCase("break") || lm.equalsIgnoreCase("case"))) {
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
        return k;
    }

    private int procesarReturn(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);
        i++;

        List<Token> retTokens = new ArrayList<>();
        while (i < fin && !tv.get(i).getLexema().equals(";")) {
            retTokens.add(tv.get(i));
            i++;
        }
        if (i < fin && tv.get(i).getLexema().equals(";")) i++;

        EvalRes res = retTokens.isEmpty()
                ? new EvalRes("", "TVoid", false, "")
                : evaluarExpresionCompleta(retTokens, amb, lin);

        if (!funcionRetornoEmitido && funcionActiva != null) {
            emitir(lin, 1130, "-", "return", funcionActiva, amb);
            funcionRetornoEmitido = true;
        }
        String tipoEsperado = (tipoFuncionActiva != null && !tipoFuncionActiva.isEmpty()) ? tipoFuncionActiva : res.tipo;
        emitir(lin, 1131, "-", tipoEsperado, res.val, amb);
        return i;
    }

    private int procesarConsoleIO(List<Token> tv, int idx, int fin) {
        int i = idx;
        int lin = tv.get(i).getLinea();
        int amb = getAmbito(lin);

        i++;
        while (i < fin && (tv.get(i).getLexema().equals(".") ||
                           tv.get(i).getLexema().equalsIgnoreCase("log") ||
                           tv.get(i).getLexema().equalsIgnoreCase("read"))) {
            i++;
        }

        List<List<Token>> listaArgs = new ArrayList<>();
        if (i < fin && tv.get(i).getLexema().equals("(")) {
            listaArgs = extraerArgumentosLlamada(tv, i);
            int cierre = buscarCierreParentesis(tv, i);
            i = (cierre >= 0) ? cierre + 1 : fin;
        }
        boolean antConsole = this.enConsoleIO;
        this.enConsoleIO = true;
        for (List<Token> aToks : listaArgs) {
            evaluarExpresionCompleta(aToks, amb, lin);
        }
        this.enConsoleIO = antConsole;
        if (i < fin && tv.get(i).getLexema().equals(";")) i++;
        return i;
    }

    private void procesarSentenciaAsignacionOExpresion(List<Token> sent, int amb, int lin) {
        if (sent == null || sent.isEmpty()) return;

        int idxAsig = -1;
        int np = 0, nc = 0;
        for (int i = 0; i < sent.size(); i++) {
            String lx = sent.get(i).getLexema();
            if (lx.equals("(")) np++; else if (lx.equals(")")) np--;
            else if (lx.equals("[")) nc++; else if (lx.equals("]")) nc--;
            else if (np == 0 && nc == 0 && GeneradorPrefijo.esOperadorAsignacion(lx)) {
                idxAsig = i;
                break;
            }
        }

        if (idxAsig > 0) {
            String opAsig = sent.get(idxAsig).getLexema();
            List<Token> lhsTokens = sent.subList(0, idxAsig);
            List<Token> rhsTokens = sent.subList(idxAsig + 1, sent.size());

            String lhsId;
            String tipoLhs;
            if (lhsTokens.size() >= 4 && esIdentificadorToken(lhsTokens.get(0)) && lhsTokens.get(1).getLexema().equals("[")) {
                EvalRes lhsArr = evaluarAccesoArreglo(lhsTokens, amb, lin);
                lhsId = lhsArr.val;
                tipoLhs = lhsArr.tipo;
            } else {
                lhsId = lhsTokens.get(0).getLexema();
                emitir(lin, 1100, "-", "id", lhsId, amb);
                tipoLhs = deducirTipoIdentificador(lhsId, amb);
            }
            emitir(lin, 1090, "-", "Var/Par/Arr", lhsId, amb);

            EvalRes resRhs = evaluarExpresionCompleta(rhsTokens, amb, lin);
            emitir(lin, getCveAsignacion(opAsig), "-", tipoLhs, resRhs.val, amb);
            return;
        }

        // Unarios ++ o --
        for (int i = 0; i < sent.size(); i++) {
            String lx = sent.get(i).getLexema();
            if (lx.equals("++") || lx.equals("--")) {
                String idVar = (i > 0) ? sent.get(i - 1).getLexema() : (i + 1 < sent.size() ? sent.get(i + 1).getLexema() : "");
                if (!idVar.isEmpty()) {
                    emitir(lin, 1100, "-", "id", idVar, amb);
                    emitir(lin, 1070, "-", deducirTipoIdentificador(idVar, amb), idVar, amb);
                }
                return;
            }
        }

        // CLEAR standalone
        if (sent.size() == 1 && sent.get(0).getLexema().equalsIgnoreCase("clear")) {
            emitir(lin, 2001, "CLEAR", "Sin parámetros", "-", amb);
            emitir(lin, 2011, "CLEAR", "TVoid", "TVoid", amb);
            return;
        }

        // Llamada suelta
        if (sent.size() >= 3 && (esIdentificadorToken(sent.get(0)) || esFuncionPredefinida(sent.get(0).getLexema()))
                && sent.get(1).getLexema().equals("(")) {
            evaluarLlamadaFuncion(sent, amb, lin);
            return;
        }

        evaluarExpresionCompleta(sent, amb, lin);
    }

    private EvalRes evaluarAccesoArreglo(List<Token> arrTokens, int amb, int lin) {
        String idArr = arrTokens.get(0).getLexema();
        emitir(lin, 1100, "-", "id", idArr, amb);

        Simbolo sArr = buscarSimboloEnAmbito(idArr, amb);
        List<Integer> limites = parsearLimitesDeclarados(sArr != null ? sArr.getTarr() : null);
        int numDims = !limites.isEmpty() ? limites.size() : 1;

        List<List<Token>> listaIndices = extraerIndicesArreglo(arrTokens, 1);
        boolean antConsole = this.enConsoleIO;
        this.enConsoleIO = false;
        for (int d = 0; d < listaIndices.size(); d++) {
            List<Token> idxToks = listaIndices.get(d);
            EvalRes idxEval = evaluarExpresionCompleta(idxToks, amb, lin);
            emitir(lin, 1030, "-", "Dim " + numDims, idArr, amb);
            emitir(lin, 1040, "-", "TDec", idxEval.val, amb);
            int lim = (d < limites.size()) ? limites.get(d) : 0;
            String rangoStr = (lim > 0) ? ("0.." + (lim - 1)) : "0..0";
            emitir(lin, 1050, "-", rangoStr, idxEval.val, amb);
        }
        this.enConsoleIO = antConsole;

        String tipoBase = deducirTipoArreglo(idArr, amb);
        return new EvalRes(idArr, tipoBase, false, formatearTokens(arrTokens));
    }

    private EvalRes evaluarLlamadaFuncion(List<Token> callTokens, int amb, int lin) {
        String nomFun = callTokens.get(0).getLexema();
        String nomLower = nomFun.toLowerCase();
        List<List<Token>> listaArgs = extraerArgumentosLlamada(callTokens, 1);

        if (esFuncionPredefinida(nomLower)) {
            boolean antConsole = this.enConsoleIO;
            this.enConsoleIO = false;
            EvalRes r = evaluarLlamadaPredefinida(nomLower, listaArgs, amb, lin);
            this.enConsoleIO = antConsole;
            return r;
        }

        // Llamada a función/procedimiento de usuario
        emitir(lin, 1100, "-", "id", nomFun, amb);

        boolean antConsole = this.enConsoleIO;
        this.enConsoleIO = false;
        List<EvalRes> argsEval = new ArrayList<>();
        for (List<Token> argToks : listaArgs) {
            argsEval.add(evaluarExpresionCompleta(argToks, amb, lin));
        }
        this.enConsoleIO = antConsole;

        List<Simbolo> paramsFormales = obtenerParametrosFormales(nomFun);
        for (int p = 0; p < argsEval.size(); p++) {
            EvalRes a = argsEval.get(p);
            String valParam = a.valorParaParametro();
            String nomParam = (p < paramsFormales.size()) ? paramsFormales.get(p).getId() : ("p" + (p + 1));
            String tipoParam = (p < paramsFormales.size()) ? normalizarTipo(paramsFormales.get(p).getTipo()) : a.tipo;
            emitir(lin, 1150, "-", nomParam, valParam, amb);
            emitir(lin, 1160, "-", tipoParam, valParam, amb);
        }

        Simbolo sf = buscarSimboloFuncion(nomFun);
        String tipoRet = (sf != null && "proc".equalsIgnoreCase(sf.getClase()))
                ? "TVoid"
                : (sf != null ? normalizarTipo(sf.getTipo()) : deducirTipoIdentificador(nomFun, amb));

        StringBuilder sbCall = new StringBuilder(nomFun).append("(");
        for (int p = 0; p < argsEval.size(); p++) {
            if (p > 0) sbCall.append(", ");
            sbCall.append(argsEval.get(p).valorParaParametro());
        }
        sbCall.append(")");
        return new EvalRes(nomFun, tipoRet, false, sbCall.toString());
    }

    private EvalRes evaluarLlamadaPredefinida(String nomLower, List<List<Token>> listaArgs, int amb, int lin) {
        if ("clear".equals(nomLower)) {
            emitir(lin, 2001, "CLEAR", "Sin parámetros", "-", amb);
            emitir(lin, 2011, "CLEAR", "TVoid", "TVoid", amb);
            return new EvalRes("TVoid", "TVoid", false, "CLEAR");
        }

        ValidadorSemantico3.DefinicionFuncion def = ValidadorSemantico3.obtener(nomLower);
        List<EvalRes> argsEval = new ArrayList<>();

        // Evaluar y emitir cada parámetro en orden (intercalado: id del arg -> regla 200x del arg)
        for (int p = 0; p < listaArgs.size(); p++) {
            List<Token> argToks = listaArgs.get(p);
            EvalRes a = evaluarExpresionCompleta(argToks, amb, lin);
            argsEval.add(a);

            if (def != null && p < def.params.size()) {
                ValidadorSemantico3.ParamDef pdef = def.params.get(p);
                String tope = ajustarTopePilaSem3(pdef.cveEntrada, pdef.topePilaEntrada);
                emitir(lin, pdef.cveEntrada, pdef.nombreParam, tope, a.valorParaParametro(), amb);
            }
        }

        // Tipo de salida y temporal
        String tipoSal = obtenerTipoSalidaPredefinida(nomLower, argsEval);
        int cveSal = (def != null) ? def.cveSalida : 2011;
        String nomOficial = (def != null) ? def.nombre : nomLower;

        if ("TVoid".equals(tipoSal)) {
            emitir(lin, cveSal, nomOficial, "TVoid", "TVoid", amb);
            return new EvalRes("TVoid", "TVoid", false, nomOficial);
        } else {
            String temp = nuevoTemporal(tipoSal);
            emitir(lin, cveSal, nomOficial, tipoSal, temp, amb);
            return new EvalRes(temp, tipoSal, true, temp);
        }
    }

    private String ajustarTopePilaSem3(int cveEntrada, String defTope) {
        if (cveEntrada == 2006) return "TId Cadena";
        if (cveEntrada == 2007) return "TSolo Id Bin/TDec/TOct/THex";
        return defTope;
    }

    private String obtenerTipoSalidaPredefinida(String nomLower, List<EvalRes> argsEval) {
        String t0 = (!argsEval.isEmpty() && argsEval.get(0).tipo != null) ? argsEval.get(0).tipo : "TDec";
        switch (nomLower) {
            case "clear":
            case "copy":
            case "val":
                return "TVoid";
            case "sqrt":
            case "sqrtv":
            case "sin":
            case "cos":
            case "tan":
            case "sqr":
                return "Texp";
            case "pow":
                if ("TReal".equals(t0) || "Texp".equals(t0)) return "Texp";
                return t0;
            case "strlen":
                return "TDec";
            case "concat":
            case "chr":
                return "TCadena";
            case "str":
                return "TBoolean";
            case "pred":
            case "succ":
                return "Texp".equals(t0) ? "Texp" : "TReal";
            case "inc":
            case "dec":
                if ("TBin".equals(t0) || "TOct".equals(t0) || "THex".equals(t0)) return t0;
                return "TDec";
            default:
                return "TDec";
        }
    }

    private EvalRes evaluarExpresionCompleta(List<Token> exprTokens, int amb, int lin) {
        if (exprTokens == null || exprTokens.isEmpty()) return new EvalRes("", "TDec", false, "");
        int[] pos = new int[]{0};
        return parseExprTernario(exprTokens, pos, amb, lin);
    }

    private EvalRes parseExprTernario(List<Token> tk, int[] pos, int amb, int lin) {
        EvalRes val = parseExprOr(tk, pos, amb, lin);
        if (pos[0] < tk.size() && tk.get(pos[0]).getLexema().equals("?")) {
            pos[0] = tk.size();
        }
        return val;
    }

    private EvalRes parseExprOr(List<Token> tk, int[] pos, int amb, int lin) {
        EvalRes izq = parseExprAnd(tk, pos, amb, lin);
        while (pos[0] < tk.size()) {
            String op = tk.get(pos[0]).getLexema();
            if (op.equals("||") || op.equals("|")) {
                pos[0]++;
                EvalRes der = parseExprAnd(tk, pos, amb, lin);
                izq = emitirOpBinaria(op, izq, der);
            } else break;
        }
        return izq;
    }

    private EvalRes parseExprAnd(List<Token> tk, int[] pos, int amb, int lin) {
        EvalRes izq = parseExprRel(tk, pos, amb, lin);
        while (pos[0] < tk.size()) {
            String op = tk.get(pos[0]).getLexema();
            if (op.equals("&&") || op.equals("&")) {
                pos[0]++;
                EvalRes der = parseExprRel(tk, pos, amb, lin);
                izq = emitirOpBinaria(op, izq, der);
            } else break;
        }
        return izq;
    }

    private EvalRes parseExprRel(List<Token> tk, int[] pos, int amb, int lin) {
        EvalRes izq = parseExprSimple(tk, pos, amb, lin);
        while (pos[0] < tk.size()) {
            String op = tk.get(pos[0]).getLexema();
            if (op.equals("<") || op.equals("<=") || op.equals(">") || op.equals(">=")
                    || op.equals("==") || op.equals("!=") || op.equals("<>")
                    || op.equals("===") || op.equals("!==")) {
                pos[0]++;
                EvalRes der = parseExprSimple(tk, pos, amb, lin);
                izq = emitirOpBinaria(op, izq, der);
            } else break;
        }
        return izq;
    }

    private EvalRes parseExprSimple(List<Token> tk, int[] pos, int amb, int lin) {
        EvalRes izq = parseExprTermino(tk, pos, amb, lin);
        while (pos[0] < tk.size()) {
            String op = tk.get(pos[0]).getLexema();
            if (op.equals("+") || op.equals("-") || op.equals("<<") || op.equals(">>") || op.equals(">>>")) {
                pos[0]++;
                EvalRes der = parseExprTermino(tk, pos, amb, lin);
                izq = emitirOpBinaria(op, izq, der);
            } else break;
        }
        return izq;
    }

    private EvalRes parseExprTermino(List<Token> tk, int[] pos, int amb, int lin) {
        EvalRes izq = parseExprElevacion(tk, pos, amb, lin);
        while (pos[0] < tk.size()) {
            String op = tk.get(pos[0]).getLexema();
            if (op.equals("*") || op.equals("/") || op.equals("//") || op.equals("%") || op.equals("#")) {
                pos[0]++;
                EvalRes der = parseExprElevacion(tk, pos, amb, lin);
                izq = emitirOpBinaria(op, izq, der);
            } else break;
        }
        return izq;
    }

    private EvalRes parseExprElevacion(List<Token> tk, int[] pos, int amb, int lin) {
        EvalRes izq = parseExprUnario(tk, pos, amb, lin);
        if (pos[0] < tk.size()) {
            String op = tk.get(pos[0]).getLexema();
            if (op.equals("^") || op.equals("**")) {
                pos[0]++;
                EvalRes der = parseExprElevacion(tk, pos, amb, lin);
                return emitirOpBinaria(op, izq, der);
            }
        }
        return izq;
    }

    private EvalRes parseExprUnario(List<Token> tk, int[] pos, int amb, int lin) {
        if (pos[0] >= tk.size()) return new EvalRes("", "TDec", false, "");
        String lx = tk.get(pos[0]).getLexema();
        if (lx.equals("!")) {
            pos[0]++;
            EvalRes sub = parseExprUnario(tk, pos, amb, lin);
            emitir(lin, 1070, "-", "TBoolean", sub.val, amb);
            return new EvalRes(sub.val, "TBoolean", sub.esTemporal, sub.val);
        }
        if (lx.equals("~")) {
            pos[0]++;
            EvalRes sub = parseExprUnario(tk, pos, amb, lin);
            emitir(lin, 1070, "-", "TDec/TBin/TOct/THex", sub.val, amb);
            return sub;
        }
        if (lx.equals("++") || lx.equals("--")) {
            pos[0]++;
            EvalRes sub = parseExprPrimario(tk, pos, amb, lin);
            emitir(lin, 1070, "-", sub.tipo, sub.val, amb);
            return sub;
        }
        if (lx.equals("+") || lx.equals("-")) {
            pos[0]++;
            EvalRes sub = parseExprUnario(tk, pos, amb, lin);
            if (lx.equals("-") && !sub.val.isEmpty() && !sub.val.startsWith("-")) {
                return new EvalRes("-" + sub.val, sub.tipo, sub.esTemporal, "-" + sub.textoFmt);
            }
            return sub;
        }
        return parseExprPrimario(tk, pos, amb, lin);
    }

    private EvalRes parseExprPrimario(List<Token> tk, int[] pos, int amb, int lin) {
        if (pos[0] >= tk.size()) return new EvalRes("", "TDec", false, "");
        Token t = tk.get(pos[0]);
        String lx = t.getLexema();

        if (lx.equals("(")) {
            pos[0]++;
            EvalRes val = parseExprTernario(tk, pos, amb, lin);
            if (pos[0] < tk.size() && tk.get(pos[0]).getLexema().equals(")")) {
                pos[0]++;
            }
            return val;
        }

        if ((esIdentificadorToken(t) || esFuncionPredefinida(lx))
                && pos[0] + 1 < tk.size() && tk.get(pos[0] + 1).getLexema().equals("(")) {
            int cierre = buscarCierreParentesis(tk, pos[0] + 1);
            int finCall = (cierre >= 0) ? cierre + 1 : tk.size();
            List<Token> subCall = tk.subList(pos[0], finCall);
            pos[0] = finCall;
            return evaluarLlamadaFuncion(subCall, amb, lin);
        }

        if (esIdentificadorToken(t) && pos[0] + 1 < tk.size() && tk.get(pos[0] + 1).getLexema().equals("[")) {
            int cierre = buscarCierreCorchete(tk, pos[0] + 1);
            int finArr = (cierre >= 0) ? cierre + 1 : tk.size();
            List<Token> subArr = tk.subList(pos[0], finArr);
            pos[0] = finArr;
            return evaluarAccesoArreglo(subArr, amb, lin);
        }

        pos[0]++;
        if (esIdentificadorToken(t)) {
            emitir(lin, 1100, "-", "id", lx, amb);
            String tipo = deducirTipoIdentificador(lx, amb);
            return new EvalRes(lx, tipo, false, lx);
        }

        String tipoLit = deducirTipoLiteral(lx);
        return new EvalRes(lx, tipoLit, false, lx);
    }

    private EvalRes emitirOpBinaria(String op, EvalRes op1, EvalRes op2) {
        String tipoRes = deducirTipoOperacion(op, op1.tipo, op2.tipo);
        if (enConsoleIO) {
            return new EvalRes(op1.val, tipoRes, false, op1.textoFmt + " " + op + " " + op2.textoFmt);
        }
        String temp = nuevoTemporal(tipoRes);
        return new EvalRes(temp, tipoRes, true, temp);
    }

    private String nuevoTemporal(String tipo) {
        switch (tipo) {
            case "TBin":     return "TBin" + (cntTBin++);
            case "TDec":     return "TDec" + (cntTDec++);
            case "TOct":     return "TOct" + (cntTOct++);
            case "THex":     return "THex" + (cntTHex++);
            case "TReal":    return "TReal" + (cntTReal++);
            case "Texp":     return "Texp" + (cntTExp++);
            case "TCadena":  return "TCadena" + (cntTCadena++);
            case "TBoolean": return "TBoolean" + (cntTBoolean++);
            default:         return "TDec" + (cntTDec++);
        }
    }

    private String deducirTipoOperacion(String op, String t1, String t2) {
        if (op.equals("<") || op.equals("<=") || op.equals(">") || op.equals(">=")
                || op.equals("==") || op.equals("!=") || op.equals("<>")
                || op.equals("===") || op.equals("!==")
                || op.equals("&&") || op.equals("&") || op.equals("||") || op.equals("|")
                || (op.equals("#") && ("TBoolean".equals(t1) || "TBoolean".equals(t2)))) {
            return "TBoolean";
        }
        if ("TCadena".equals(t1) || "TCadena".equals(t2)) return "TCadena";
        if (op.equals("/") || op.equals("//")) {
            if ("Texp".equals(t1) || "Texp".equals(t2)) return "Texp";
            return "TReal";
        }
        if (op.equals("^") || op.equals("**")) {
            if ("Texp".equals(t1) || "Texp".equals(t2)) return "Texp";
            if ("TReal".equals(t1) || "TReal".equals(t2)) return "TReal";
            return t1 != null ? t1 : "TDec";
        }
        if ("Texp".equals(t1) || "Texp".equals(t2)) return "Texp";
        if ("TReal".equals(t1) || "TReal".equals(t2)) return "TReal";
        if ("THex".equals(t1) || "THex".equals(t2)) return "THex";
        if ("TOct".equals(t1) || "TOct".equals(t2)) return "TOct";
        if ("TBin".equals(t1) && "TBin".equals(t2)) return "TBin";
        return "TDec";
    }

    private String deducirTipoLiteral(String v) {
        if (v == null || v.isEmpty()) return "TDec";
        String l = v.toLowerCase();
        if (v.startsWith("\"") || v.startsWith("'")) return "TCadena";
        if (l.equals("true") || l.equals("false") || l.equals("verdadero") || l.equals("falso")) return "TBoolean";
        if (l.startsWith("0x") || l.startsWith("xl") || l.startsWith("xh") || l.startsWith("#h") || l.startsWith("#x")) return "THex";
        if (l.startsWith("0b") || l.startsWith("xb") || l.startsWith("#b")) return "TBin";
        if (l.startsWith("0o") || l.startsWith("0c") || l.startsWith("xo") || l.startsWith("#o")) return "TOct";
        if (v.contains("^") || ((v.contains("e") || v.contains("E")) && Character.isDigit(v.charAt(0)))) return "Texp";
        if (v.contains(".")) return "TReal";
        return "TDec";
    }

    private String deducirTipoIdentificador(String id, int amb) {
        if (id == null || id.isEmpty()) return "TDec";
        Simbolo s = buscarSimboloEnAmbito(id, amb);
        if (s != null && s.getTipo() != null && !s.getTipo().isEmpty()) {
            return normalizarTipo(s.getTipo());
        }
        if (id.startsWith("@")) return "TCadena";
        if (id.startsWith("$")) return "TReal";
        if (id.startsWith("¿")) return "Texp";
        if (id.startsWith("¡")) return "TBoolean";
        if (id.startsWith("#B") || id.startsWith("#b")) return "TBin";
        if (id.startsWith("#O") || id.startsWith("#o")) return "TOct";
        if (id.startsWith("#H") || id.startsWith("#h") || id.startsWith("#X") || id.startsWith("#x")) return "THex";
        if (id.startsWith("#D") || id.startsWith("#d") || id.startsWith("#")) return "TDec";
        return "TDec";
    }

    private String deducirTipoArreglo(String idArr, int amb) {
        return deducirTipoIdentificador(idArr, amb);
    }

    private String normalizarTipo(String t) {
        if (t == null) return "TDec";
        String tl = t.trim().toLowerCase();
        if (tl.contains("hex")) return "THex";
        if (tl.contains("bin")) return "TBin";
        if (tl.contains("oct")) return "TOct";
        if (tl.contains("dec") || tl.equals("int") || tl.contains("entero")) return "TDec";
        if (tl.contains("real") || tl.equals("float") || tl.equals("double")) return "TReal";
        if (tl.contains("exp")) return "Texp";
        if (tl.contains("cad") || tl.equals("string")) return "TCadena";
        if (tl.contains("bool") || tl.contains("logic")) return "TBoolean";
        if (tl.contains("void")) return "TVoid";
        return t;
    }

    private int getCveAsignacion(String op) {
        if ("=".equals(op) || ":=".equals(op)) return 1020;
        if ("+=".equals(op)) return 1021;
        return 1022;
    }

    private Simbolo buscarSimboloEnAmbito(String id, int amb) {
        List<Simbolo> list = mapaSimbolos.get(id);
        if (list == null || list.isEmpty()) return null;
        for (Simbolo s : list) {
            if (s.getAmbito() == amb) return s;
        }
        for (Simbolo s : list) {
            if (s.getAmbito() == 0) return s;
        }
        return list.get(0);
    }

    private Simbolo buscarSimboloFuncion(String nombre) {
        List<Simbolo> list = mapaSimbolos.get(nombre);
        if (list == null || list.isEmpty()) return null;
        for (Simbolo s : list) {
            String cl = s.getClase() != null ? s.getClase().toLowerCase() : "";
            if (cl.contains("func") || cl.contains("proc")) return s;
        }
        return list.get(0);
    }

    private List<Simbolo> obtenerParametrosFormales(String nomFun) {
        List<Simbolo> res = new ArrayList<>();
        if (nomFun == null || simbolos == null) return res;
        String nomLimpio = nomFun.replaceAll("^[#$@¿¡\u00bf\u00a1]", "");
        for (Simbolo s : simbolos) {
            if ("par".equalsIgnoreCase(s.getClase())) {
                String tparr = s.getTParr();
                if (tparr != null && !"-".equals(tparr)) {
                    String tparrLimpio = tparr.replaceAll("^[#$@¿¡\u00bf\u00a1]", "");
                    if (tparr.equalsIgnoreCase(nomFun) || tparrLimpio.equalsIgnoreCase(nomLimpio)) {
                        res.add(s);
                    }
                }
            }
        }
        return res;
    }

    private List<Integer> parsearLimitesDeclarados(String tarr) {
        List<Integer> res = new ArrayList<>();
        if (tarr == null || tarr.trim().isEmpty()) return res;
        String limpio = tarr.replace("[", "").replace("]", "").trim();
        for (String p : limpio.split("[,xX]")) {
            String ps = p.trim();
            if (!ps.isEmpty()) {
                try { res.add(Integer.parseInt(ps)); } catch (NumberFormatException ignored) {}
            }
        }
        return res;
    }

    private String formatearTokens(List<Token> toks) {
        if (toks == null || toks.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < toks.size(); i++) {
            String lx = toks.get(i).getLexema();
            if (i > 0) {
                String prev = toks.get(i - 1).getLexema();
                boolean sinEspacioAntes = lx.equals("(") || lx.equals(")") || lx.equals("[") || lx.equals("]") || lx.equals(",");
                boolean sinEspacioDespues = prev.equals("(") || prev.equals("[") || prev.equals("!") || prev.equals("~");
                if (lx.equals(",")) {
                    // sin espacio antes de la coma
                } else if (prev.equals(",")) {
                    sb.append(" ");
                } else if (!sinEspacioAntes && !sinEspacioDespues) {
                    sb.append(" ");
                }
            }
            sb.append(lx);
        }
        return sb.toString();
    }

    private boolean esFuncionPredefinida(String id) {
        return ValidadorSemantico3.esFuncionPredefinida(id);
    }

    private boolean esIdentificadorTipado(String id) {
        if (id == null || id.isEmpty()) return false;
        char c = id.charAt(0);
        return c == '#' || c == '$' || c == '@' || c == '¿' || c == '¡';
    }

    private boolean esIdentificadorToken(Token t) {
        if (t == null) return false;
        int c = t.getToken();
        if (c == -51 || c == -52 || c == -53 || c == -54 || c == -55 || c == -56 || c == -57 || c == -58) return true;
        String lx = t.getLexema();
        if (lx == null || lx.isEmpty()) return false;
        char ch = lx.charAt(0);
        if (ch == '#' || ch == '$' || ch == '@' || ch == '¿' || ch == '¡') return true;
        return mapaSimbolos.containsKey(lx);
    }

    private int getAmbito(int linea) {
        return mapaAmbitosPorLinea.getOrDefault(linea, 0);
    }

    private int extraerEntreParentesis(List<Token> tv, int idxAbre, int fin, List<Token> out) {
        if (idxAbre >= fin || !tv.get(idxAbre).getLexema().equals("(")) return idxAbre;
        int nivel = 1;
        int j = idxAbre + 1;
        while (j < fin && nivel > 0) {
            Token tk = tv.get(j);
            if (tk.getLexema().equals("(")) nivel++;
            else if (tk.getLexema().equals(")")) nivel--;
            if (nivel > 0) out.add(tk);
            j++;
        }
        return j;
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

    private List<List<Token>> extraerIndicesArreglo(List<Token> tokens, int startIdx) {
        List<List<Token>> indices = new ArrayList<>();
        int i = startIdx;
        if (i < tokens.size() && tokens.get(i).getLexema().equals("[")) i++;
        List<Token> cur = new ArrayList<>();
        int np = 0, nc = 0;
        while (i < tokens.size()) {
            Token tk = tokens.get(i);
            String lx = tk.getLexema();
            if (lx.equals("(")) np++;
            else if (lx.equals(")")) np--;
            else if (lx.equals("[")) nc++;
            else if (lx.equals("]")) {
                if (nc == 0 && np == 0) {
                    if (!cur.isEmpty()) indices.add(cur);
                    break;
                }
                nc--;
            } else if (lx.equals(",") && np == 0 && nc == 0) {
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
        int np = 0, nc = 0;
        while (i < tokens.size()) {
            Token tk = tokens.get(i);
            String lx = tk.getLexema();
            if (lx.equals("(")) np++;
            else if (lx.equals(")")) {
                if (np == 0 && nc == 0) {
                    if (!cur.isEmpty()) args.add(cur);
                    break;
                }
                np--;
            } else if (lx.equals("[")) nc++;
            else if (lx.equals("]")) nc--;
            else if (lx.equals(",") && np == 0 && nc == 0) {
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

    private int saltarDeclaracion(List<Token> tv, int idx, int fin) {
        int i = idx;
        int nivel = 0;
        while (i < fin) {
            String lx = tv.get(i).getLexema();
            if (lx.equals("{")) nivel++;
            else if (lx.equals("}")) {
                if (nivel > 0) nivel--;
                if (nivel == 0) return i + 1;
            } else if (lx.equals(";") && nivel == 0) {
                return i + 1;
            }
            i++;
        }
        return i;
    }

    private int buscarFinSentencia(List<Token> tv, int idx, int fin) {
        int i = idx;
        int np = 0, nc = 0;
        while (i < fin) {
            String lx = tv.get(i).getLexema();
            if (lx.equals("(")) np++;
            else if (lx.equals(")")) np--;
            else if (lx.equals("[")) nc++;
            else if (lx.equals("]")) nc--;
            else if (np == 0 && nc == 0 && (lx.equals(";") || lx.equals("{") || lx.equals("}"))) {
                break;
            }
            i++;
        }
        return i;
    }

    private int buscarCierreParentesis(List<Token> tokens, int idxAbre) {
        int nivel = 0;
        for (int i = idxAbre; i < tokens.size(); i++) {
            String lx = tokens.get(i).getLexema();
            if (lx.equals("(")) nivel++;
            else if (lx.equals(")")) {
                nivel--;
                if (nivel == 0) return i;
            }
        }
        return -1;
    }

    private int buscarCierreCorchete(List<Token> tokens, int idxAbre) {
        int nivel = 0;
        for (int i = idxAbre; i < tokens.size(); i++) {
            String lx = tokens.get(i).getLexema();
            if (lx.equals("[")) nivel++;
            else if (lx.equals("]")) {
                nivel--;
                if (nivel == 0) return i;
            }
        }
        return -1;
    }

    private int buscarCierreLlave(List<Token> tv, int idxAbre, int fin) {
        int nivel = 0;
        for (int i = idxAbre; i < fin; i++) {
            String lx = tv.get(i).getLexema();
            if (lx.equals("{")) nivel++;
            else if (lx.equals("}")) {
                nivel--;
                if (nivel == 0) return i;
            }
        }
        return fin;
    }

    private boolean esFinSentencia(String lx) {
        return lx.equals(";") || lx.equals("}");
    }

    private Map<Integer, Integer> calcularAmbitosPorLinea(List<Token> tokens, List<RegistroAmbito> regAmbitos) {
        Map<Integer, Integer> mapa = new HashMap<>();
        if (tokens == null || tokens.isEmpty()) return mapa;

        Deque<Integer> stack = new ArrayDeque<>();
        stack.push(0);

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
