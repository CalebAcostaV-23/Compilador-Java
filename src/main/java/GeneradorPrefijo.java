import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class GeneradorPrefijo {

    /**
     * Retorna la prioridad de un operador según la jerarquía establecida
     * en la clase de compiladores (Prefijo.ppt).
     */
    public static int getPrioridad(String op) {
        if (op == null) return -1;
        switch (op) {
            case "!":
            case "~":
                return 7; // Unarios
            case "^":
            case "**":
                return 6; // Exponenciación
            case "*":
            case "/":
            case "%":
            case "//":
            case "#":
                return 5; // Multiplicación / División / Módulo
            case "+":
            case "-":
                return 4; // Suma / Resta
            case "<<":
            case ">>":
            case ">>>":
                return 3; // Desplazamiento de bits
            case "<":
            case "<=":
            case ">":
            case ">=":
            case "==":
            case "!=":
            case "<>":
                return 2; // Relacionales
            case "&&":
            case "&":
                return 1; // AND lógico
            case "||":
            case "|":
                return 0; // OR lógico
            default:
                return -1;
        }
    }

    public static boolean esOperador(String s) {
        return getPrioridad(s) != -1;
    }

    public static boolean esOperadorAsignacion(String lex) {
        if (lex == null) return false;
        switch (lex) {
            case "=":
            case ":=":
            case "+=":
            case "-=":
            case "*=":
            case "/=":
            case "%=":
            case "//=":
            case "**=":
                return true;
            default:
                return false;
        }
    }

    /**
     * Convierte una lista de tokens infijos a notación prefija utilizando una pila,
     * siguiendo exactamente el algoritmo de recorrido inverso (derecha a izquierda)
     * especificado en Prefijo.ppt.
     */
    public static List<String> infijoAPrefijo(List<String> tokens) {
        if (tokens == null || tokens.isEmpty()) {
            return new ArrayList<>();
        }

        Deque<String> pila = new ArrayDeque<>();
        List<String> salidaInversa = new ArrayList<>();

        for (int i = tokens.size() - 1; i >= 0; i--) {
            String sim = tokens.get(i);
            if (sim == null || sim.trim().isEmpty()) continue;

            if (sim.equals(")")) {
                pila.push(sim);
            } else if (sim.equals("(")) {
                while (!pila.isEmpty() && !pila.peek().equals(")")) {
                    salidaInversa.add(pila.pop());
                }
                if (!pila.isEmpty() && pila.peek().equals(")")) {
                    pila.pop(); // Descartar ')'
                }
            } else if (!esOperador(sim)) {
                // Operando (números, variables, constantes)
                salidaInversa.add(sim);
            } else {
                // Operador
                int pActual = getPrioridad(sim);
                while (!pila.isEmpty() && !pila.peek().equals(")") && pActual < getPrioridad(pila.peek())) {
                    salidaInversa.add(pila.pop());
                }
                pila.push(sim);
            }
        }

        // Vaciar la pila restante
        while (!pila.isEmpty()) {
            String top = pila.pop();
            if (!top.equals(")") && !top.equals("(")) {
                salidaInversa.add(top);
            }
        }

        // Invertir salida
        Collections.reverse(salidaInversa);
        return salidaInversa;
    }

    /**
     * Extrae todas las ecuaciones y asignaciones del flujo de tokens,
     * determinando su línea de código fuente y convirtiendo cada una a prefijo.
     */
    public static List<RegistroPrefijo> extraerEcuaciones(List<Token> tokens) {
        List<RegistroPrefijo> lista = new ArrayList<>();
        if (tokens == null || tokens.isEmpty()) return lista;

        // Filtrar comentarios
        List<Token> tokensValidos = new ArrayList<>();
        for (Token t : tokens) {
            if (t.getToken() != -1 && t.getToken() != -2) {
                tokensValidos.add(t);
            }
        }

        for (int i = 0; i < tokensValidos.size(); i++) {
            Token t = tokensValidos.get(i);

            if (esOperadorAsignacion(t.getLexema())) {
                // Identificar variable destino a la izquierda
                String varDestino = "var";
                int linea = t.getLinea();

                if (i > 0) {
                    int idxVar = i - 1;
                    if (tokensValidos.get(idxVar).getLexema().equals("]")) {
                        // Acceso a arreglo: ej. vector[i]
                        StringBuilder arrRef = new StringBuilder();
                        while (idxVar >= 0 && !tokensValidos.get(idxVar).getLexema().equals("[")) {
                            idxVar--;
                        }
                        if (idxVar > 0) idxVar--;
                    }
                    varDestino = tokensValidos.get(idxVar).getLexema();
                    linea = tokensValidos.get(idxVar).getLinea();
                }

                // Recolectar tokens del lado derecho (expresión)
                List<String> rhs = new ArrayList<>();
                int j = i + 1;
                int nivelPar = 0;
                int nivelCorch = 0;

                while (j < tokensValidos.size()) {
                    Token tExp = tokensValidos.get(j);
                    String lex = tExp.getLexema();

                    if (lex.equals("(")) nivelPar++;
                    else if (lex.equals(")")) nivelPar--;
                    else if (lex.equals("[")) nivelCorch++;
                    else if (lex.equals("]")) nivelCorch--;

                    if (nivelPar < 0 || nivelCorch < 0) {
                        break;
                    }
                    if (nivelPar == 0 && nivelCorch == 0) {
                        if (lex.equals(";") || lex.equals(",") || lex.equals("}")
                                || lex.equalsIgnoreCase("break") || lex.equalsIgnoreCase("case")
                                || lex.equalsIgnoreCase("default") || lex.equalsIgnoreCase("else")
                                || lex.equalsIgnoreCase("elseif") || lex.equalsIgnoreCase("while")) {
                            break;
                        }
                    }
                    rhs.add(lex);
                    j++;
                }

                if (!rhs.isEmpty()) {
                    List<String> prefTokens = infijoAPrefijo(rhs);
                    String infijaStr = String.join(" ", rhs);
                    String prefijaStr = String.join(" ", prefTokens);

                    lista.add(new RegistroPrefijo(linea, varDestino, t.getLexema(), infijaStr, prefijaStr));
                }

                i = j; // Continuar después del delimitador de la ecuación
            }
        }

        return lista;
    }

    //Prefijos a txt aqui
    public static boolean exportarATexto(List<RegistroPrefijo> lista, File archivo) {
        if (archivo == null) return false;
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(archivo), StandardCharsets.UTF_8))) {
            pw.println("------------------------------------------------------------");
            pw.println(" Revisión 1");
            pw.println("------------------------------------------------------------");
            pw.println();
            for (RegistroPrefijo reg : lista) {
                pw.println(reg.toSalidaFormato());
            }
            return true;
        } catch (IOException e) {
            System.err.println("Error al exportar archivo de prefijos: " + e.getMessage());
            return false;
        }
    }
}
