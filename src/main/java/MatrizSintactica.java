import java.io.*;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class MatrizSintactica {
    private int[][] matriz;
    private Map<String, Integer> ntIndex;
    private int numNT;
    private int numCols;

    public MatrizSintactica(String ruta) throws IOException {
        ntIndex = new HashMap<>();
        InputStream in = resolverStream(ruta);
        if (in == null) {
            throw new FileNotFoundException("No se pudo localizar la matriz sintáctica ni en disco ni en recursos: " + ruta);
        }
        try (in) {
            if (ruta.toLowerCase().endsWith(".xlsx")) {
                cargarXLSX(in);
            } else {
                cargarCSV(in);
            }
        }
    }

    public MatrizSintactica(InputStream in, boolean esXLSX) throws IOException {
        ntIndex = new HashMap<>();
        if (esXLSX) {
            cargarXLSX(in);
        } else {
            cargarCSV(in);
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
        InputStream res = MatrizSintactica.class.getResourceAsStream("/" + nombreSimple);
        if (res != null) return res;

        res = MatrizSintactica.class.getClassLoader().getResourceAsStream(nombreSimple);
        if (res != null) return res;

        res = Thread.currentThread().getContextClassLoader().getResourceAsStream(nombreSimple);
        return res;
    }

    private void cargarXLSX(InputStream in) throws IOException {
        List<int[]> filas = new ArrayList<>();

        try (Workbook wb = new XSSFWorkbook(in)) {
            Sheet hoja = wb.getSheetAt(0);
            boolean primeraFila = true;
            int rowIdx = 0;

            for (Row fila : hoja) {
                if (primeraFila) { primeraFila = false; continue; }

                Cell celdaNT = fila.getCell(0);
                if (celdaNT == null) continue;
                String ntName = celdaNT.toString().trim();
                if (ntName.isEmpty()) continue;

                int numCeldas = fila.getLastCellNum() - 1;
                int[] datos = new int[numCeldas];

                for (int c = 1; c <= numCeldas; c++) {
                    Cell celda = fila.getCell(c);
                    if (celda == null) {
                        datos[c - 1] = 506;
                    } else {
                        try {
                            datos[c - 1] = (int) celda.getNumericCellValue();
                        } catch (Exception e) {
                            datos[c - 1] = 506;
                        }
                    }
                }

                ntIndex.put(ntName, rowIdx++);
                filas.add(datos);
            }
        }

        numNT   = filas.size();
        numCols = filas.isEmpty() ? 0 : filas.get(0).length;
        matriz  = new int[numNT][numCols];
        for (int i = 0; i < numNT; i++) {
            int[] f = filas.get(i);
            for (int j = 0; j < numCols && j < f.length; j++) {
                matriz[i][j] = f[j];
            }
        }
    }

    private void cargarCSV(InputStream in) throws IOException {
        List<int[]> filas = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"))) {
            String linea;
            boolean primeraFila = true;
            int rowIdx = 0;

            while ((linea = br.readLine()) != null) {
                if (primeraFila) { primeraFila = false; continue; }
                linea = linea.trim();
                if (linea.isEmpty()) continue;

                String[] partes = linea.split(",", -1);
                if (partes.length < 2) continue;

                String ntName = partes[0].trim().replace("﻿", "");
                int[] datos = new int[partes.length - 1];

                for (int i = 1; i < partes.length; i++) {
                    String val = partes[i].trim();
                    if (val.isEmpty()) {
                        datos[i - 1] = 506;
                    } else {
                        try {
                            datos[i - 1] = Integer.parseInt(val);
                        } catch (NumberFormatException e) {
                            datos[i - 1] = 506;
                        }
                    }
                }

                ntIndex.put(ntName, rowIdx++);
                filas.add(datos);
            }
        }

        numNT   = filas.size();
        numCols = filas.isEmpty() ? 0 : filas.get(0).length;
        matriz  = new int[numNT][numCols];
        for (int i = 0; i < numNT; i++) {
            int[] f = filas.get(i);
            for (int j = 0; j < numCols && j < f.length; j++) {
                matriz[i][j] = f[j];
            }
        }
    }

    // Overrides en código (parches sin tocar el .xlsx). Se consultan ANTES de la matriz.
    private final Map<String, Map<Integer, Integer>> overrides = new HashMap<>();
    private final Set<String> nuevosNT = new HashSet<>();

    public void addOverride(String nt, int columna, int produccion) {
        overrides.computeIfAbsent(nt, k -> new HashMap<>()).put(columna, produccion);
        if (!ntIndex.containsKey(nt)) nuevosNT.add(nt);
    }

    public int getProduccion(String nt, int columna) {
        Map<Integer, Integer> ov = overrides.get(nt);
        if (ov != null) {
            Integer p = ov.get(columna);
            if (p != null) return p;
        }
        Integer row = ntIndex.get(nt);
        if (row == null) return 506;
        if (columna < 0 || columna >= numCols) return 506;
        return matriz[row][columna];
    }

    public boolean esNT(String simbolo) {
        return ntIndex.containsKey(simbolo) || nuevosNT.contains(simbolo);
    }

    public Set<String> getNTs() { return ntIndex.keySet(); }
    public int getNumNT()   { return numNT; }
    public int getNumCols() { return numCols; }
}
