import java.util.*;

public class AnalizadorSintactico {

    // NTs anulables: cuando la matriz no tiene producción (cód. 506-525 de relleno),
    // se hace pop silencioso en vez de error.
    private static final Set<String> EPSILON_NTS = new HashSet<>(Arrays.asList(
        "A3", "A4", "A5", "A6", "A7", "A8", "A9", "A10", "A11",
        "B7", "B10", "C7", "C10", "D10", "E10", "F10",
        "G1", "G10", "H10", "A2", "PROGRAMA", "K1",
        "E1", "LP_OPT", "SEMI_OPT", "A7_TAIL", "RETURN_OPT", "STATU", "BRK_OPT"
    ));

    // Tokens límite de sentencia: si un NT no anulable los ve sin producción,
    // se hace pop en vez de avanzar (evita consumir bloques enteros).
    private static final Set<Integer> SYNC = new HashSet<>(Arrays.asList(
        16, 11, 10, 57, 58, 59, 60, 61, 62, MapeoTokensSintactico.EOF_COLUMNA
    ));

    private static final Set<String> NTS_TRACKED = new HashSet<>(Arrays.asList(
        "Programa", "PROGRAMA", "LISTA_DE_PARAMETROS", "EXP_PAS", "CONSTANTE_S/SIGNO",
        "CONST_NUMERICA", "OR", "AND", "DECLARACION_CONSTANTES",
        "FACTOR", "ELEVACION", "TERMINO_PASCAL", "SIMPLE_EXP_PASCAL",
        "STATU", "FUNCION", "ASIG", "ARR"
    ));

    private final MatrizSintactica matriz;
    private List<ErrorSintactico> errores;
    private Map<String, Integer> contadoresNT;
    private List<RegistroZona> registrosZonas;
    private boolean areaDeclaracion;
    private boolean areaEjecucion;

    // Manejo de Ámbitos (Avance Semántica / Tabla de Símbolos)
    private Deque<Integer> pilaAmbitos;
    private int contadorAmbitos;
    private List<RegistroAmbito> registrosAmbitos;
    private Map<Integer, Set<String>> tablaSimbolosPorAmbito;
    private String lastMatchedId;

    // Tabla de Símbolos y Conteo por Ámbito
    private List<Simbolo> listaSimbolos;
    private Map<Integer, Integer> erroresPorAmbito;
    private Deque<Simbolo> pilaFuncionesActivas;
    private boolean enParametros;
    private Simbolo ultimoSimboloDeclarado;
    private List<RegistroPrefijo> registrosPrefijo;

    public AnalizadorSintactico(MatrizSintactica matriz) {
        this.matriz = matriz;
        registrarOverrides();
    }

