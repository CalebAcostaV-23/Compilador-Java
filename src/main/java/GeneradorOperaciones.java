import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class GeneradorOperaciones {

    public static class EcuacionDesglosada {
        private final int linea;
        private final String variableDestino;
        private final String ecuacionPrefijaCompleta;
        private final List<RegistroOperacion> operaciones;

        public EcuacionDesglosada(int linea, String variableDestino, String ecuacionPrefijaCompleta, List<RegistroOperacion> operaciones) {
            this.linea = linea;
            this.variableDestino = variableDestino;
            this.ecuacionPrefijaCompleta = ecuacionPrefijaCompleta;
            this.operaciones = operaciones;
        }

        public int getLinea() { return linea; }
        public String getVariableDestino() { return variableDestino; }
        public String getEcuacionPrefijaCompleta() { return ecuacionPrefijaCompleta; }
        public List<RegistroOperacion> getOperaciones() { return operaciones; }
    }

    /**
     * Evalúa una ecuación en notación prefija de DERECHA a IZQUIERDA utilizando una pila de operandos,
     * siguiendo la metodología estándar de evaluación de prefijo (Prefijo.ppt).
     *
     * Cada operador consume los 2 operandos del tope de la pila y genera un temporal continuo (T1... TN).
     */
    public static List<RegistroOperacion> evaluarPrefijo(String prefijoCompleto, int[] contadorGlobal) {
        List<RegistroOperacion> ops = new ArrayList<>();
        if (prefijoCompleto == null || prefijoCompleto.trim().isEmpty()) return ops;

        String[] tokens = prefijoCompleto.trim().split("\\s+");
        Deque<String> pila = new ArrayDeque<>();

        // Recorrido de derecha a izquierda
        for (int i = tokens.length - 1; i >= 0; i--) {
            String t = tokens[i];
            if (t.isEmpty()) continue;

            if (GeneradorPrefijo.esOperador(t) || GeneradorPrefijo.esOperadorAsignacion(t)) {
                String op1 = pila.isEmpty() ? "" : pila.pop();
                String op2 = pila.isEmpty() ? "" : pila.pop();

                if ("=".equals(t)) {
                    // Asignación final: =, variableDestino, temporalFinal
                    ops.add(new RegistroOperacion(t, op1, op2, ""));
                } else {
                    String temp = "T" + (contadorGlobal[0]++);
                    ops.add(new RegistroOperacion(t, op1, op2, temp));
                    pila.push(temp);
                }
            } else {
                pila.push(t);
            }
        }
        return ops;
    }

    /**
     * Desglosa todas las ecuaciones de la lista de prefijos con numeración acumulativa global de temporales (T1... TN).
     */
    public static List<EcuacionDesglosada> desglosarTodas(List<RegistroPrefijo> listaPrefijos) {
        List<EcuacionDesglosada> resultado = new ArrayList<>();
        if (listaPrefijos == null) return resultado;

        int[] contadorGlobal = new int[]{1}; // Inicia en T1 y continúa acumulándose
        for (RegistroPrefijo reg : listaPrefijos) {
            List<RegistroOperacion> ops = evaluarPrefijo(reg.getEcuacionPrefijaCompleta(), contadorGlobal);
            resultado.add(new EcuacionDesglosada(reg.getLinea(), reg.getVariableDestino(), reg.getEcuacionPrefijaCompleta(), ops));
        }
        return resultado;
    }

    /**
     * Exporta la lista de ecuaciones desglosadas al archivo .txt con el formato exacto requerido:
     * linea n
     * op,val1,val2,temp
     * ...
     * =,var,temp
     */
    public static boolean exportarATexto(List<EcuacionDesglosada> lista, File archivo) {
        if (archivo == null) return false;
        try (PrintWriter pw = new PrintWriter(new OutputStreamWriter(new FileOutputStream(archivo), StandardCharsets.UTF_8))) {
            for (int i = 0; i < lista.size(); i++) {
                EcuacionDesglosada eq = lista.get(i);
                pw.println("[Línea " + eq.getLinea() + "]");
                for (RegistroOperacion op : eq.getOperaciones()) {
                    pw.println(op.toFormatoCsv());
                }
                if (i < lista.size() - 1) {
                    pw.println();
                    pw.println("------------------------------------------------------------");
                    pw.println();
                }
            }
            return true;
        } catch (IOException e) {
            System.err.println("Error al exportar archivo de operaciones: " + e.getMessage());
            return false;
        }
    }
}
