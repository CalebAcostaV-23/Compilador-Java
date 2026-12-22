public class Simbolo {
    private String id;
    private String tipo;      // int, real, str, bool, bin, oct, hex, exp, char, void
    private String clase;     // var, fun, par, reg
    private int ambito;       // 0, 1, 2...
    private String tarr;      // "-" o tipo base de arreglo
    private String dimArr;    // "-" o tamaño de dimensión
    private String noPar;     // "-" o cantidad de parámetros (para funciones)
    private String tparr;     // "-" o nombre de la función (para parámetros)
    private int linea;

    public Simbolo(String id, String tipo, String clase, int ambito,
                   String tarr, String dimArr, String noPar, String tparr, int linea) {
        this.id = id;
        this.tipo = tipo;
        this.clase = clase;
        this.ambito = ambito;
        this.tarr = (tarr != null && !tarr.isEmpty() && !"-".equals(tarr)) ? tarr : "-";
        this.dimArr = (dimArr != null && !dimArr.isEmpty() && !"0".equals(dimArr) && !"-".equals(dimArr)) ? dimArr : "-";
        this.noPar = (noPar != null && !noPar.isEmpty() && !"0".equals(noPar) && !"-".equals(noPar)) ? noPar : "-";
        this.tparr = (tparr != null && !tparr.isEmpty() && !"0".equals(tparr) && !"-".equals(tparr)) ? tparr : "-";
        this.linea = linea;
    }

    public static String deducirTipo(String id) {
        if (id == null || id.isEmpty()) return "decimal";
        String lower = id.toLowerCase();
        if (lower.startsWith("#d")) return "decimal";
        if (lower.startsWith("#b")) return "binario";
        if (lower.startsWith("#o")) return "octal";
        if (lower.startsWith("#x")) return "hexadecimal";
        if (lower.startsWith("#"))  return "decimal";
        if (id.startsWith("$"))     return "real";
        if (id.startsWith("@"))     return "cadena";
        if (id.startsWith("¿") || id.startsWith("\u00bf")) return "exponencial";
        if (id.startsWith("¡") || id.startsWith("\u00a1")) return "boolean";
        return "decimal";
    }

    // Getters y Setters
    public String getId()           { return id; }
    public String getTipo()         { return tipo; }
    public void setTipo(String t)   { this.tipo = t; }
    public String getClase()        { return clase; }
    public void setClase(String c)  { this.clase = c; }
    public int getAmbito()          { return ambito; }
    public String getTarr()         { return tarr; }
    public void setTarr(String t)   { this.tarr = t; }
    public String getDimArr()       { return dimArr; }
    public void setDimArr(String d) { this.dimArr = d; }
    public String getNoPar()        { return noPar; }
    public void setNoPar(String n)  { this.noPar = n; }
    public String getTParr()        { return tparr; }
    public void setTParr(String t)  { this.tparr = t; }
    public int getLinea()           { return linea; }

    @Override
    public String toString() {
        return String.format("%s | %s | %s | %d | %s | %s | %s | %s",
                id, tipo, clase, ambito, tarr, dimArr, noPar, tparr);
    }
}
