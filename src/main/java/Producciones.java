/**
 * Tabla de producciones de la gramática LL(1).
 *
 * Los no-terminales se representan por su nombre exacto tal como aparece
 * en la matriz sintáctica.  Los terminales se representan como "T:N" donde
 * N es el índice de columna 0-based de MapeoTokensSintactico.
 *
 * Índice 0 no se usa; producciones 1-143 están en TABLA[1..143].
 */
public class Producciones {

    // T:N shorthands para legibilidad
    private static final String REG   = "T:0";
    private static final String VAR   = "T:1";
    private static final String DEF   = "T:2";
    private static final String ID    = "T:3";
    private static final String MAIN  = "T:4";
    private static final String EQ    = "T:5";
    private static final String PLEQ  = "T:6";   // +=
    private static final String MNEQ  = "T:7";   // -=
    private static final String DVEQ  = "T:8";   // /=
    private static final String MLEQ  = "T:9";   // *=
    private static final String LBRA  = "T:10";  // {
    private static final String RBRA  = "T:11";  // }
    private static final String LBKT  = "T:12";  // [
    private static final String RBKT  = "T:13";  // ]
    private static final String LPAR  = "T:14";  // (
    private static final String RPAR  = "T:15";  // )
    private static final String SEMI  = "T:16";  // ;
    private static final String COMA  = "T:17";  // ,
    private static final String CENT  = "T:18";  // Const_ent
    private static final String CREAL = "T:19";  // Const_real
    private static final String CCAD  = "T:20";  // Const_cadena
    private static final String CDEC  = "T:21";  // Const_Decimal
    private static final String COCT  = "T:22";  // Const_Octal
    private static final String CHEX  = "T:23";  // Const_Hexadecimal
    private static final String CEXP  = "T:24";  // Const_Exponencial
    private static final String CBIN  = "T:25";  // Binario
    private static final String TRUE  = "T:26";
    private static final String FALSE = "T:27";
    private static final String NULL  = "T:28";
    private static final String INC   = "T:29";  // ++
    private static final String DEC   = "T:30";  // --
    private static final String NOT   = "T:31";  // !
    private static final String TILD  = "T:32";  // ~
    private static final String POW2  = "T:33";  // ^
    private static final String STAR  = "T:34";  // *
    private static final String DIV   = "T:35";  // /
    private static final String HASH  = "T:36";  // #
    private static final String MOD   = "T:37";  // %
    private static final String AMP   = "T:38";  // &
    private static final String OR2   = "T:39";  // ||
    private static final String OR1   = "T:40";  // |
    private static final String AND2  = "T:41";  // &&
    private static final String LT    = "T:42";  // <
    private static final String LE    = "T:43";  // <=
    private static final String GE    = "T:44";  // >=
    private static final String NEQ   = "T:45";  // !=
    private static final String EEQ   = "T:46";  // ==
    private static final String GT    = "T:47";  // >
    private static final String MINUS = "T:48";  // -
    private static final String PLUS  = "T:49";  // +
    private static final String SHL   = "T:50";  // <<
    private static final String SHR   = "T:51";  // >>
    private static final String USHR  = "T:52";  // >>>
    private static final String QUEST = "T:53";  // ?
    private static final String COLON = "T:54";  // :
    private static final String CREAD = "T:55";  // Console.read
    private static final String CLOG  = "T:56";  // Console.log
    private static final String IF    = "T:57";
    private static final String WHILE = "T:58";
    private static final String DO    = "T:59";
    private static final String RET   = "T:60";  // return
    private static final String FOR   = "T:61";
    private static final String SWT   = "T:62";  // switch
    private static final String CASE  = "T:63";
    private static final String BRK   = "T:64";  // break
    private static final String DFLT  = "T:65";  // default
    private static final String ELIF  = "T:66";  // elseif
    private static final String ELSE  = "T:67";
    private static final String CLR   = "T:68";  // CLEAR
    private static final String SQRT  = "T:69";
    private static final String POWF  = "T:70";  // POW
    private static final String SQRTV = "T:71";
    private static final String STRLN = "T:72";  // STRLEN
    private static final String CONCT = "T:73";  // concat
    private static final String COPY  = "T:74";
    private static final String VALF  = "T:75";  // val
    private static final String STRF  = "T:76";  // str
    private static final String SIN   = "T:77";
    private static final String COS   = "T:78";
    private static final String TAN   = "T:79";
    private static final String CHR   = "T:80";
    private static final String PRED  = "T:81";
    private static final String SUCC  = "T:82";
    private static final String INCF  = "T:83";  // inc (función)
    private static final String DECF  = "T:84";  // dec (función)
    private static final String SQRF  = "T:85";  // sqr

