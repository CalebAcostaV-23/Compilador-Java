
public class MapeoColumnas {

    public static int getColumna(char c) {
        // Operadores y delimitadores especiales
        switch (c) {
            case '/':  return 0;
            case '"':  return 1;
            case '\'': return 2;
            case '_':  return 23;
            case '+':  return 24;
            case '-':  return 25;
            case '*':  return 26;
            case '%':  return 27;
            case '&':  return 28;
            case '|':  return 29;
            case '^':  return 30;
            case '!':  return 31;
            case '=':  return 32;
            case '@':  return 33;
            case '#':  return 34;
            case '$':  return 35;
            case '\u00BF': return 36; // ¿
            case '\u00A1': return 37; // ¡
            case '<':  return 38;
            case '>':  return 39;
            case '~':  return 40;
            case '?':  return 41;
            case '{':  return 42;
            case '}':  return 43;
            case '[':  return 44;
            case ']':  return 45;
            case '(':  return 46;
            case ')':  return 47;
            case '.':  return 48;
            case ',':  return 49;
            case ';':  return 50;
            case ':':  return 51;
            case '\n': return 52;
            case '\r': return 52;
        }

        // Dígitos
        if (c >= '0' && c <= '1') return 20;
        if (c >= '2' && c <= '7') return 21;
        if (c >= '8' && c <= '9') return 22;

        // Letras mayúsculas
        if (c == 'A') return 3;
        if (c == 'B') return 4;
        if (c == 'C') return 6;
        if (c == 'D') return 7;
        if (c >= 'E' && c <= 'F') return 9;
        if (c == 'G' || c == 'H' || c == 'I') return 9;
        if (c >= 'J' && c <= 'K') return 10;
        if (c == 'L') return 11;
        if (c >= 'M' && c <= 'N') return 13;
        if (c == 'Ñ') return 13;
        if (c == 'O') return 14;
        if (c >= 'P' && c <= 'W') return 16;
        if (c == 'X') return 17;
        if (c >= 'Y' && c <= 'Z') return 19;

        // Letras minúsculas con columna propia
        if (c == 'b') return 5;
        if (c == 'd') return 8;
        if (c == 'l') return 12;
        if (c == 'o') return 15;
        if (c == 'x') return 18;

        // Resto de minúsculas — agrupadas con la categoría más cercana
        if (c == 'a') return 3;
        if (c == 'c') return 6;
        if (c >= 'e' && c <= 'i') return 9;    // e,f,g,h,i → E-F range
        if (c == 'j' || c == 'k') return 10;   // j,k → J-K range
        if (c >= 'm' && c <= 'n') return 13;   // m,n → M-Ñ range
        if (c == 'ñ') return 13;
        if (c >= 'p' && c <= 'w') return 16;   // p-w → P-W range
        if (c == 'y' || c == 'z') return 19;   // y,z → Y-Z range

        // Espacio y tabulador
        if (c == ' ' || c == '\t') return 53;

        return 53; // OC - otro carácter
    }
}