    // Parches a la matriz LL(1) (Producciones 152-176). Se aplican en memoria,
    // el .xlsx queda intacto.
    private void registrarOverrides() {
        final int COL_REG=0, COL_ID=3, COL_MAIN=4, COL_EQ=5, COL_PLEQ=6,
                  COL_MNEQ=7, COL_DVEQ=8, COL_MLEQ=9, COL_LBRA=10, COL_RBRA=11,
                  COL_LBKT=12, COL_LPAR=14, COL_SEMI=16, COL_RET=60,
                  COL_SWITCH=62, COL_CASE=63, COL_BREAK=64, COL_DEFAULT=65;

        // 152-153: SEMI_OPT → ; | ε  (absorbe ; redundante en switch C-style)
        matriz.addOverride("SEMI_OPT", COL_SEMI,    152);
        matriz.addOverride("SEMI_OPT", COL_BREAK,   153);
        matriz.addOverride("SEMI_OPT", COL_CASE,    153);
        matriz.addOverride("SEMI_OPT", COL_DEFAULT, 153);
        matriz.addOverride("SEMI_OPT", COL_RBRA,    153);

        // 154-157, 178-180: switch con múltiples sentencias por case/default y break opcional
        matriz.addOverride("STATU",   COL_SWITCH,  154);
        matriz.addOverride("F10",     COL_CASE,    155);
        matriz.addOverride("STATU",   COL_BREAK,   156);
        matriz.addOverride("H10",     COL_SEMI,    157);
        matriz.addOverride("H10",     COL_BREAK,   107);
        matriz.addOverride("H10",     COL_CASE,    107);
        matriz.addOverride("H10",     COL_DEFAULT, 107);
        matriz.addOverride("H10",     COL_RBRA,    107);
        matriz.addOverride("BRK_OPT", COL_BREAK,   178);
        matriz.addOverride("BRK_OPT", COL_CASE,    179);
        matriz.addOverride("BRK_OPT", COL_DEFAULT, 179);
        matriz.addOverride("BRK_OPT", COL_RBRA,    179);
        matriz.addOverride("G10",     COL_DEFAULT, 180);

        // B10 → ε (93) cuando un if/elseif sin else termina antes de break/case/default/}/;
        matriz.addOverride("B10", COL_BREAK,   93);
        matriz.addOverride("B10", COL_CASE,    93);
        matriz.addOverride("B10", COL_DEFAULT, 93);
        matriz.addOverride("B10", COL_RBRA,    93);
        matriz.addOverride("B10", COL_SEMI,    93);

        // 158-160: reg id[5]; (arreglo top-level además de struct reg id{...})
        matriz.addOverride("A1",       COL_REG,  158);
        matriz.addOverride("REG_TAIL", COL_LBRA, 159);
        matriz.addOverride("REG_TAIL", COL_LBKT, 160);
        matriz.addOverride("REG_TAIL", COL_SEMI, 160);

        // 164: segundo main() sin `;` separador
        matriz.addOverride("K1", COL_MAIN, 164);
        matriz.addOverride("K1", MapeoTokensSintactico.EOF_COLUMNA, 143);
        matriz.addOverride("A1", MapeoTokensSintactico.EOF_COLUMNA, 6);
        matriz.addOverride("PROGRAMA", MapeoTokensSintactico.EOF_COLUMNA, 139);

        // 165-167: id[idx] como valor en expresión (no solo como asignación)
        matriz.addOverride("A7",      COL_LBKT, 165);
        matriz.addOverride("A7_TAIL", COL_EQ,   166);
        matriz.addOverride("A7_TAIL", COL_PLEQ, 166);
        matriz.addOverride("A7_TAIL", COL_MNEQ, 166);
        matriz.addOverride("A7_TAIL", COL_DVEQ, 166);
        matriz.addOverride("A7_TAIL", COL_MLEQ, 166);

        // 168, 171, 172: Soporte para coma en J1/J2 y G1
        final int COL_COMA = 17;
        matriz.addOverride("J1", COL_COMA, 172);
        matriz.addOverride("J2", COL_COMA, 168);
        matriz.addOverride("J1", COL_SEMI, 141);
        matriz.addOverride("J2", COL_SEMI, 149);
        matriz.addOverride("G1", COL_REG,  171);
        matriz.addOverride("G1", COL_ID,   171);

        // 173-176: STATU -> ε y return con o sin valor
        matriz.addOverride("STATU", COL_SEMI, 173);
        matriz.addOverride("STATU", COL_RBRA, 173);

        matriz.addOverride("STATU", COL_RET,  174);
        matriz.addOverride("RETURN_OPT", COL_SEMI, 176);
        matriz.addOverride("RETURN_OPT", COL_RBRA, 176);

        // Expresiones de inicio para RETURN_OPT -> OR (175)
        int[] colsExpr = {
            3, 14, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28,
            29, 30, 31, 32, 48, 49, 68, 69, 70, 71, 72, 73, 74,
            75, 76, 77, 78, 79, 80, 81, 82, 83, 84, 85
        };
        for (int col : colsExpr) {
            matriz.addOverride("RETURN_OPT", col, 175);
        }

        // do STATU while (OR): permitir que las expresiones reduzcan a epsilon ante while
        final int COL_WHILE = 58;
        matriz.addOverride("A8", COL_WHILE, 71);
        matriz.addOverride("A6", COL_WHILE, 52);
        matriz.addOverride("A9", COL_WHILE, 78);
        matriz.addOverride("A3", COL_WHILE, 27);
        matriz.addOverride("A5", COL_WHILE, 46);
        matriz.addOverride("A4", COL_WHILE, 42);
        matriz.addOverride("C7", COL_WHILE, 68);
    }

