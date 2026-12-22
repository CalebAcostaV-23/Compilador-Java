public class MapeoTokensSintactico {

    public static final int EOF_COLUMNA = 86; // columna $ (col 87 en 1-based)

    /**
     * Devuelve el índice de columna (0-based) de la matriz sintáctica
     * para el código de token del analizador léxico.
     * Retorna -1 si el token no pertenece a ninguna columna sintáctica.
     */
    public static int getColumna(int tokenCode) {
        switch (tokenCode) {
            case -121: return 0;   // reg
            case -122: return 1;   // var
            case -123: return 2;   // def
            case -72:  return 3;   // id (@nombre sin prefijo)
            case -15:  return 3;   // id @nombre
            case -16:  return 3;   // id #B_var
            case -17:  return 3;   // id #D_var
            case -18:  return 3;   // id #O_var
            case -19:  return 3;   // id #X_var
            case -20:  return 3;   // id $nombre
            case -21:  return 3;   // id ¿nombre
            case -22:  return 3;   // id ¡nombre
            case -120: return 4;   // main
            case -45:
            case -33:
            case -36:
            case -41:
            case -46:
            case -52:
            case -58:
            case -59:  return 5;   // = y asignaciones compuestas
            case -25:  return 6;   // +=
            case -28:  return 7;   // -=
            case -4:   return 8;   // /=
            case -145: return 9;   // *=
            case -62:  return 10;  // {
            case -63:  return 11;  // }
            case -64:  return 12;  // [
            case -65:  return 13;  // ]
            case -66:  return 14;  // (
            case -67:  return 15;  // )
            case -70:  return 16;  // ;
            case -69:  return 17;  // ,
            // col 18 = Const_ent, siempre 506 en la matriz — token -11 se mapea a Const_Decimal
            case -12:
            case -13:
            case -14:  return 19;  // Const_real
            case -5:
            case -6:   return 20;  // Const_cadena
            case -11:  return 21;  // Const_Decimal
            case -8:   return 22;  // Const_Octal
            case -9:   return 23;  // Const_Hexadecimal
            // -15 al -22 son identificadores tipados (@, #B, #D, #O, #X, $, ¿, ¡) — mapeados a col 3 (id)
            case -7:   return 25;  // Binario
            case -90:  return 26;  // true
            case -91:  return 27;  // false
            case -92:  return 28;  // null
            case -24:  return 29;  // ++
            case -27:  return 30;  // --
            case -42:  return 31;  // !
            case -60:  return 32;  // ~
            case -40:
            case -30:  return 33;  // ^ y ** (exponente)
            case -29:  return 34;  // *
            case -3:   return 35;  // /
            case -146: return 36;  // #
            case -32:  return 37;  // %
            case -34:  return 38;  // &
            case -39:  return 39;  // ||
            case -37:  return 40;  // |
            case -35:  return 41;  // &&
            case -49:  return 42;  // <
            case -51:  return 43;  // <=
            case -57:  return 44;  // >=
            case -43:
            case -44:
            case -53:  return 45;  // != , !== , <>
            case -47:
            case -48:  return 46;  // == , ===
            case -54:  return 47;  // >
            case -26:  return 48;  // -
            case -23:  return 49;  // +
            case -50:  return 50;  // <<
            case -55:  return 51;  // >>
            case -56:  return 52;  // >>>
            case -61:  return 53;  // ?
            case -71:  return 54;  // :
            case -127: return 55;  // Console.read
            case -95:
            case -97:  return 56;  // Console.log (−97 por bug histórico del léxico)
            case -73:  return 57;  // if
            case -78:  return 58;  // while
            case -77:  return 59;  // do
            case -124: return 60;  // return
            case -76:  return 61;  // for
            case -75:  return 62;  // switch
            case -119: return 63;  // case
            case -79:  return 64;  // break
            case -126: return 65;  // default
            case -125: return 66;  // elseif
            case -74:  return 67;  // else
            case -128: return 68;  // CLEAR
            case -129: return 69;  // SQRT
            case -130: return 70;  // POW
            case -131: return 71;  // SQRTV
            case -132: return 72;  // STRLEN
            case -112: return 73;  // concat
            case -144: return 74;  // copy
            case -142: return 75;  // val
            case -143: return 76;  // str
            case -133: return 77;  // sin
            case -134: return 78;  // cos
            case -135: return 79;  // tan
            case -136: return 80;  // chr
            case -137: return 81;  // pred
            case -138: return 82;  // succ
            case -139: return 83;  // inc
            case -140: return 84;  // dec
            case -141: return 85;  // sqr
            default:   return -1;
        }
    }

    /** Nombre legible para mostrar en mensajes de error. */
    public static String getNombre(int columna) {
        String[] nombres = {
            "reg","var","def","id","main","=","+=","-=","/=","*=",
            "{","}","[","]","(",")",";",",","Const_ent","Const_real",
            "Const_cadena","Const_Decimal","Const_Octal","Const_Hexadecimal",
            "Const_Exponencial","Binario","true","false","null","++","--",
            "!","~","^","*","/","#","%","&","||","|","&&",
            "<","<=",">=","!=","==",">","-","+","<<",">>",">>>",
            "?",":","Console.read","Console.log","if","while","do","return",
            "for","switch","case","break","default","elseif","else",
            "CLEAR","SQRT","POW","SQRTV","STRLEN","concat","copy","val","str",
            "sin","cos","tan","chr","pred","succ","inc","dec","sqr","$"
        };
        if (columna >= 0 && columna < nombres.length) return nombres[columna];
        return "col" + columna;
    }
}
