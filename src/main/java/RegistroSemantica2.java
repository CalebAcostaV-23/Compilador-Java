public class RegistroSemantica2 {
    private final int linea;
    private final int cve;
    private final String funcion; // Columna requerida en Semantica 3 (ej. "concat_p1", "strlen", etc. o "-" si no aplica)
    private final String topePilaPersonalizado; // Si viene especificado, ej "Int/Real/Exp/Id"
    private final String reglaStr;
    private final String nombreRegla;
    private final String situacion;
    private final String lexema;
    private final int ambito;
    private String idDestino;
    private String lexemaOriginal;

    public RegistroSemantica2(int linea, int cve, String situacion, String lexema, int ambito) {
        this(linea, cve, "-", null, null, situacion, lexema, ambito);
    }

    public RegistroSemantica2(int linea, int cve, String nombreRegla, String situacion, String lexema, int ambito) {
        this(linea, cve, "-", null, nombreRegla, situacion, lexema, ambito);
    }

    public RegistroSemantica2(int linea, int cve, String funcion, String topePilaPersonalizado, String situacion, String lexema, int ambito) {
        this(linea, cve, funcion, topePilaPersonalizado, null, situacion, lexema, ambito);
    }

    public RegistroSemantica2(int linea, int cve, String funcion, String topePilaPersonalizado, String nombreRegla, String situacion, String lexema, int ambito) {
        this.linea = linea;
        this.cve = cve;
        this.funcion = (funcion != null && !funcion.trim().isEmpty()) ? funcion.trim() : "-";
        this.topePilaPersonalizado = topePilaPersonalizado;
        this.nombreRegla = nombreRegla;
        this.reglaStr = formatearReglaCompleta(cve, nombreRegla);
        this.situacion = situacion != null ? situacion : "ACEPT";
        this.lexema = lexema != null ? lexema : "";
        this.ambito = ambito;
    }

    public static String formatearReglaCompleta(int cve, String nombreOpcional) {
        int numRegla = obtenerNumeroRegla(cve);
        String nombre = (nombreOpcional != null && !nombreOpcional.trim().isEmpty())
                ? nombreOpcional.trim()
                : obtenerNombreOficial(cve);

        return "Regla " + numRegla + ", CVE: " + cve + " - " + nombre;
    }

    private static int obtenerNumeroRegla(int cve) {
        if (cve >= 1010 && cve <= 1013) return 1;
        if (cve >= 1020 && cve <= 1022) return 2;
        if (cve == 1030) return 3;
        if (cve == 1040) return 4;
        if (cve == 1050) return 5;
        if (cve == 1060 || cve == 1061) return 6;
        if (cve == 1070) return 7;
        if (cve >= 1080 && cve <= 1084) return 8;
        if (cve == 1090) return 9;
        if (cve == 1100) return 10;
        if (cve == 1110) return 11;
        if (cve == 1120) return 12;
        if (cve == 1130 || cve == 1131) return 13;
        if (cve == 1140) return 14;
        if (cve >= 1150 && cve <= 1152) return 15;
        if (cve == 1160 || cve == 1161) return 16;
        if (cve == 1170 || cve == 1171) return 17;
        if (cve == 1180 || cve == 1181) return 18;
        if (cve == 1190) return 19;
        if (cve >= 2001 && cve <= 2018) return cve; // Semantica 3
        return 0;
    }

    private static String obtenerNombreOficial(int cve) {
        switch (cve) {
            case 1010: return "IF ES LÓGICO";
            case 1011: return "ELSEIF ES LÓGICO";
            case 1012: return "WHILE ES LÓGICO";
            case 1013: return "DO WHILE ES LÓGICO";
            case 1020: return "ASIGNACIÓN BÁSICA";
            case 1021: return "ASIGNACIÓN +=";
            case 1022: return "ASIGNACIÓN COMPUESTA";
            case 1030: return "AR-DIM";
            case 1040: return "AR-ENT";
            case 1050: return "AR-RANG";
            case 1060: return "TIPO";
            case 1061: return "CASE";
            case 1070: return "UTILIZACION DE UN OPERADOR UNARIO EN UN VALOR NUMERICO";
            case 1080: return "FOR INICIALIZACION";
            case 1081: return "ID COMPARACION";
            case 1082: return "INCREMENTO O DECREMENTO";
            case 1083: return "Manejo de cadenas";
            case 1084: return "Manejo de arreglos";
            case 1090: return "TIPOS VALIDOS";
            case 1100: return "VARIABLE DECLARADA";
            case 1110: return "PROCEDIMIENTO";
            case 1120: return "FUNCIONES";
            case 1130: return "RETURN DE FUNCIÓN";
            case 1131: return "TIPO DE RETORNO IGUAL";
            case 1140: return "NO RETURN DE PROCEDIMIENTO";
            case 1150: return "PARAMETROS DECLARADOS";
            case 1160: return "PARAMETROS DE TIPO";
            case 2001: return "CLEAR";
            case 2002: return "FUNCION NUMERICA";
            case 2003: return "POW P1";
            case 2004: return "POW/SQRTV P2";
            case 2005: return "CADENA P1";
            case 2006: return "ID CADENA DESTINO";
            case 2007: return "VAL P1/P2";
            case 2008: return "STR P1";
            case 2009: return "ENTERO P1/VAL P3";
            case 2010: return "PRED/SUCC P1";
            case 2011: return "SALIDA VOID";
            case 2012: return "SALIDA EXP";
            case 2013: return "SALIDA POW";
            case 2014: return "SALIDA STRLEN";
            case 2015: return "SALIDA CADENA";
            case 2016: return "SALIDA BOOLEAN";
            case 2017: return "SALIDA REAL/EXP";
            case 2018: return "SALIDA ENTERO";
            default:   return "REGLA SEMÁNTICA " + cve;
        }
    }

    public String getLexemaOriginal() {
        return lexemaOriginal != null ? lexemaOriginal : lexema;
    }

    public void setLexemaOriginal(String lexemaOriginal) {
        this.lexemaOriginal = lexemaOriginal;
    }

    public String getIdDestino() {
        return idDestino;
    }

    public void setIdDestino(String idDestino) {
        this.idDestino = idDestino;
    }

    public int getLinea() {
        return linea;
    }

    public int getRegla() {
        return cve;
    }

    public int getCve() {
        return cve;
    }

    public String getFuncion() {
        return funcion;
    }

    public String getReglaStr() {
        return reglaStr;
    }

    public String getNombreRegla() {
        return (nombreRegla != null && !nombreRegla.trim().isEmpty()) ? nombreRegla : reglaStr;
    }

    public String getSituacion() {
        return situacion;
    }

    public String getLexema() {
        return lexema;
    }

    public int getAmbito() {
        return ambito;
    }

    public boolean esError() {
        if (situacion == null) return false;
        String s = situacion.trim().toUpperCase();
        return s.startsWith("ERROR") || s.contains("INCOMPATIBLE") || s.contains("NO DECLARAD") || s.contains("INCORRECT") || s.equals("NA");
    }

    public boolean esAceptado() {
        return !esError();
    }

    public String getEstadoEdo() {
        // En Semántica 3: Acept o ERROR (exacto)
        return esError() ? "ERROR" : "Acept";
    }

    public String getTopePilaPersonalizado() {
        return topePilaPersonalizado;
    }

    public String getTopePila() {
        if (topePilaPersonalizado != null && !topePilaPersonalizado.isEmpty()) {
            return topePilaPersonalizado;
        }
        return "@R" + String.format("%03d", cve % 1000);
    }

    public String getDescripcion() {
        return situacion;
    }

    public Object[] toArray() {
        return new Object[]{linea, reglaStr, situacion, lexema, ambito};
    }

    @Override
    public String toString() {
        return String.format("Línea %-4d | %-12s | %-45s | %-45s | %-20s | Ámbito: %-2d",
                linea, funcion, reglaStr, situacion, lexema, ambito);
    }
}