    public void analizar(List<Token> tokens) {
        errores = new ArrayList<>();
        contadoresNT = new HashMap<>();
        for (String nt : NTS_TRACKED) contadoresNT.put(nt, 0);

        // Filtrar tokens de comentario (-1, -2)
        List<Token> tv = new ArrayList<>();
        for (Token t : tokens) {
            if (t.getToken() != -1 && t.getToken() != -2) tv.add(t);
        }

        registrosZonas = new ArrayList<>();
        areaDeclaracion = true;
        areaEjecucion = false;
        int lineaInicial = tv.isEmpty() ? 1 : tv.get(0).getLinea();
        RegistroZona regInicial = new RegistroZona(lineaInicial);
        regInicial.agregarCambio("[AD] Área de Declaración", true);
        registrosZonas.add(regInicial);

        // Inicialización de Ámbitos (Avance Semántica / Tabla de Símbolos)
        pilaAmbitos = new ArrayDeque<>();
        contadorAmbitos = 0;
        registrosAmbitos = new ArrayList<>();
        tablaSimbolosPorAmbito = new HashMap<>();
        lastMatchedId = null;

        listaSimbolos = new ArrayList<>();
        erroresPorAmbito = new HashMap<>();
        pilaFuncionesActivas = new ArrayDeque<>();
        enParametros = false;
        ultimoSimboloDeclarado = null;
        registrosPrefijo = GeneradorPrefijo.extraerEcuaciones(tokens);

        // Ámbito 0 (Global)
        int ambGlobal = contadorAmbitos++;
        pilaAmbitos.push(ambGlobal);
        tablaSimbolosPorAmbito.put(ambGlobal, new HashSet<>());
        registrosAmbitos.add(new RegistroAmbito(lineaInicial, ambGlobal, true));

        Deque<String> pila = new ArrayDeque<>();
        pila.push("Programa");
        int pos = 0;
        int lastMatchedLine = 0;

        boolean enCabeceraFor = false;
        int forParenNivel = 0;
        boolean forDeclaroVar = false;
        boolean forEnInit = false;
        Deque<Integer> forBraceStack = new ArrayDeque<>();
        Deque<Integer> forAmbitosStack = new ArrayDeque<>();

        while (!pila.isEmpty()) {
            String top = pila.peek();

            int lookahead;
            Token tokenActual;
            if (pos < tv.size()) {
                tokenActual = tv.get(pos);
                lookahead   = MapeoTokensSintactico.getColumna(tokenActual.getToken());
                if (lookahead == -1) {
                    errores.add(new ErrorSintactico(526,
                        mensajeError(526) + ": '" + tokenActual.getLexema() + "'",
                        tokenActual.getLexema(), tokenActual.getLinea()));
                    pos++;
                    continue;
                }
            } else {
                tokenActual = null;
                lookahead   = MapeoTokensSintactico.EOF_COLUMNA;
            }

            // Acciones semánticas (SEM:800 a SEM:805) no consumen token de entrada
            if (top != null && top.startsWith("SEM:")) {
                pila.pop();
                int lineaActual = tokenActual != null ? tokenActual.getLinea() : (lastMatchedLine > 0 ? lastMatchedLine : 0);

                if (top.equals("SEM:800")) {
                    int linApertura = lastMatchedLine > 0 ? lastMatchedLine : lineaActual;
                    if (areaDeclaracion) {
                        areaDeclaracion = false;
                        RegistroZona regAD = new RegistroZona(linApertura);
                        regAD.agregarCambio("[AD] Área de Declaración", false);
                        registrosZonas.add(regAD);
                    }
                    areaEjecucion = true;
                    RegistroZona regAE = new RegistroZona(linApertura);
                    regAE.agregarCambio("[AE] Área de Ejecución", true);
                    registrosZonas.add(regAE);

                    // main() principal no crea un nuevo ámbito; se ejecuta en el ámbito global (0)
                    // Las funciones def abren su ámbito en SEM:802.

                } else if (top.equals("SEM:801")) {
                    int linCierre = lastMatchedLine > 0 ? lastMatchedLine : lineaActual;
                    areaEjecucion = false;
                    RegistroZona regAE = new RegistroZona(linCierre);
                    regAE.agregarCambio("[AE] Área de Ejecución", false);
                    registrosZonas.add(regAE);

                    areaDeclaracion = true;
                    RegistroZona regAD = new RegistroZona(linCierre);
                    regAD.agregarCambio("[AD] Área de Declaración", true);
                    registrosZonas.add(regAD);

                    // Ámbitos: salir de ámbito de def si hay una función activa
                    if (pilaAmbitos.size() > 1) {
                        int saliente = pilaAmbitos.pop();
                        registrosAmbitos.add(new RegistroAmbito(linCierre, saliente, false));
                        if (!pilaFuncionesActivas.isEmpty()) {
                            pilaFuncionesActivas.pop();
                        }
                    }

                } else if (top.equals("SEM:802")) {
                    // def: creación y entrada a ámbito de función
                    int linApertura = lastMatchedLine > 0 ? lastMatchedLine : lineaActual;
                    int nuevoAmb = contadorAmbitos++;
                    pilaAmbitos.push(nuevoAmb);
                    tablaSimbolosPorAmbito.put(nuevoAmb, new HashSet<>());
                    registrosAmbitos.add(new RegistroAmbito(linApertura, nuevoAmb, true));
                    enParametros = true;

                    // TParr de la función: número de ámbito que abre
                    if (!pilaFuncionesActivas.isEmpty()) {
                        pilaFuncionesActivas.peek().setTParr(String.valueOf(nuevoAmb));
                    }

                } else if (top.equals("SEM:803")) {
                    // Cierre gestionado al terminar el main() correspondiente (SEM:801)
                } else if (top.equals("SEM:804")) {
                    // Declaración de variable/parámetro/función: registrar y verificar duplicada
                    if (lastMatchedId != null && !pilaAmbitos.isEmpty()) {
                        int ambActual = pilaAmbitos.peek();
                        Set<String> vars = tablaSimbolosPorAmbito.get(ambActual);
                        boolean esFuncion = (!pila.isEmpty() && "SEM:802".equals(pila.peek()));

                        if (vars != null && vars.contains(lastMatchedId)) {
                            errores.add(new ErrorSintactico(533,
                                "Identificador duplicado: el símbolo '" + lastMatchedId + "' ya se encuentra registrado en el ámbito " + ambActual,
                                lastMatchedId, lastMatchedLine, "Ambito"));
                            erroresPorAmbito.merge(ambActual, 1, Integer::sum);
                        } else {
                            if (vars != null) vars.add(lastMatchedId);

                            if (esFuncion) {
                                boolean tipado = lastMatchedId.startsWith("#") || lastMatchedId.startsWith("$")
                                        || lastMatchedId.startsWith("@") || lastMatchedId.startsWith("¿")
                                        || lastMatchedId.startsWith("\u00bf") || lastMatchedId.startsWith("¡")
                                        || lastMatchedId.startsWith("\u00a1");
                                String clase = tipado ? "fun" : "proc";
                                String tipoFun = tipado ? Simbolo.deducirTipo(lastMatchedId) : "void";
                                Simbolo simFun = new Simbolo(lastMatchedId, tipoFun, clase, ambActual,
                                        "-", "-", "-", "-", lastMatchedLine);
                                listaSimbolos.add(simFun);
                                pilaFuncionesActivas.push(simFun);
                                ultimoSimboloDeclarado = simFun;
                            } else if (enParametros && !pilaFuncionesActivas.isEmpty()) {
                                Simbolo funActiva = pilaFuncionesActivas.peek();
                                String tipoPar = Simbolo.deducirTipo(lastMatchedId);

                                int nPar = 0;
                                try { nPar = Integer.parseInt(funActiva.getNoPar()); } catch (Exception ignored) {}
                                nPar++;
                                funActiva.setNoPar(String.valueOf(nPar));

                                // NoPar del parámetro: posición ordinal (1, 2, 3...)
                                // TParr del parámetro: nombre de la función
                                Simbolo simPar = new Simbolo(lastMatchedId, tipoPar, "par", ambActual,
                                        "-", "-", String.valueOf(nPar), funActiva.getId(), lastMatchedLine);
                                listaSimbolos.add(simPar);
                                ultimoSimboloDeclarado = simPar;
                            } else {
                                String tipoVar = Simbolo.deducirTipo(lastMatchedId);
                                String claseVar = (!pila.isEmpty() && "T:5".equals(pila.peek())) ? "cons" : "var";
                                Simbolo simVar = new Simbolo(lastMatchedId, tipoVar, claseVar, ambActual,
                                        "-", "-", "-", "-", lastMatchedLine);
                                listaSimbolos.add(simVar);
                                ultimoSimboloDeclarado = simVar;
                            }
                        }
                    }

                } else if (top.equals("SEM:805")) {
                    // Uso de variable: verificar que esté declarada en algún ámbito visible
                    if (lastMatchedId != null && !pilaAmbitos.isEmpty()) {
                        boolean encontrada = false;
                        for (int amb : pilaAmbitos) {
                            Set<String> vars = tablaSimbolosPorAmbito.get(amb);
                            if (vars != null && vars.contains(lastMatchedId)) {
                                encontrada = true;
                                break;
                            }
                        }
                        if (!encontrada) {
                            int ambActual = pilaAmbitos.peek();
                            errores.add(new ErrorSintactico(534,
                                "Identificador no definido: '" + lastMatchedId + "' no ha sido declarado en el ámbito actual (" + ambActual + ") ni superiores",
                                lastMatchedId, lastMatchedLine, "Ámbito"));
                            erroresPorAmbito.merge(ambActual, 1, Integer::sum);
                        }
                    }
                }
                continue;
            }

            if (matriz.esNT(top)) {
                int prod = matriz.getProduccion(top, lookahead);
                if (top.equals("A1") && lookahead == 3 && pos + 1 < tv.size()) {
                    String sig = tv.get(pos + 1).getLexema();
                    if ("[".equals(sig) || ",".equals(sig)) {
                        prod = 177;
                    }
                }

                if (prod >= 506) {
                    // Recuperación: 4 reglas en orden
                    //  1. STATU contextualmente ε (símbolo de abajo maneja lookahead)
                    //  2. NT anulable con código default (506-525): silenciar
                    //  3. NT anulable con código semántico (≥526): reportar
                    //  4. NT no anulable: reportar
                    if (top.equals("STATU") && puedeProducirEpsilon(pila, lookahead)) {
                        pila.pop();
                        contadoresNT.merge(top, 1, Integer::sum);

                    } else if (prod <= 525 && EPSILON_NTS.contains(top)) {
                        pila.pop();
                        if (NTS_TRACKED.contains(top)) {
                            contadoresNT.merge(top, 1, Integer::sum);
                        }

                    } else {
                        String lex = tokenActual != null ? tokenActual.getLexema() : "$";
                        int    lin = tokenActual != null ? tokenActual.getLinea()  : 0;
                        int codigo;
                        String desc;
                        if (top.equals("J1") || top.equals("J2")) {
                            codigo = 517;
                            desc = "Se esperaba ,";
                        } else {
                            switch (prod) {
                                case 529: codigo = 527; break;            // A7
                                case 510:                                  // B1
                                case 539: codigo = 529; break;            // C10
                                case 530:                                  // B7
                                case 541: codigo = 530; break;            // E10
                                case 540: codigo = 531; break;            // D10
                                case 546: codigo = 532; break;            // ARR
                                default:  codigo = 526; break;            // genérico
                            }
                            desc = mensajeError(codigo);
                        }
                        errores.add(new ErrorSintactico(codigo, desc, lex, lin));
                        if (SYNC.contains(lookahead)) pila.pop();
                        else pos++;
                    }
                } else {
                    pila.pop();
                    contadoresNT.merge(top, 1, Integer::sum);
                    String[] simbolos = Producciones.get(prod);
                    for (int i = simbolos.length - 1; i >= 0; i--) {
                        pila.push(simbolos[i]);
                    }
                }

            } else {
                // Cima es terminal
                int topCol = getColumnaTerminal(top);

                if (topCol == lookahead) {
                    if (tokenActual != null) {
                        lastMatchedLine = tokenActual.getLinea();
                        if (topCol == 61) {
                            enCabeceraFor = true;
                            forParenNivel = 0;
                            forDeclaroVar = false;
                            forEnInit = true;
                            ultimoSimboloDeclarado = null;
                            int nuevoAmb = contadorAmbitos++;
                            pilaAmbitos.push(nuevoAmb);
                            tablaSimbolosPorAmbito.put(nuevoAmb, new HashSet<>());
                            registrosAmbitos.add(new RegistroAmbito(tokenActual.getLinea(), nuevoAmb, true));
                            forAmbitosStack.push(nuevoAmb);
                            forBraceStack.push(0);
                        } else if (topCol == 14) {
                            if (enCabeceraFor) {
                                forParenNivel++;
                                // Si el siguiente token es 'var', consumirlo para permitir "for ( var #i = 0 ..."
                                if (pos + 1 < tv.size() && (tv.get(pos + 1).getToken() == -122 || "var".equalsIgnoreCase(tv.get(pos + 1).getLexema()))) {
                                    pos++;
                                }
                            }
                        } else if (topCol == 15) {
                            enParametros = false;
                            if (enCabeceraFor) {
                                forParenNivel--;
                                if (forParenNivel <= 0) {
                                    enCabeceraFor = false;
                                }
                            }
                        } else if (topCol == 3) {
                            lastMatchedId = tokenActual.getLexema();
                            // El 'for' declara la variable de control en el ámbito activo si aún no existe
                            if (enCabeceraFor && forParenNivel == 1 && forEnInit && !forDeclaroVar) {
                                forDeclaroVar = true;
                                if (!pilaAmbitos.isEmpty()) {
                                    int ambActual = pilaAmbitos.peek();
                                    Set<String> vars = tablaSimbolosPorAmbito.get(ambActual);
                                    if (vars != null && !vars.contains(lastMatchedId)) {
                                        vars.add(lastMatchedId);
                                        String tipoVar = Simbolo.deducirTipo(lastMatchedId);
                                        Simbolo simVar = new Simbolo(lastMatchedId, tipoVar, "var", ambActual,
                                                "-", "-", "-", "-", tokenActual.getLinea());
                                        listaSimbolos.add(simVar);
                                    }
                                }
                            }
                        } else if (enCabeceraFor && forParenNivel == 1 && ",".equals(tokenActual.getLexema())) {
                            if (forEnInit) forDeclaroVar = false;
                        } else if (enCabeceraFor && forParenNivel == 1 && ":".equals(tokenActual.getLexema())) {
                            forEnInit = false;
                        } else if (topCol == 21 && ultimoSimboloDeclarado != null &&
                                   ("var".equals(ultimoSimboloDeclarado.getClase()) || "arr".equals(ultimoSimboloDeclarado.getClase()) ||
                                    "variable".equals(ultimoSimboloDeclarado.getClase()) || "arreglo".equals(ultimoSimboloDeclarado.getClase()))) {
                            ultimoSimboloDeclarado.setClase("arr");
                            String curTarr = ultimoSimboloDeclarado.getTarr();
                            if (curTarr == null || curTarr.isEmpty() || "-".equals(curTarr)) {
                                ultimoSimboloDeclarado.setTarr(tokenActual.getLexema());
                                ultimoSimboloDeclarado.setDimArr("1");
                            } else {
                                ultimoSimboloDeclarado.setTarr(curTarr + "," + tokenActual.getLexema());
                                int d = 1;
                                try { d = Integer.parseInt(ultimoSimboloDeclarado.getDimArr()); } catch (Exception ignored) {}
                                ultimoSimboloDeclarado.setDimArr(String.valueOf(d + 1));
                            }
                        } else if (topCol == 16 || topCol == 10) {
                            ultimoSimboloDeclarado = null;
                            if (topCol == 16 && enCabeceraFor && forParenNivel == 1) {
                                forEnInit = false;
                            } else if (topCol == 16 && !enCabeceraFor && !forBraceStack.isEmpty() && forBraceStack.peek() == 0) {
                                // for con cuerpo vacío: for (...);
                                forBraceStack.pop();
                                if (!pilaAmbitos.isEmpty()) {
                                    int saliente = pilaAmbitos.pop();
                                    registrosAmbitos.add(new RegistroAmbito(tokenActual.getLinea(), saliente, false));
                                }
                                if (!forAmbitosStack.isEmpty()) {
                                    forAmbitosStack.pop();
                                }
                            }
                            if (topCol == 10) {
                                enCabeceraFor = false;
                                if (!forBraceStack.isEmpty()) {
                                    int cur = forBraceStack.pop();
                                    forBraceStack.push(cur + 1);
                                }
                            }
                        } else if (topCol == 11) {
                            if (!forBraceStack.isEmpty()) {
                                int cur = forBraceStack.pop() - 1;
                                if (cur <= 0) {
                                    if (!pilaAmbitos.isEmpty()) {
                                        int saliente = pilaAmbitos.pop();
                                        registrosAmbitos.add(new RegistroAmbito(tokenActual.getLinea(), saliente, false));
                                    }
                                    if (!forAmbitosStack.isEmpty()) {
                                        forAmbitosStack.pop();
                                    }
                                } else {
                                    forBraceStack.push(cur);
                                }
                            }
                        }
                    }
                    pila.pop();
                    pos++;
                } else {
                    String lex    = tokenActual != null ? tokenActual.getLexema() : "$";
                    int    lin    = tokenActual != null ? tokenActual.getLinea()  : 0;
                    int    codigo = codigoErrorTerminal(topCol);
                    errores.add(new ErrorSintactico(codigo,
                        mensajeError(codigo) + " — se encontró '" + lex + "'",
                        lex, lin));
                    pila.pop();
                }
            }
        }

        if (pos < tv.size()) {
            Token t = tv.get(pos);
            errores.add(new ErrorSintactico(526,
                mensajeError(526) + ": tokens sobrantes después del fin de programa",
                t.getLexema(), t.getLinea()));
        }

        // Cerrar ámbitos activos restantes al final del programa (ej. A-0)
        int linFin = lastMatchedLine > 0 ? lastMatchedLine : (tv.isEmpty() ? 0 : tv.get(tv.size() - 1).getLinea());
        while (!pilaAmbitos.isEmpty()) {
            int saliente = pilaAmbitos.pop();
            registrosAmbitos.add(new RegistroAmbito(linFin, saliente, false));
        }
    }

