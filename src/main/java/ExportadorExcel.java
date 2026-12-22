import java.io.*;
import java.util.*;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public class ExportadorExcel {

        public static void exportar(String rutaSalida, AnalizadorLexico analizador, AnalizadorSintactico analizadorSint) throws IOException {
        exportar(rutaSalida, analizador, analizadorSint, null);
    }

    public static void exportar(String rutaSalida, AnalizadorLexico analizador, AnalizadorSintactico analizadorSint, List<RegistroSemantica2> listaSem2) throws IOException {
        List<Token> tokens                   = analizador.getTokens();
        List<ErrorLexico> errores            = analizador.getErrores();
        List<ErrorSintactico> erroresSint    = analizadorSint.getErrores();

        // Procesar Semántica 1 por expresión (alineada con formato oficial)
        ValidadorSemantico1.ResultadoSemantico1 resSem = ValidadorSemantico1.procesarSemantica1DesdeTokens(
            tokens, analizadorSint.getListaSimbolos(), analizadorSint.getRegistrosAmbitos()
        );

        try (Workbook wb = new XSSFWorkbook()) {

            // ── Hoja 1: Tokens ────────────────────────────────────────────────
            Sheet hojaTokens = wb.createSheet("Tokens");
            Row encTokens = hojaTokens.createRow(0);
            encTokens.createCell(0).setCellValue("Estado");
            encTokens.createCell(1).setCellValue("Lexema");
            encTokens.createCell(2).setCellValue("linea");

            int filaTokIdx = 1;
            for (int i = 0; i < tokens.size(); i++) {
                Token t = tokens.get(i);
                if (t.getToken() == -1 || t.getToken() == -2) continue;
                Row fila = hojaTokens.createRow(filaTokIdx++);
                fila.createCell(0).setCellValue(t.getToken());
                fila.createCell(1).setCellValue(t.getLexema());
                fila.createCell(2).setCellValue(t.getLinea());
            }

            // ── Hoja 2: Errores ───────────────────────────────────────────────
            Sheet hojaErrores = wb.createSheet("Errores");
            Row encErrores = hojaErrores.createRow(0);
            encErrores.createCell(0).setCellValue("Token");
            encErrores.createCell(1).setCellValue("Descripcion");
            encErrores.createCell(2).setCellValue("lexema");
            encErrores.createCell(3).setCellValue("tipo de error");
            encErrores.createCell(4).setCellValue("linea");

            List<FilaErrorExcel> todosLosErrores = new ArrayList<>();
            for (ErrorLexico e : errores) {
                todosLosErrores.add(new FilaErrorExcel(e.getToken(), e.getDescripcion(), e.getLexema(), "Léxico", e.getLinea()));
            }
            for (ErrorSintactico e : erroresSint) {
                String tipoSint = ("Ámbito".equalsIgnoreCase(e.getTipo()) || "Ambito".equalsIgnoreCase(e.getTipo())) ? "Ámbito" : "Sintáctico";
                todosLosErrores.add(new FilaErrorExcel(e.getCodigo(), e.getDescripcion(), e.getLexema(), tipoSint, e.getLinea()));
            }
            if (listaSem2 != null) {
                for (RegistroSemantica2 reg : listaSem2) {
                    if (reg.esError()) {
                        if (reg.getCve() >= 2001 && reg.getCve() <= 2018) {
                            todosLosErrores.add(new FilaErrorExcel(reg.getCve(), reg.getNombreRegla(), reg.getLexemaOriginal(), "Semántica 3", reg.getLinea()));
                        } else if (reg.getCve() == 1160) {
                            todosLosErrores.add(new FilaErrorExcel(565, "Incompatibilidad de tipos en argumentos: el tipo enviado no coincide con el parámetro declarado (Regla 1160)", reg.getLexema(), "Semántica 2", reg.getLinea()));
                        } else if (reg.getCve() == 1020 || reg.getCve() == 1021 || reg.getCve() == 1022) {
                            String lexAsig = (reg.getIdDestino() != null && !reg.getIdDestino().isEmpty())
                                    ? (reg.getIdDestino() + " = " + reg.getLexema())
                                    : reg.getLexema();
                            todosLosErrores.add(new FilaErrorExcel(535, "Incompatibilidad de tipos en sentencia de asignación: el identificador de destino no admite el tipo de la expresión evaluada", lexAsig, "Semántica 1", reg.getLinea()));
                        }
                    }
                }
            }

            todosLosErrores.sort(Comparator.comparingInt(a -> a.linea));

            int fila = 1;
            for (FilaErrorExcel err : todosLosErrores) {
                Row r = hojaErrores.createRow(fila++);
                if (err.codigo instanceof Number) {
                    r.createCell(0).setCellValue(((Number) err.codigo).doubleValue());
                } else {
                    try {
                        r.createCell(0).setCellValue(Double.parseDouble(err.codigo.toString()));
                    } catch (Exception ex) {
                        r.createCell(0).setCellValue(err.codigo.toString());
                    }
                }
                r.createCell(1).setCellValue(err.descripcion);
                try {
                    double numVal = Double.parseDouble(err.lexema.trim());
                    r.createCell(2).setCellValue(numVal);
                } catch (Exception ex) {
                    r.createCell(2).setCellValue(err.lexema);
                }
                r.createCell(3).setCellValue(err.tipo);
                r.createCell(4).setCellValue(err.linea);
            }

            // ── Hoja 3: Contador ──────────────────────────────────────────────
            // Estructura:
            // Fila 0: categorías principales
            // Fila 1: sub-categorías
            // Fila 2: valores
            Sheet hojaContador = wb.createSheet("Contador");

            // Fila 0 — categorías
            Row cat = hojaContador.createRow(0);
            cat.createCell(0).setCellValue("Errores");
            cat.createCell(1).setCellValue("identificadores");
            // cols 2-10 vacías (span de identificadores)
            cat.createCell(11).setCellValue("palabras reservada");
            cat.createCell(12).setCellValue("Constantes");
            // cols 13-20 vacías (span de Constantes)
            cat.createCell(21).setCellValue("operadores de postfix");
            cat.createCell(22).setCellValue("Operadores lógicos binarios");
            cat.createCell(23).setCellValue("Operadores de control");
            cat.createCell(24).setCellValue("Operadores matemáticos");
            cat.createCell(25).setCellValue("Operador exponente");
            cat.createCell(26).setCellValue("Operadores de turno");
            cat.createCell(27).setCellValue("Operadores relacionales");
            cat.createCell(28).setCellValue("Operadores sin igualdad de conversión de tipo");
            cat.createCell(29).setCellValue("Operadores lógicos");
            cat.createCell(30).setCellValue("Operador ternario");
            cat.createCell(31).setCellValue("Operadores de Asignación");
            cat.createCell(32).setCellValue("Operadores de agrupamiento");

            // Fila 1 — sub-categorías
            Row sub = hojaContador.createRow(1);
            // col 0 vacía (Errores no tiene sub-cat)
            sub.createCell(1).setCellValue("cadena");
            sub.createCell(2).setCellValue("Numérica  Binario");
            sub.createCell(3).setCellValue("Numérica  Decimal");
            sub.createCell(4).setCellValue("Numérica  Octal");
            sub.createCell(5).setCellValue("Numérica  hexadecimal");
            sub.createCell(6).setCellValue("Real");
            sub.createCell(7).setCellValue("Exponencial");
            sub.createCell(8).setCellValue("Booleanas");
            sub.createCell(9).setCellValue("Registro");
            sub.createCell(10).setCellValue("comentarios");
            // col 11 vacía (palabras reservada no tiene sub-cat)
            sub.createCell(12).setCellValue("cadena");
            sub.createCell(13).setCellValue("Numérica  Binario");
            sub.createCell(14).setCellValue("Numérica  Decimal");
            sub.createCell(15).setCellValue("Numérica  Octal");
            sub.createCell(16).setCellValue("Numérica  hexadecimal");
            sub.createCell(17).setCellValue("Real");
            sub.createCell(18).setCellValue("Exponencial");
            sub.createCell(19).setCellValue("Booleanas");
            sub.createCell(20).setCellValue("nula");
            // cols 21-32 vacías (operadores no tienen sub-cat)

            // Fila 2 — valores
            Row vals = hojaContador.createRow(2);
            vals.createCell(0).setCellValue(analizador.getCntErrores());
            vals.createCell(1).setCellValue(analizador.getCntIdCadena());       // id @
            vals.createCell(2).setCellValue(analizador.getCntIdBin());          // id #B
            vals.createCell(3).setCellValue(analizador.getCntIdDec());          // id #D
            vals.createCell(4).setCellValue(analizador.getCntIdOct());          // id #O
            vals.createCell(5).setCellValue(analizador.getCntIdHex());          // id #X
            vals.createCell(6).setCellValue(analizador.getCntIdReal());         // id $
            vals.createCell(7).setCellValue(analizador.getCntIdExp());          // id ¿
            vals.createCell(8).setCellValue(analizador.getCntIdBool());         // id ¡
            vals.createCell(9).setCellValue(analizador.getCntIdReg());          // id Registro
            vals.createCell(10).setCellValue(analizador.getCntComentarios());
            vals.createCell(11).setCellValue(analizador.getCntPalabraReservada());
            vals.createCell(12).setCellValue(analizador.getCntCadena());
            vals.createCell(13).setCellValue(analizador.getCntNumericaBin());
            vals.createCell(14).setCellValue(analizador.getCntNumericaDec());
            vals.createCell(15).setCellValue(analizador.getCntNumericaOct());
            vals.createCell(16).setCellValue(analizador.getCntNumericaHex());
            vals.createCell(17).setCellValue(analizador.getCntReal());
            vals.createCell(18).setCellValue(analizador.getCntExponencial());
            vals.createCell(19).setCellValue(analizador.getCntBooleana());
            vals.createCell(20).setCellValue(analizador.getCntNula());
            vals.createCell(21).setCellValue(analizador.getCntOpPostfix());
            vals.createCell(22).setCellValue(analizador.getCntOpLogicoBin());
            vals.createCell(23).setCellValue(analizador.getCntOpControl());
            vals.createCell(24).setCellValue(analizador.getCntOpMatematico());
            vals.createCell(25).setCellValue(analizador.getCntOpExponente());
            vals.createCell(26).setCellValue(analizador.getCntOpTurno());
            vals.createCell(27).setCellValue(analizador.getCntOpRelacional());
            vals.createCell(28).setCellValue(analizador.getCntOpSinIgualdad());
            vals.createCell(29).setCellValue(analizador.getCntOpLogico());
            vals.createCell(30).setCellValue(analizador.getCntOpTernario());
            vals.createCell(31).setCellValue(analizador.getCntOpAsignacion());
            vals.createCell(32).setCellValue(analizador.getCntAgrupamiento());

            // ── Hoja 4: Sintaxis ──────────────────────────────────────────────
            String[] columnas = {
                "Errores", "PROGRAMA", "LISTA DE PARAMETROS", "EXP PAS",
                "CONSTANTE S/SIGNO", "CONST NUMÉRICA", "OR", "AND",
                "DECLARACION CONSTANTES", "FACTOR", "ELEVACION",
                "TERMINO PASCAL", "Simple Exp Pascal", "STATU",
                "Funcion", "ASIG", "ARR"
            };
            String[] ntKeys = {
                null,
                "Programa", "LISTA_DE_PARAMETROS", "EXP_PAS", "CONSTANTE_S/SIGNO",
                "CONST_NUMERICA", "OR", "AND", "DECLARACION_CONSTANTES",
                "FACTOR", "ELEVACION", "TERMINO_PASCAL", "SIMPLE_EXP_PASCAL",
                "STATU", "FUNCION", "ASIG", "ARR"
            };

            Sheet hojaSint = wb.createSheet("Sintaxis");
            Row encSint = hojaSint.createRow(0);
            Row valsSint = hojaSint.createRow(1);
            for (int i = 0; i < columnas.length; i++) {
                encSint.createCell(i).setCellValue(columnas[i]);
                int val;
                if (ntKeys[i] == null) {
                    val = analizadorSint.getErrores().size();
                } else {
                    val = analizadorSint.getContadorNT(ntKeys[i]);
                    // PROGRAMA: sumar "Programa" (símbolo inicial) + "PROGRAMA" (cuerpos de def)
                    if (ntKeys[i].equals("Programa")) {
                        val += analizadorSint.getContadorNT("PROGRAMA");
                    }
                }
                valsSint.createCell(i).setCellValue(val);
            }

            // ── Hoja 5: Ámbito ────────────────────────────────────────────────
            Sheet hojaAmbito = wb.createSheet("Ámbito");
            Row encAmb = hojaAmbito.createRow(0);
            String[] colsAmb = {
                "Ambito", "Bin", "Dec", "Oct", "Hex", "Real", "exp", "Cadena", "Boolean", "Errores", "total"
            };
            for (int i = 0; i < colsAmb.length; i++) {
                encAmb.createCell(i).setCellValue(colsAmb[i]);
            }

            List<Simbolo> simbolos = analizadorSint.getListaSimbolos();
            Map<Integer, Integer> errsPorAmb = analizadorSint.getErroresPorAmbito();
            int numAmbitos = Math.max(1, analizadorSint.getContadorAmbitos());

            int totBin = 0, totDec = 0, totOct = 0, totHex = 0, totReal = 0, totExp = 0;
            int totCadena = 0, totBool = 0, totErrores = 0, totGlobal = 0;

            int filaAmbIdx = 1;
            for (int amb = 0; amb < numAmbitos; amb++) {
                int cBin = 0, cDec = 0, cOct = 0, cHex = 0, cReal = 0, cExp = 0;
                int cCadena = 0, cBool = 0;

                for (Simbolo s : simbolos) {
                    if (s.getAmbito() == amb) {
                        String t = s.getTipo().toLowerCase();
                        if (t.startsWith("bin")) cBin++;
                        else if (t.equals("int") || t.startsWith("dec")) cDec++;
                        else if (t.startsWith("oct")) cOct++;
                        else if (t.startsWith("hex")) cHex++;
                        else if (t.equals("real")) cReal++;
                        else if (t.startsWith("exp")) cExp++;
                        else if (t.equals("str") || t.startsWith("cadena")) cCadena++;
                        else if (t.startsWith("bool")) cBool++;
                    }
                }

                int cErrores = errsPorAmb.getOrDefault(amb, 0);
                int cTotal = cBin + cDec + cOct + cHex + cReal + cExp + cCadena + cBool;

                totBin     += cBin;
                totDec     += cDec;
                totOct     += cOct;
                totHex     += cHex;
                totReal    += cReal;
                totExp     += cExp;
                totCadena  += cCadena;
                totBool    += cBool;
                totErrores += cErrores;
                totGlobal  += cTotal;

                Row rAmb = hojaAmbito.createRow(filaAmbIdx++);
                rAmb.createCell(0).setCellValue(amb);
                rAmb.createCell(1).setCellValue(cBin);
                rAmb.createCell(2).setCellValue(cDec);
                rAmb.createCell(3).setCellValue(cOct);
                rAmb.createCell(4).setCellValue(cHex);
                rAmb.createCell(5).setCellValue(cReal);
                rAmb.createCell(6).setCellValue(cExp);
                rAmb.createCell(7).setCellValue(cCadena);
                rAmb.createCell(8).setCellValue(cBool);
                rAmb.createCell(9).setCellValue(cErrores);
                rAmb.createCell(10).setCellValue(cTotal);
            }

            // Fila Total
            Row rTotal = hojaAmbito.createRow(filaAmbIdx);
            rTotal.createCell(0).setCellValue("Total");
            rTotal.createCell(1).setCellValue(totBin);
            rTotal.createCell(2).setCellValue(totDec);
            rTotal.createCell(3).setCellValue(totOct);
            rTotal.createCell(4).setCellValue(totHex);
            rTotal.createCell(5).setCellValue(totReal);
            rTotal.createCell(6).setCellValue(totExp);
            rTotal.createCell(7).setCellValue(totCadena);
            rTotal.createCell(8).setCellValue(totBool);
            rTotal.createCell(9).setCellValue(totErrores);
            rTotal.createCell(10).setCellValue(totGlobal);

            // ── Hoja 6: Tabla de Simbolos ─────────────────────────────────────
            Sheet hojaSimbolos = wb.createSheet("Tabla de Simbolos");
            Row encSim = hojaSimbolos.createRow(0);
            String[] colsSim = {"id", "tipo", "Clase", "amb", "Tarr", "DimArr", "NoPar", "TParr"};
            for (int i = 0; i < colsSim.length; i++) {
                encSim.createCell(i).setCellValue(colsSim[i]);
            }

            int filaSimIdx = 1;
            for (Simbolo s : simbolos) {
                Row rSim = hojaSimbolos.createRow(filaSimIdx++);
                rSim.createCell(0).setCellValue(s.getId());
                String tipoExp = s.getTipo() != null ? s.getTipo().toLowerCase() : "";
                switch (tipoExp) {
                    case "decimal":     tipoExp = "dec"; break;
                    case "binario":     tipoExp = "bin"; break;
                    case "octal":       tipoExp = "oct"; break;
                    case "hexadecimal": tipoExp = "hex"; break;
                    case "booleano":
                    case "boolean":     tipoExp = "bool"; break;
                    case "exponencial": tipoExp = "exp"; break;
                    case "void":        tipoExp = "reg"; break;
                    default:            tipoExp = s.getTipo(); break;
                }
                String claseExp = "proc".equalsIgnoreCase(s.getClase()) ? "prod" : s.getClase();
                rSim.createCell(1).setCellValue(tipoExp);
                rSim.createCell(2).setCellValue(claseExp);
                rSim.createCell(3).setCellValue(s.getAmbito());

                // Tarr: lista de dimensiones o "-"
                String tarr = s.getTarr();
                if (tarr != null && !tarr.isEmpty() && !"-".equals(tarr)) {
                    rSim.createCell(4).setCellValue(tarr);
                } else {
                    rSim.createCell(4).setCellValue("-");
                }

                // DimArr: numérico si > 0, sino "-"
                double dim = 0;
                try {
                    String dStr = s.getDimArr();
                    if (dStr != null && !"-".equals(dStr) && !dStr.isEmpty()) {
                        dim = Double.parseDouble(dStr);
                    }
                } catch (Exception ignored) {}
                if (dim > 0) {
                    rSim.createCell(5).setCellValue((int) dim);
                } else {
                    rSim.createCell(5).setCellValue("-");
                }

                // NoPar: numérico si > 0, sino "-"
                double noPar = 0;
                try {
                    String nStr = s.getNoPar();
                    if (nStr != null && !"-".equals(nStr) && !nStr.isEmpty()) {
                        noPar = Double.parseDouble(nStr);
                    }
                } catch (Exception ignored) {}
                if (noPar > 0) {
                    rSim.createCell(6).setCellValue((int) noPar);
                } else {
                    rSim.createCell(6).setCellValue("-");
                }

                // TParr: nombre de función o ID numérico correlativo o "-"
                String tparr = s.getTParr();
                if (tparr != null && !tparr.isEmpty() && !"-".equals(tparr) && !"0".equals(tparr)) {
                    rSim.createCell(7).setCellValue(tparr);
                } else {
                    rSim.createCell(7).setCellValue("-");
                }
            }

            // ── Hoja 7: Semantica 1 (Plantilla BASE 2026.xls) ────────────────
            Sheet hojaSemantica1 = wb.createSheet("Semantica 1");
            Row encSem1 = hojaSemantica1.createRow(0);
            String[] colsSem1 = {
                "Linea", "TBin", "TDec", "TOct", "THex", "TReal", "Texp", "TCadena", "TBoolean", "TVariant", "Asignaciones", "Errores"
            };
            for (int i = 0; i < colsSem1.length; i++) {
                encSem1.createCell(i).setCellValue(colsSem1[i]);
            }

            int filaSem1Idx = 1;
            int s1TotBin = 0, s1TotDec = 0, s1TotOct = 0, s1TotHex = 0, s1TotReal = 0;
            int s1TotExp = 0, s1TotCad = 0, s1TotBool = 0, s1TotVar = 0, s1TotAsig = 0, s1TotErr = 0;

            for (ValidadorSemantico1.FilaSemantica1 f : resSem.getFilas()) {
                Row r = hojaSemantica1.createRow(filaSem1Idx++);
                r.createCell(0).setCellValue(f.getLinea());
                r.createCell(1).setCellValue(f.getTBin());
                r.createCell(2).setCellValue(f.getTDec());
                r.createCell(3).setCellValue(f.getTOct());
                r.createCell(4).setCellValue(f.getTHex());
                r.createCell(5).setCellValue(f.getTReal());
                r.createCell(6).setCellValue(f.getTExp());
                r.createCell(7).setCellValue(f.getTCadena());
                r.createCell(8).setCellValue(f.getTBoolean());
                r.createCell(9).setCellValue(f.getTVariant());
                r.createCell(10).setCellValue(f.getAsignacionFinal());
                r.createCell(11).setCellValue(f.getErrores());

                s1TotBin  += f.getTBin();
                s1TotDec  += f.getTDec();
                s1TotOct  += f.getTOct();
                s1TotHex  += f.getTHex();
                s1TotReal += f.getTReal();
                s1TotExp  += f.getTExp();
                s1TotCad  += f.getTCadena();
                s1TotBool += f.getTBoolean();
                s1TotVar  += f.getTVariant();
                s1TotAsig += (f.getAsignacionFinal() != null && !f.getAsignacionFinal().isEmpty() ? 1 : 0);
                s1TotErr  += f.getErrores();
            }

            // Fila Totales (formato exacto BASE 2026.xls / Brandon)
            Row rTotales = hojaSemantica1.createRow(filaSem1Idx);
            rTotales.createCell(0).setCellValue("Totales");
            rTotales.createCell(1).setCellValue(s1TotBin);
            rTotales.createCell(2).setCellValue(s1TotDec);
            rTotales.createCell(3).setCellValue(s1TotOct);
            rTotales.createCell(4).setCellValue(s1TotHex);
            rTotales.createCell(5).setCellValue(s1TotReal);
            rTotales.createCell(6).setCellValue(s1TotExp);
            rTotales.createCell(7).setCellValue(s1TotCad);
            rTotales.createCell(8).setCellValue(s1TotBool);
            rTotales.createCell(9).setCellValue(s1TotVar);
            rTotales.createCell(10).setCellValue(s1TotAsig);
            rTotales.createCell(11).setCellValue(s1TotErr);

            // ── Hoja 8: Semantica 2-Base ──────────────────────────────────────────
            if (listaSem2 == null) {
                listaSem2 = ValidadorSemantico2.procesarAvance1(
                    tokens,
                    analizadorSint.getListaSimbolos(),
                    analizadorSint.getRegistrosAmbitos(),
                    resSem
                );
            }

            Sheet hojaSem2Base = wb.createSheet("Semantica 2-Base");
            Row encSem2Base = hojaSem2Base.createRow(0);
            encSem2Base.createCell(0).setCellValue("Regla");
            encSem2Base.createCell(1).setCellValue("Función");
            encSem2Base.createCell(2).setCellValue("Tope Pila");
            encSem2Base.createCell(3).setCellValue("Valor Real");
            encSem2Base.createCell(4).setCellValue("Linea");
            encSem2Base.createCell(5).setCellValue("Edo");
            encSem2Base.createCell(6).setCellValue("Ambito");

            Map<Integer, int[]> conteoReglas = new LinkedHashMap<>();
            // Catalogo oficial de reglas Semantica 2 (1010 - 1160)
            int[] catalogoReglas = {
                1010, 1011, 1012, 1013, 1020, 1021, 1022, 1030, 1040, 1050,
                1060, 1061, 1070, 1080, 1081, 1082, 1083, 1084, 1090, 1100,
                1110, 1120, 1130, 1131, 1140, 1150, 1160
            };
            for (int r : catalogoReglas) {
                conteoReglas.put(r, new int[]{0, 0, 0}); // [aparecen, aceptadas, errores]
            }

            if (listaSem2 != null) {
                int fIdx = 1;
                for (RegistroSemantica2 reg : listaSem2) {
                    Row rBase = hojaSem2Base.createRow(fIdx++);
                    rBase.createCell(0).setCellValue(reg.getCve());
                    rBase.createCell(1).setCellValue(reg.getFuncion());
                    String topePila = (reg.getTopePilaPersonalizado() != null && !reg.getTopePilaPersonalizado().isEmpty())
                            ? reg.getTopePilaPersonalizado()
                            : ((reg.getCve() >= 2001 && reg.getCve() <= 2018) ? reg.getTopePila() : obtenerTopePilaBrandon(reg));
                    rBase.createCell(2).setCellValue(topePila);
                    rBase.createCell(3).setCellValue(reg.getLexema());
                    rBase.createCell(4).setCellValue(reg.getLinea());
                    rBase.createCell(5).setCellValue(reg.getEstadoEdo());
                    rBase.createCell(6).setCellValue(reg.getAmbito());

                    int[] cnt = conteoReglas.get(reg.getCve());
                    if (cnt == null) {
                        cnt = new int[]{0, 0, 0};
                        conteoReglas.put(reg.getCve(), cnt);
                    }
                    cnt[0]++; // Aparecen
                    if (reg.esError()) {
                        cnt[2]++; // Errores
                    } else {
                        cnt[1]++; // Aceptada
                    }
                }
            }

            // ── Hoja 9: Semantica 2-Total ─────────────────────────────────────────
            Sheet hojaSem2Total = wb.createSheet("Semantica 2-Total");
            Row encSem2Total = hojaSem2Total.createRow(0);
            encSem2Total.createCell(0).setCellValue("Reglas");
            encSem2Total.createCell(1).setCellValue("Aparecen");
            encSem2Total.createCell(2).setCellValue("Aceptada");
            encSem2Total.createCell(3).setCellValue("Errores");

            int filaTotalIdx = 1;
            for (int cveRegla : catalogoReglas) {
                Row rTot = hojaSem2Total.createRow(filaTotalIdx++);
                rTot.createCell(0).setCellValue(cveRegla);

                int[] cnt = conteoReglas.get(cveRegla);
                int numAparecen = (cnt != null) ? cnt[0] : 0;
                int numAceptadas = (cnt != null) ? cnt[1] : 0;
                int numErrores = (cnt != null) ? cnt[2] : 0;

                rTot.createCell(1).setCellValue(numAparecen);
                rTot.createCell(2).setCellValue(numAceptadas);
                rTot.createCell(3).setCellValue(numErrores);
            }

            // ── Hoja 10: Semantica 3-Total (Contadores de Funciones, sin columna Uso) ──
            Sheet hojaSem3Total = wb.createSheet("Semantica 3-Total");
            Row encSem3Total = hojaSem3Total.createRow(0);
            encSem3Total.createCell(0).setCellValue("Función");
            encSem3Total.createCell(1).setCellValue("Entradas");
            encSem3Total.createCell(2).setCellValue("Salida");
            encSem3Total.createCell(3).setCellValue("Aceptados");
            encSem3Total.createCell(4).setCellValue("Errores");

            // Catálogo oficial de funciones y parámetros (42 filas, orden alfabético)
            String[] catalogoFunciones = {
                "CLEAR",
                "chr", "chr_p1",
                "concat", "concat_p1", "concat_p2",
                "copy", "copy_p1", "copy_p2",
                "cos", "cos_p1",
                "dec", "dec_p1",
                "inc", "inc_p1",
                "pow", "pow_p1", "pow_p2",
                "pred", "pred_p1",
                "sin", "sin_p1",
                "sqr", "sqr_p1",
                "sqrt", "sqrt_p1",
                "sqrtv", "sqrtv_p1", "sqrtv_p2",
                "str", "str_p1", "str_p2",
                "strlen", "strlen_p1",
                "succ", "succ_p1",
                "tan", "tan_p1",
                "val", "val_p1", "val_p2", "val_p3"
            };

            Map<String, int[]> statsFunc = new LinkedHashMap<>();
            for (String fName : catalogoFunciones) {
                statsFunc.put(fName.toLowerCase(), new int[]{0, 0, 0, 0}); // [entradas, salida, aceptados, errores]
            }

            if (listaSem2 != null) {
                for (RegistroSemantica2 reg : listaSem2) {
                    if (reg.getCve() >= 2001 && reg.getCve() <= 2018) {
                        String fKey = reg.getFuncion().toLowerCase();
                        int[] st = statsFunc.get(fKey);
                        if (st == null) {
                            st = new int[]{0, 0, 0, 0};
                            statsFunc.put(fKey, st);
                        }
                        if (reg.getCve() <= 2010 && !fKey.equals("clear")) {
                            st[0]++; // Entrada
                            if (reg.esError()) {
                                st[3]++; // Errores
                            } else {
                                st[2]++; // Aceptados
                            }
                        } else if (reg.getCve() >= 2011) {
                            st[1]++; // Salida
                            st[2]++; // Salida siempre aceptada
                        }
                    }
                }
            }

            int filaSem3Idx = 1;
            for (String fName : catalogoFunciones) {
                Row rF = hojaSem3Total.createRow(filaSem3Idx++);
                rF.createCell(0).setCellValue(fName);
                int[] st = statsFunc.get(fName.toLowerCase());
                rF.createCell(1).setCellValue(st != null ? st[0] : 0);
                rF.createCell(2).setCellValue(st != null ? st[1] : 0);
                rF.createCell(3).setCellValue(st != null ? st[2] : 0);
                rF.createCell(4).setCellValue(st != null ? st[3] : 0);
            }

            // ── Hoja 11: Cont-CI & Hoja 12: Cuadruplo (Solo si hay 0 errores) ──
            if (todosLosErrores.isEmpty()) {
                GeneradorCuadruplos.ResultadoCuadruplos resCuad = GeneradorCuadruplos.generar(
                    tokens, analizadorSint.getListaSimbolos(), analizadorSint.getRegistrosAmbitos()
                );

                // Hoja Cont-CI
                Sheet hojaContCI = wb.createSheet("Cont-CI");

                // Estilos visuales para Cont-CI (según plantilla de evidencia)
                Font fuenteCI = wb.createFont();
                fuenteCI.setFontName("Calibri");
                fuenteCI.setFontHeightInPoints((short) 11);

                Font fuenteCINegrita = wb.createFont();
                fuenteCINegrita.setFontName("Calibri");
                fuenteCINegrita.setFontHeightInPoints((short) 11);
                fuenteCINegrita.setBold(true);

                XSSFCellStyle stSupTemp = crearEstiloCI(wb, fuenteCI, new byte[]{(byte) 255, (byte) 255, (byte) 0}, false);
                XSSFCellStyle stSupAcc  = crearEstiloCI(wb, fuenteCI, new byte[]{(byte) 255, (byte) 192, (byte) 0}, false);
                XSSFCellStyle stSupEtiq = crearEstiloCI(wb, fuenteCI, new byte[]{(byte) 146, (byte) 208, (byte) 80}, false);

                XSSFCellStyle stHdrAmb  = crearEstiloCI(wb, fuenteCI, new byte[]{(byte) 189, (byte) 215, (byte) 238}, true);
                XSSFCellStyle stHdrTemp = crearEstiloCI(wb, fuenteCI, new byte[]{(byte) 255, (byte) 242, (byte) 204}, true);
                XSSFCellStyle stHdrAcc  = crearEstiloCI(wb, fuenteCI, new byte[]{(byte) 248, (byte) 203, (byte) 173}, true);
                XSSFCellStyle stHdrEtiq = crearEstiloCI(wb, fuenteCI, new byte[]{(byte) 169, (byte) 208, (byte) 142}, true);

                XSSFCellStyle stDatoCI  = crearEstiloCI(wb, fuenteCI, null, true);
                XSSFCellStyle stTotCI   = crearEstiloCI(wb, fuenteCINegrita, null, true);

                Row rSup = hojaContCI.createRow(0);
                for (int c = 1; c <= 8; c++) {
                    Cell cell = rSup.createCell(c);
                    cell.setCellStyle(stSupTemp);
                }
                for (int c = 9; c <= 17; c++) {
                    Cell cell = rSup.createCell(c);
                    cell.setCellStyle(stSupAcc);
                }
                for (int c = 18; c <= 24; c++) {
                    Cell cell = rSup.createCell(c);
                    cell.setCellStyle(stSupEtiq);
                }
                rSup.getCell(1).setCellValue("Temporales");
                rSup.getCell(9).setCellValue("Acciones");
                rSup.getCell(18).setCellValue("Etiquetas");
                try {
                    hojaContCI.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 1, 8));
                    hojaContCI.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 9, 17));
                    hojaContCI.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 18, 24));
                } catch (Exception ignored) {}

                Row rEncCI = hojaContCI.createRow(1);
                String[] cabecerasCI = {
                    "Ambitos", "TBin", "TDec", "TOct", "THex", "TReal", "Texp", "TCadena", "TBoolean",
                    "Arr", "call", "=", "Op-Rel", "Ope-Log", "Oper-Arit", "op-turno", "JF", "JMP",
                    "if-E", "For-E", "do-E", "Whi-E", "Switch-E", "DEF", "main"
                };
                for (int c = 0; c < cabecerasCI.length; c++) {
                    Cell cell = rEncCI.createCell(c);
                    cell.setCellValue(cabecerasCI[c]);
                    if (c == 0) cell.setCellStyle(stHdrAmb);
                    else if (c <= 8) cell.setCellStyle(stHdrTemp);
                    else if (c <= 17) cell.setCellStyle(stHdrAcc);
                    else cell.setCellStyle(stHdrEtiq);
                    hojaContCI.setColumnWidth(c, Math.max(9, cabecerasCI[c].length() + 3) * 256);
                }

                int filaCI = 2;
                for (Map.Entry<Integer, ConteoAmbitoCI> entry : resCuad.getConteosPorAmbito().entrySet()) {
                    Row rAmb = hojaContCI.createRow(filaCI++);
                    Cell cAmb = rAmb.createCell(0);
                    cAmb.setCellValue(entry.getKey());
                    cAmb.setCellStyle(stDatoCI);
                    int[] valsCI = entry.getValue().toArray();
                    for (int c = 0; c < valsCI.length; c++) {
                        Cell cell = rAmb.createCell(c + 1);
                        cell.setCellValue(valsCI[c]);
                        cell.setCellStyle(stDatoCI);
                    }
                }

                // Fila de totales
                Row rTot = hojaContCI.createRow(filaCI++);
                Cell cTot = rTot.createCell(0);
                cTot.setCellValue("totales");
                cTot.setCellStyle(stTotCI);
                int[] valsTot = resCuad.getTotal().toArray();
                for (int c = 0; c < valsTot.length; c++) {
                    Cell cell = rTot.createCell(c + 1);
                    cell.setCellValue(valsTot[c]);
                    cell.setCellStyle(stTotCI);
                }

                // Hoja Cuadruplo
                Sheet hojaCuad = wb.createSheet("Cuadruplo");
                Row rEncCuad = hojaCuad.createRow(0);
                rEncCuad.createCell(0).setCellValue("Etiqueta");
                rEncCuad.createCell(1).setCellValue("Acción");
                rEncCuad.createCell(2).setCellValue("Val1");
                rEncCuad.createCell(3).setCellValue("Val2");
                rEncCuad.createCell(4).setCellValue("Result");

                int filaCuad = 1;
                for (Cuadruplo q : resCuad.getCuadruplos()) {
                    Row rq = hojaCuad.createRow(filaCuad++);
                    rq.createCell(0).setCellValue(q.getEtiqueta());
                    rq.createCell(1).setCellValue(q.getAccion());
                    rq.createCell(2).setCellValue(q.getVal1());
                    rq.createCell(3).setCellValue(q.getVal2());
                    rq.createCell(4).setCellValue(q.getResult());
                }
            }

            try (FileOutputStream fos = new FileOutputStream(rutaSalida)) {
                wb.write(fos);
            }
        }
    }

    public static int traducirErrorSem2A500(int cve) {
        switch (cve) {
            case 1010:
            case 1011:
            case 1012:
            case 1013:
                return 550; // Condicion no booleana
            case 1020:
            case 1021:
            case 1022:
                return 551; // Asignacion incompatible
            case 1030:
                return 552; // Dimensiones de arreglo
            case 1040:
                return 553; // Indice de arreglo no entero
            case 1050:
                return 554; // Indice de arreglo fuera de rango
            case 1060:
                return 555; // Switch no entero/cadena
            case 1061:
                return 556; // Case incompatible
            case 1070:
                return 557; // Operador unario no numerico
            case 1080:
            case 1081:
            case 1082:
            case 1083:
            case 1084:
                return 558; // For componentes invalidos
            case 1090:
                return 559; // Destino no asignable
            case 1100:
                return 560; // Variable no declarada
            case 1140:
                return 561; // Procedimiento con retorno
            case 1131:
                return 562; // Tipo de retorno incompatible
            case 1130:
                return 563; // Funcion sin retorno
            case 1150:
            case 1151:
            case 1152:
                return 564; // Cantidad de argumentos incorrecta
            case 1160:
            case 1161:
                return 565; // Tipo de argumentos incorrecto
            case 1110:
                return 566; // Identificador no es procedimiento
            case 1120:
                return 567; // Identificador no es funcion
            default:
                return cve;
        }
    }

    public static String obtenerTopePilaBrandon(RegistroSemantica2 reg) {
        if (reg == null) return "";
        int cve = reg.getCve();
        switch (cve) {
            case 1110:
                return "proc";
            case 1120:
                return "func";
            case 1130:
                return "return";
            case 1131: {
                // Brandon pone el tipo esperado de la funcion: Dec, Cadena, Real, Booleana
                String sit = reg.getSituacion();
                if (sit != null) {
                    if (sit.contains("Dec") || sit.contains("entero") || sit.contains("Int")) return "Dec";
                    if (sit.contains("Cadena") || sit.contains("str")) return "Cadena";
                    if (sit.contains("Real") || sit.contains("Float")) return "Real";
                    if (sit.contains("Bool") || sit.contains("lógico")) return "Booleana";
                    if (sit.contains("Bin")) return "Bin";
                    if (sit.contains("Oct")) return "Oct";
                    if (sit.contains("Hex")) return "Hex";
                }
                return "return";
            }
            case 1140:
                return "}";
            case 1010:
            case 1011:
            case 1012:
            case 1013:
                return "bool";
            case 1020:
            case 1021:
            case 1022: {
                // Tipo receptor deducible o tipo base
                String sit = reg.getSituacion();
                if (sit != null) {
                    if (sit.contains("Dec") || sit.contains("entero")) return "Dec";
                    if (sit.contains("Cadena") || sit.contains("str")) return "Cadena";
                    if (sit.contains("Real")) return "Real";
                    if (sit.contains("Bool")) return "Booleana";
                }
                return "=";
            }
            case 1030:
                return "arr";
            case 1040:
                return "[";
            case 1050:
                return "rango";
            case 1060:
                return "switch";
            case 1061:
                return "case";
            case 1070:
                return "unario";
            case 1080:
            case 1081:
            case 1082:
            case 1083:
            case 1084:
                return "for";
            case 1090:
                return "id";
            case 1100:
                return "id";
            case 1150:
            case 1151:
            case 1152:
                return "args";
            case 1160:
            case 1161:
                return "tipo";
            default:
                return reg.getTopePila();
        }
    }

    private static XSSFCellStyle crearEstiloCI(Workbook wb, Font fuente, byte[] rgbFondo, boolean conBordes) {
        XSSFCellStyle st = (XSSFCellStyle) wb.createCellStyle();
        st.setFont(fuente);
        st.setAlignment(HorizontalAlignment.CENTER);
        st.setVerticalAlignment(VerticalAlignment.CENTER);
        if (rgbFondo != null) {
            st.setFillForegroundColor(new XSSFColor(rgbFondo, null));
            st.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        if (conBordes) {
            st.setBorderTop(BorderStyle.THIN);
            st.setBorderBottom(BorderStyle.THIN);
            st.setBorderLeft(BorderStyle.THIN);
            st.setBorderRight(BorderStyle.THIN);
        }
        return st;
    }

    private static class FilaErrorExcel {
        final Object codigo;
        final String descripcion;
        final String lexema;
        final String tipo;
        final int linea;

        FilaErrorExcel(Object codigo, String descripcion, String lexema, String tipo, int linea) {
            this.codigo = codigo;
            this.descripcion = descripcion != null ? descripcion : "";
            this.lexema = lexema != null ? lexema : "";
            this.tipo = tipo != null ? tipo : "";
            this.linea = linea;
        }
    }
}
