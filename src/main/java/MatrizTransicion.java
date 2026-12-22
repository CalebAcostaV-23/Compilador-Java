import java.io.*;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class MatrizTransicion {
    private int[][] matriz;
    private int numEstados;
    private int numColumnas;

    public MatrizTransicion(String ruta) throws IOException {
        InputStream in = resolverStream(ruta);
        if (in == null) {
            throw new FileNotFoundException("No se pudo localizar la matriz léxica ni en disco ni en recursos: " + ruta);
        }
        try (in) {
            if (ruta.toLowerCase().endsWith(".csv")) {
                cargarCSV(in);
            } else {
                cargarXLSX(in);
            }
        }
    }

    public MatrizTransicion(InputStream in, boolean esCSV) throws IOException {
        if (esCSV) {
            cargarCSV(in);
        } else {
            cargarXLSX(in);
        }
    }

    private static InputStream resolverStream(String ruta) {
        // 1. Intentar archivo directo en disco
        File fDirecto = new File(ruta);
        if (fDirecto.exists()) {
            try {
                return new FileInputStream(fDirecto);
            } catch (Exception ignored) {}
        }

        String nombreSimple = fDirecto.getName();

        // 2. Intentar en directorio de ejecución o padre
        File fSimple = new File(nombreSimple);
        if (fSimple.exists()) {
            try {
                return new FileInputStream(fSimple);
            } catch (Exception ignored) {}
        }

        // 3. Intentar como recurso en el classpath (empaquetado en JAR o Maven resources)
        InputStream res = MatrizTransicion.class.getResourceAsStream("/" + nombreSimple);
        if (res != null) return res;

        res = MatrizTransicion.class.getClassLoader().getResourceAsStream(nombreSimple);
        if (res != null) return res;

        res = Thread.currentThread().getContextClassLoader().getResourceAsStream(nombreSimple);
        return res;
    }

    private void cargarCSV(InputStream in) throws IOException {
        List<int[]> filas = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
            String linea;
            boolean primeraFila = true;
            while ((linea = br.readLine()) != null) {
                if (primeraFila) { primeraFila = false; continue; } // saltar encabezado
                linea = linea.trim();
                if (linea.isEmpty()) continue;

                String[] partes = linea.split(",", -1);
                if (partes.length < 2) continue;

                int numTransiciones = partes.length - 1;
                int[] datos = new int[numTransiciones];
                boolean filaValida = false;

                for (int i = 1; i < partes.length; i++) {
                    String val = partes[i].trim();
                    if (val.isEmpty()) {
                        datos[i - 1] = 500;
                    } else {
                        try {
                            datos[i - 1] = Integer.parseInt(val);
                            filaValida = true;
                        } catch (NumberFormatException e) {
                            datos[i - 1] = 500;
                        }
                    }
                }

                if (filaValida) filas.add(datos);
            }
        }

        numEstados = filas.size();
        numColumnas = filas.isEmpty() ? 0 : filas.get(0).length;
        matriz = new int[numEstados][numColumnas];

        for (int i = 0; i < numEstados; i++) {
            int[] fila = filas.get(i);
            for (int j = 0; j < numColumnas && j < fila.length; j++) {
                matriz[i][j] = fila[j];
            }
        }
    }

    private void cargarXLSX(InputStream in) throws IOException {
        List<int[]> filas = new ArrayList<>();

        try (Workbook wb = new XSSFWorkbook(in)) {
            Sheet hoja = wb.getSheetAt(0);
            boolean primeraFila = true;

            for (Row fila : hoja) {
                if (primeraFila) {
                    primeraFila = false;
                    continue; // saltar encabezado
                }

                int numCeldas = fila.getLastCellNum();
                if (numCeldas < 2) continue;

                int[] datos = new int[numCeldas - 1];
                boolean filaValida = false;

                for (int i = 1; i < numCeldas; i++) {
                    Cell celda = fila.getCell(i);
                    if (celda == null || celda.getCellType() == CellType.BLANK) {
                        datos[i - 1] = 500;
                    } else {
                        try {
                            datos[i - 1] = (int) celda.getNumericCellValue();
                            filaValida = true;
                        } catch (Exception e) {
                            datos[i - 1] = 500;
                        }
                    }
                }

                if (filaValida) filas.add(datos);
            }
        }

        numEstados = filas.size();
        numColumnas = filas.isEmpty() ? 0 : filas.get(0).length;
        matriz = new int[numEstados][numColumnas];

        for (int i = 0; i < numEstados; i++) {
            int[] fila = filas.get(i);
            for (int j = 0; j < numColumnas && j < fila.length; j++) {
                matriz[i][j] = fila[j];
            }
        }
    }

    public int getSiguienteEstado(int estado, int columna) {
        if (estado < 0 || estado >= numEstados) return 500;
        if (columna < 0 || columna >= numColumnas) return 500;
        return matriz[estado][columna];
    }

    public int getNumEstados() { return numEstados; }
    public int getNumColumnas() { return numColumnas; }
}