    private static int getColumnaTerminal(String simbolo) {
        if (simbolo != null && simbolo.startsWith("T:")) {
            try { return Integer.parseInt(simbolo.substring(2)); }
            catch (NumberFormatException ignored) {}
        }
        return -1;
    }

    // Un NT en la cima puede ε si el símbolo de abajo ya maneja el lookahead.
    private boolean puedeProducirEpsilon(Deque<String> pila, int lookahead) {
        String[] arr = pila.toArray(new String[0]);
        if (arr.length < 2) return false;
        String siguiente = arr[1];
        if (matriz.esNT(siguiente)) {
            return matriz.getProduccion(siguiente, lookahead) < 506;
        } else {
            return getColumnaTerminal(siguiente) == lookahead;
        }
    }

    private static String mensajeError(int codigo) {
        switch (codigo) {
            case 506: return "Se esperaba un identificador (id)";
            case 507: return "Se esperaba ';'";
            case 508: return "Se esperaba '('";
            case 509: return "Se esperaba ')'";
            case 510: return "Se esperaba '{'";
            case 511: return "Se esperaba '}'";
            case 512: return "Se esperaba '['";
            case 513: return "Se esperaba ']'";
            case 514: return "Se esperaba ','";
            case 515: return "Se esperaba '}' o ';'";
            case 516: return "Se esperaba una constante";
            case 517: return "Se esperaba operador aritmético";
            case 518: return "Se esperaba operador lógico";
            case 519: return "Se esperaba operador relacional";
            case 520: return "Se esperaba operador de asignación";
            case 521: return "Se esperaba 'main'";
            case 522: return "Se esperaba palabra reservada";
            case 523: return "Se esperaba 'case' o 'default'";
            case 524: return "Se esperaba 'break'";
            case 525: return "Se esperaba ':'";
            case 527: return "Se esperaba un operador, asignación o delimitador";
            case 528: return "Se esperaba '='";
            case 529: return "Se esperaba '}' o ';'";
            case 530: return "Se esperaba ',' o ')'";
            case 531: return "Se esperaba ',', ':' o ';'";
            case 532: return "Se esperaba ',' o ']'";
            case 533: return "Variable duplicada";
            case 534: return "Identificador no declarado";
            case 535: return "Incompatibilidad de tipos en asignación";
            case 536: return "Incompatibilidad de tipos en suma";
            case 537: return "Incompatibilidad de tipos en resta";
            case 538: return "Incompatibilidad de tipos en multiplicación";
            case 539: return "Incompatibilidad de tipos en división";
            case 540: return "Incompatibilidad de tipos en módulo";
            case 541: return "Incompatibilidad de tipos en operadores relacionales";
            case 542: return "Incompatibilidad de tipos en operadores lógicos";
            case 543: return "Incompatibilidad de tipos en bits/desplazamiento";
            case 544: return "División o módulo entre cero";
            case 545: return "Operador unario no aplicable al tipo";
            case 546: return "Condición no booleana en estructura de control";
            case 547: return "Índice de arreglo no entero";
            case 601: return "Variable duplicada";
            case 602: return "Variable no declarada";
            default:  return "Token inesperado";
        }
    }