    // Acciones Semánticas de Ámbito / Zonas
    public static final String SEM_800 = "SEM:800"; // Apertura de bloque/main: activa AE, nuevo ámbito
    public static final String SEM_801 = "SEM:801"; // Cierre de bloque/main: desactiva AE, sale ámbito
    public static final String SEM_802 = "SEM:802"; // def: creación y entrada a ámbito de función
    public static final String SEM_803 = "SEM:803"; // def: fin y salida de ámbito de función
    public static final String SEM_804 = "SEM:804"; // Declaración de variable / parámetro (validar duplicada)
    public static final String SEM_805 = "SEM:805"; // Uso de variable en expresión (validar no declarada)

    private static final String[][] TABLA = {
        null, // [0] no usado

        // 1: Programa → A1 main ( ) { SEM_800 STATU B1 } SEM_801 K1
        {"A1", MAIN, LPAR, RPAR, LBRA, SEM_800, "STATU", "B1", RBRA, SEM_801, "K1"},

        // 2: A1 → reg id { id C1 } A1
        {REG, ID, LBRA, ID, "C1", RBRA, "A1"},

        // 3: A1 → var DECL_VAR ; A1
        {VAR, "DECL_VAR", SEMI, "A1"},

        // 4: A1 → def id SEM_804 SEM_802 LISTA_DE_PARAMETROS PROGRAMA A1
        {DEF, ID, SEM_804, SEM_802, "LISTA_DE_PARAMETROS", "PROGRAMA", "A1"},

        // 5: A1 → id SEM_804 = OR G1 ; A1
        {ID, SEM_804, EQ, "OR", "G1", SEMI, "A1"},

        // 6: A1 → ε
        {},

        // 7: B1 → ; STATU B1
        {SEMI, "STATU", "B1"},

        // 8: B1 → ε
        {},

        // 9: C1 → , id C1
        {COMA, ID, "C1"},

        // 10: C1 → ε
        {},

        // 11: E1 → [ Const_Decimal F1 ]
        {LBKT, CDEC, "F1", RBKT},

        // 12: E1 → ε
        {},

        // 13: F1 → , Const_Decimal F1
        {COMA, CDEC, "F1"},

        // 14: F1 → ε
        {},

        // 15: G1 → , id SEM_804 = OR G1
        {COMA, ID, SEM_804, EQ, "OR", "G1"},

        // 16: G1 → ε
        {},

        // 17: LISTA_DE_PARAMETROS → ( LP_OPT )
        {LPAR, "LP_OPT", RPAR},

        // 18: A2 → , id SEM_804 A2
        {COMA, ID, SEM_804, "A2"},

        // 19: A2 → ε
        {},

        // 20: EXP_PAS → SIMPLE_EXP_PASCAL A3
        {"SIMPLE_EXP_PASCAL", "A3"},

        // 21: A3 → < SIMPLE_EXP_PASCAL
        {LT, "SIMPLE_EXP_PASCAL"},

        // 22: A3 → >= SIMPLE_EXP_PASCAL
        {GE, "SIMPLE_EXP_PASCAL"},

        // 23: A3 → <= SIMPLE_EXP_PASCAL
        {LE, "SIMPLE_EXP_PASCAL"},

        // 24: A3 → != SIMPLE_EXP_PASCAL
        {NEQ, "SIMPLE_EXP_PASCAL"},

        // 25: A3 → == SIMPLE_EXP_PASCAL
        {EEQ, "SIMPLE_EXP_PASCAL"},

        // 26: A3 → > SIMPLE_EXP_PASCAL
        {GT, "SIMPLE_EXP_PASCAL"},

        // 27: A3 → ε
        {},

        // 28: CONSTANTE_S/SIGNO → Const_real
        {CREAL},

        // 29: CONSTANTE_S/SIGNO → Const_cadena
        {CCAD},

        // 30: CONSTANTE_S/SIGNO → CONST_NUMERICA
        {"CONST_NUMERICA"},

        // 31: CONSTANTE_S/SIGNO → true
        {TRUE},

        // 32: CONSTANTE_S/SIGNO → false
        {FALSE},

        // 33: CONSTANTE_S/SIGNO → Const_Exponencial
        {CEXP},

        // 34: CONSTANTE_S/SIGNO → null
        {NULL},

        // 35: CONST_NUMERICA → Binario
        {CBIN},

        // 36: CONST_NUMERICA → Const_Decimal
        {CDEC},

        // 37: CONST_NUMERICA → Const_Octal
        {COCT},

        // 38: CONST_NUMERICA → Const_Hexadecimal
        {CHEX},

        // 39: OR → AND A4
        {"AND", "A4"},

        // 40: A4 → || AND A4
        {OR2, "AND", "A4"},

        // 41: A4 → | AND A4
        {OR1, "AND", "A4"},

        // 42: A4 → ε
        {},

        // 43: AND → EXP_PAS A5
        {"EXP_PAS", "A5"},

        // 44: A5 → && EXP_PAS A5
        {AND2, "EXP_PAS", "A5"},

        // 45: A5 → & EXP_PAS A5
        {AMP, "EXP_PAS", "A5"},

        // 46: A5 → ε
        {},

        // 47: TERMINO_PASCAL → ELEVACION A6
        {"ELEVACION", "A6"},

        // 48: A6 → * ELEVACION A6   (recursivo: permite a * b * c)
        {STAR, "ELEVACION", "A6"},

        // 49: A6 → / ELEVACION A6
        {DIV, "ELEVACION", "A6"},

        // 50: A6 → # ELEVACION A6
        {HASH, "ELEVACION", "A6"},

        // 51: A6 → % ELEVACION A6
        {MOD, "ELEVACION", "A6"},

        // 52: A6 → ε
        {},

        // 53: FACTOR → DECLARACION_CONSTANTES
        {"DECLARACION_CONSTANTES"},

        // 54: FACTOR → ++ id SEM_805 A7
        {INC, ID, SEM_805, "A7"},

        // 55: FACTOR → -- id SEM_805 A7
        {DEC, ID, SEM_805, "A7"},

        // 56: FACTOR → id SEM_805 A7
        {ID, SEM_805, "A7"},

        // 57: FACTOR → ! ( OR )
        {NOT, LPAR, "OR", RPAR},

        // 58: FACTOR → ~ ( OR )
        {TILD, LPAR, "OR", RPAR},

        // 59: FACTOR → ( OR )
        {LPAR, "OR", RPAR},

        // 60: FACTOR → FUNCION
        {"FUNCION"},

        // 61: A7 → ARR ASIG OR C7
        {"ARR", "ASIG", "OR", "C7"},

        // 62: A7 → ( OR B7 ) C7
        {LPAR, "OR", "B7", RPAR, "C7"},

        // 63: A7 → ( ) C7
        {LPAR, RPAR, "C7"},

        // 64: A7 → ε
        {},

        // 65: B7 → , OR B7
        {COMA, "OR", "B7"},

        // 66: B7 → ε
        {},

        // 67: C7 → ? OR : OR
        {QUEST, "OR", COLON, "OR"},

        // 68: C7 → ε
        {},

        // 69: ELEVACION → FACTOR A8
        {"FACTOR", "A8"},

        // 70: A8 → ^ FACTOR A8
        {POW2, "FACTOR", "A8"},

        // 71: A8 → ε
        {},

        // 72: SIMPLE_EXP_PASCAL → TERMINO_PASCAL A9
        {"TERMINO_PASCAL", "A9"},

        // 73: A9 → - TERMINO_PASCAL A9   (recursivo: permite a - b - c)
        {MINUS, "TERMINO_PASCAL", "A9"},

        // 74: A9 → + TERMINO_PASCAL A9
        {PLUS, "TERMINO_PASCAL", "A9"},

        // 75: A9 → << TERMINO_PASCAL A9
        {SHL, "TERMINO_PASCAL", "A9"},

        // 76: A9 → >> TERMINO_PASCAL A9
        {SHR, "TERMINO_PASCAL", "A9"},

        // 77: A9 → >>> TERMINO_PASCAL A9
        {USHR, "TERMINO_PASCAL", "A9"},

        // 78: A9 → ε
        {},

        // 79: STATU → Console.read ( OR A10 )
        {CREAD, LPAR, "OR", "A10", RPAR},

        // 80: STATU → Console.log ( OR )
        {CLOG, LPAR, "OR", RPAR},

        // 81: STATU → if ( OR ) STATU B10
        {IF, LPAR, "OR", RPAR, "STATU", "B10"},

        // 82: STATU → OR
        {"OR"},

        // 83: STATU → { STATU C10 }
        {LBRA, "STATU", "C10", RBRA},

        // 84: STATU → while ( OR ) STATU
        {WHILE, LPAR, "OR", RPAR, "STATU"},

        // 85: STATU → do STATU while ( OR )
        {DO, "STATU", WHILE, LPAR, "OR", RPAR},

        // 86: STATU → return OR
        {RET, "OR"},

        // 87: STATU → for ( OR D10
        {FOR, LPAR, "OR", "D10"},

        // 88: STATU → switch ( OR ) { case OR : STATU break F10 G10
        {SWT, LPAR, "OR", RPAR, LBRA, CASE, "OR", COLON, "STATU", BRK, "F10", "G10"},

        // 89: A10 → , OR A10
        {COMA, "OR", "A10"},

        // 90: A10 → ε
        {},

        // 91: B10 → elseif ( OR ) STATU B10
        {ELIF, LPAR, "OR", RPAR, "STATU", "B10"},

        // 92: B10 → else STATU
        {ELSE, "STATU"},

        // 93: B10 → ε
        {},

        // 94: C10 → ; STATU C10
        {SEMI, "STATU", "C10"},

        // 95: C10 → ε
        {},

        // 96: D10 → , OR D10
        {COMA, "OR", "D10"},

        // 97: D10 → : OR ) STATU
        {COLON, "OR", RPAR, "STATU"},

        // 98: D10 → ε
        {},

        // 99: E10 → , OR E10
        {COMA, "OR", "E10"},

        // 100: E10 → ε
        {},

        // 101: F10 → case OR : STATU break F10
        {CASE, "OR", COLON, "STATU", BRK, "F10"},

        // 102: F10 → ε
        {},

        // 103: G10 → default : STATU H10 }
        {DFLT, COLON, "STATU", "H10", RBRA},

        // 104: G10 → }
        {RBRA},

        // 105: G10 → ε
        {},

        // 106: H10 → ; STATU G10
        {SEMI, "STATU", "G10"},

        // 107: H10 → ε
        {},

        // 108: FUNCION → CLEAR
        {CLR},

        // 109: FUNCION → SQRT ( OR )
        {SQRT, LPAR, "OR", RPAR},

        // 110: FUNCION → POW ( OR , OR )
        {POWF, LPAR, "OR", COMA, "OR", RPAR},

        // 111: FUNCION → SQRTV ( OR , OR )
        {SQRTV, LPAR, "OR", COMA, "OR", RPAR},

        // 112: FUNCION → STRLEN ( OR )
        {STRLN, LPAR, "OR", RPAR},

        // 113: FUNCION → concat ( OR , OR )
        {CONCT, LPAR, "OR", COMA, "OR", RPAR},

        // 114: FUNCION → copy ( OR , OR )
        {COPY, LPAR, "OR", COMA, "OR", RPAR},

        // 115: FUNCION → val ( OR , OR , OR )
        {VALF, LPAR, "OR", COMA, "OR", COMA, "OR", RPAR},

        // 116: FUNCION → str ( OR , OR )
        {STRF, LPAR, "OR", COMA, "OR", RPAR},

        // 117: FUNCION → sin ( OR )
        {SIN, LPAR, "OR", RPAR},

        // 118: FUNCION → cos ( OR )
        {COS, LPAR, "OR", RPAR},

        // 119: FUNCION → tan ( OR )
        {TAN, LPAR, "OR", RPAR},

        // 120: FUNCION → chr ( OR )
        {CHR, LPAR, "OR", RPAR},

        // 121: FUNCION → pred ( OR )
        {PRED, LPAR, "OR", RPAR},

        // 122: FUNCION → succ ( OR )
        {SUCC, LPAR, "OR", RPAR},

        // 123: FUNCION → inc ( OR )
        {INCF, LPAR, "OR", RPAR},

        // 124: FUNCION → dec ( OR )
        {DECF, LPAR, "OR", RPAR},

        // 125: FUNCION → sqr ( OR )
        {SQRF, LPAR, "OR", RPAR},

        // 126: ARR → [ OR A11 ]
        {LBKT, "OR", "A11", RBKT},

        // 127: A11 → , OR A11
        {COMA, "OR", "A11"},

        // 128: A11 → ε
        {},

        // 129: ASIG → =
        {EQ},

        // 130: ASIG → +=
        {PLEQ},

        // 131: ASIG → -=
        {MNEQ},

        // 132: ASIG → /=
        {DVEQ},

        // 133: ASIG → *=
        {MLEQ},

        // 134: DECLARACION_CONSTANTES → + CONSTANTE_S/SIGNO
        {PLUS, "CONSTANTE_S/SIGNO"},

        // 135: DECLARACION_CONSTANTES → - CONSTANTE_S/SIGNO
        {MINUS, "CONSTANTE_S/SIGNO"},

        // 136: DECLARACION_CONSTANTES → CONSTANTE_S/SIGNO
        {"CONSTANTE_S/SIGNO"},

        // 137: PROGRAMA → { STATU B1 }
        {LBRA, "STATU", "B1", RBRA},

        // 138: A7 → ASIG OR C7  (scalar assignment: id = val, id += val, etc.)
        {"ASIG", "OR", "C7"},

        // 139: PROGRAMA → ε  (def sin cuerpo)
        {},

        // 140: J1 → , reg id id E1 J1  (múltiples var en una declaración)
        {COMA, REG, ID, ID, "E1", "J1"},

        // 141: J1 → ε
        {},

        // 142: K1 → ; A1 main ( ) { SEM_800 STATU B1 } SEM_801 K1  (múltiples bloques main)
        {SEMI, "A1", MAIN, LPAR, RPAR, LBRA, SEM_800, "STATU", "B1", RBRA, SEM_801, "K1"},

        // 143: K1 → ε
        {},

        // 144: D10 → ; STATU ; OR E10 ) STATU  (estilo C: for(inits; body; incr) stmt)
        {SEMI, "STATU", SEMI, "OR", "E10", RPAR, "STATU"},

        // 145: A1 → ; A1  (absorbe ; suelto después de def { } )
        {SEMI, "A1"},

        // 146: DECL_VAR → reg id id SEM_804 E1 J1  (var con tipo reg: var reg Tipo nombre[dims])
        {REG, ID, ID, SEM_804, "E1", "J1"},

        // 147: DECL_VAR → id SEM_804 E1 J2  (var con prefijo tipado: var #Dnombre[dims])
        {ID, SEM_804, "E1", "J2"},

        // 148: J2 → , id SEM_804 E1 J2  (múltiples vars tipadas)
        {COMA, ID, SEM_804, "E1", "J2"},

        // 149: J2 → ε
        {},

        // 150: LP_OPT → id SEM_804 A2  (parámetros presentes)
        {ID, SEM_804, "A2"},

        // 151: LP_OPT → ε  (sin parámetros)
        {},

        // 152-167: ampliaciones agregadas vía override en AnalizadorSintactico
        // para aceptar C-style switch, reg/var con multi-qualifier, id[idx] como
        // valor en expresión, y main() múltiple sin ;

        // 152: SEMI_OPT → ;
        {SEMI},

        // 153: SEMI_OPT → ε
        {},

        // 154: STATU → switch ( OR ) { case OR : STATU H10 BRK_OPT F10 G10
        {SWT, LPAR, "OR", RPAR, LBRA, CASE, "OR", COLON, "STATU", "H10", "BRK_OPT", "F10", "G10"},

        // 155: F10 → case OR : STATU H10 BRK_OPT F10
        {CASE, "OR", COLON, "STATU", "H10", "BRK_OPT", "F10"},

        // 156: STATU → break SEMI_OPT
        {BRK, "SEMI_OPT"},

        // 157: H10 → ; STATU H10  (recursivo, evita doble consumo de `}` en default)
        {SEMI, "STATU", "H10"},

        // 158: A1 → reg id REG_TAIL A1
        {REG, ID, "REG_TAIL", "A1"},

        // 159: REG_TAIL → { id C1 }  (struct)
        {LBRA, ID, "C1", RBRA},

        // 160: REG_TAIL → E1 ;  (arreglo/var simple)
        {"E1", SEMI},

        // 161: DECL_VAR → reg id DECL_VAR_T
        {REG, ID, "DECL_VAR_T"},

        // 162: DECL_VAR_T → reg id DECL_VAR_T  (qualifier recursivo)
        {REG, ID, "DECL_VAR_T"},

        // 163: DECL_VAR_T → id SEM_804 E1 J1  (nombre final + dims)
        {ID, SEM_804, "E1", "J1"},

        // 164: K1 → A1 main ( ) { SEM_800 STATU B1 } SEM_801 K1  (main múltiple sin ; separador)
        {"A1", MAIN, LPAR, RPAR, LBRA, SEM_800, "STATU", "B1", RBRA, SEM_801, "K1"},

        // 165: A7 → ARR A7_TAIL
        {"ARR", "A7_TAIL"},

        // 166: A7_TAIL → ASIG OR C7  (asignación a id[idx])
        {"ASIG", "OR", "C7"},

        // 167: A7_TAIL → ε  (id[idx] como valor)
        {},

        // 168: J2 → , DECL_VAR  (permite mezclar var comunes y reg separados por coma)
        {COMA, "DECL_VAR"},

        // 169: DECL_VAR_T → E1 J2  (permite reg sin duplicar tipo y con dimensiones)
        {"E1", "J2"},

        // 170: E1 → [ OR F1 ] E1  (permite expresiones en dimensiones de arreglo)
        {LBKT, "OR", "F1", RBKT, "E1"},

        // 171: G1 → , A1  (permite encadenar asignaciones y declaraciones complejas)
        {COMA, "A1"},

        // 172: J1 → , DECL_VAR  (permite mezclar variables con o sin reg en J1)
        {COMA, "DECL_VAR"},

        // 173: STATU → ε  (sentencia vacía según diagrama)
        {},

        // 174: STATU → return RETURN_OPT  (soporte de return opcional estilo Java)
        {RET, "RETURN_OPT"},

        // 175: RETURN_OPT → OR  (return con expresión)
        {"OR"},

        // 176: RETURN_OPT → ε  (return solo/void)
        {},

        // 177: A1 → DECL_VAR ; A1  (declaración de variables/arreglos subsecuentes sin 'var')
        {"DECL_VAR", SEMI, "A1"},

        // 178: BRK_OPT → break SEMI_OPT
        {BRK, "SEMI_OPT"},

        // 179: BRK_OPT → ε
        {},

        // 180: G10 → default : STATU H10 BRK_OPT }
        {DFLT, COLON, "STATU", "H10", "BRK_OPT", RBRA},
    };

    /** Retorna los símbolos de la parte derecha de la producción N (1-based). */
    public static String[] get(int n) {
        if (n < 1 || n >= TABLA.length) return new String[0];
        String[] p = TABLA[n];
        return p != null ? p : new String[0];
    }

    public static int total() { return TABLA.length - 1; }
}
