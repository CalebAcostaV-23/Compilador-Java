import java.util.HashMap;
import java.util.Map;

public class PalabrasReservadas {
    private static final Map<String, Integer> PALABRAS = new HashMap<>();

    static {
        // Palabras reservadas
        PALABRAS.put("if",          -73);
        PALABRAS.put("else",        -74);
        PALABRAS.put("switch",      -75);
        PALABRAS.put("for",         -76);
        PALABRAS.put("do",          -77);
        PALABRAS.put("while",       -78);
        PALABRAS.put("break",       -79);
        PALABRAS.put("continue",    -80);
        PALABRAS.put("let",         -81);
        PALABRAS.put("const",       -82);
        PALABRAS.put("undefined",   -83);
        PALABRAS.put("interface",   -84);
        PALABRAS.put("typeof",      -85);
        PALABRAS.put("any",         -86);
        PALABRAS.put("set",         -87);
        PALABRAS.put("get",         -88);
        PALABRAS.put("class",       -89);
        PALABRAS.put("true",        -90);
        PALABRAS.put("false",       -91);
        PALABRAS.put("null",        -92);
        PALABRAS.put("in",          -93);
        PALABRAS.put("of",          -94);
        PALABRAS.put("console.log", -95);
        PALABRAS.put("forEach",     -96);
        PALABRAS.put("toLowerCase", -97);
        PALABRAS.put("toUpperCase", -98);
        PALABRAS.put("length",      -99);
        PALABRAS.put("trim",        -100);
        PALABRAS.put("charAt",      -101);
        PALABRAS.put("startsWith",  -102);
        PALABRAS.put("endsWith",    -103);
        PALABRAS.put("indexOf",     -104);
        PALABRAS.put("Includes",    -105);
        PALABRAS.put("slice",       -106);
        PALABRAS.put("replace",     -107);
        PALABRAS.put("split",       -108);
        PALABRAS.put("push",        -109);
        PALABRAS.put("shift",       -110);
        PALABRAS.put("splice",      -111);
        PALABRAS.put("concat",      -112);
        PALABRAS.put("find",        -113);
        PALABRAS.put("findIndex",   -114);
        PALABRAS.put("filter",      -115);
        PALABRAS.put("map",         -116);
        PALABRAS.put("sort",        -117);
        PALABRAS.put("reverse",     -118);
        PALABRAS.put("case",        -119);
        PALABRAS.put("main",        -120);

        // Palabras reservadas sintácticas (fase 2)
        PALABRAS.put("reg",         -121);
        PALABRAS.put("var",         -122);
        PALABRAS.put("def",         -123);
        PALABRAS.put("return",      -124);
        PALABRAS.put("elseif",      -125);
        PALABRAS.put("default",     -126);
        PALABRAS.put("CLEAR",       -128);
        PALABRAS.put("SQRT",        -129);
        PALABRAS.put("POW",         -130);
        PALABRAS.put("SQRTV",       -131);
        PALABRAS.put("STRLEN",      -132);
        PALABRAS.put("sin",         -133);
        PALABRAS.put("cos",         -134);
        PALABRAS.put("tan",         -135);
        PALABRAS.put("chr",         -136);
        PALABRAS.put("pred",        -137);
        PALABRAS.put("succ",        -138);
        PALABRAS.put("inc",         -139);
        PALABRAS.put("dec",         -140);
        PALABRAS.put("sqr",         -141);
        PALABRAS.put("val",         -142);
        PALABRAS.put("str",         -143);
        PALABRAS.put("copy",        -144);

        // Palabras reservadas que comienzan con x
        PALABRAS.put("xtype",       -10);
    }

    public static int verificar(String lexema, int tokenIdentificador) {
        Integer t = PALABRAS.get(lexema);
        return t != null ? t : tokenIdentificador;
    }

    public static boolean esPalabraReservada(String lexema) {
        return PALABRAS.containsKey(lexema);
    }
}