    // Mapea columna del terminal esperado al código de error correspondiente.
    private static int codigoErrorTerminal(int col) {
        switch (col) {
            case 3:  return 506;
            case 16: return 507;
            case 14: return 508;
            case 15: return 509;
            case 10: return 510;
            case 11: return 511;
            case 12: return 512;
            case 13: return 513;
            case 17: return 514;
            case 5:  return 528;
            case 18: case 19: case 20: case 21: case 22:
            case 23: case 24: case 25: case 26: case 27: case 28: return 516;
            case 34: case 35: case 36: case 37: case 48: case 49: return 517;
            case 38: case 39: case 40: case 41: return 518;
            case 42: case 43: case 44: case 45: case 46: case 47: return 519;
            case 6: case 7: case 8: case 9: return 520;
            case 4:  return 521;
            case 57: case 58: case 59: case 60: case 61: case 62:
            case 66: case 67: return 522;
            case 63: case 65: return 523;
            case 64: return 524;
            case 54: return 525;
            default: return 526;
        }
    }

    public int getContadorNT(String nt) {
        return contadoresNT != null ? contadoresNT.getOrDefault(nt, 0) : 0;
    }

    public List<ErrorSintactico> getErrores() { return errores; }
    public boolean esValido() { return errores != null && errores.isEmpty(); }

    public List<RegistroZona> getRegistrosZonas() {
        return registrosZonas != null ? registrosZonas : Collections.emptyList();
    }

    public List<RegistroAmbito> getRegistrosAmbitos() {
        return registrosAmbitos != null ? registrosAmbitos : Collections.emptyList();
    }

    public Map<Integer, Set<String>> getTablaSimbolos() {
        return tablaSimbolosPorAmbito != null ? tablaSimbolosPorAmbito : Collections.emptyMap();
    }

    public List<Simbolo> getListaSimbolos() {
        return listaSimbolos != null ? listaSimbolos : Collections.emptyList();
    }

    public Map<Integer, Integer> getErroresPorAmbito() {
        return erroresPorAmbito != null ? erroresPorAmbito : Collections.emptyMap();
    }

    public int getContadorAmbitos() {
        return contadorAmbitos;
    }

    public List<RegistroPrefijo> getRegistrosPrefijo() {
        return registrosPrefijo != null ? registrosPrefijo : Collections.emptyList();
    }
}
