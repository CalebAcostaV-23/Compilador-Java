# Compilador Multi-Fase en Java

Compilador completo (front-end y generación de código intermedio) desarrollado desde cero en **Java 17** con **Maven** e interfaz gráfica en **Java Swing**, orientado al análisis léxico, sintáctico, semántico y generación de cuádruplos.

## Fases implementadas

1. **Análisis Léxico (`AnalizadorLexico`, `MatrizTransicion`, `Token`, `PalabrasReservadas`):**
   Tokenización dirigida por matriz de transición (autómata finito) con detección y reporte de errores léxicos (`ErrorLexico`).
2. **Análisis Sintáctico (`AnalizadorSintactico`, `MatrizSintactica`, `Producciones`):**
   Parser dirigido por tabla sintáctica cargada dinámicamente desde hojas de cálculo Excel (`.xlsx`) mediante **Apache POI**.
3. **Análisis Semántico en 3 fases (`ValidadorSemantico1`, `ValidadorSemantico2`, `ValidadorSemantico3`):**
   - Construcción y consulta de tabla de símbolos (`Simbolo`).
   - Control de ámbitos y zonas (`RegistroAmbito`, `RegistroZona`).
   - Validación de tipos, declaración de funciones/subprogramas y verificación de parámetros.
4. **Generación de Código Intermedio (`GeneradorPrefijo`, `GeneradorOperaciones`, `GeneradorCuadruplos`, `Cuadruplo`):**
   Conversión de expresiones a notación prefija y generación estructurada de **cuádruplos**.
5. **Interfaz gráfica y exportación (`VentanaPrincipal`, `ExportadorExcel`):**
   GUI en **Java Swing** para ejecutar el análisis paso a paso y exportar tablas de resultados y errores a Excel (`.xlsx`).

## Stack tecnológico

- **Lenguaje:** Java 17
- **Build & Dependencias:** Apache Maven (`maven-compiler-plugin`, `maven-shade-plugin`, `exec-maven-plugin`)
- **Interfaz gráfica:** Java Swing
- **Librerías:** Apache POI (lectura de matrices y exportación `.xlsx`), Log4j

## Cómo compilar y ejecutar

Requisitos: **JDK 17+** y **Maven**.

```bash
# Compilar y ejecutar directamente
mvn exec:java

# O generar el JAR ejecutable con dependencias embebidas
mvn clean package
java -jar target/compilador-1.0.0.jar
```

## Autor

**Josué Caleb Acosta Velarde** — Ingeniería en Sistemas Computacionales, Instituto Tecnológico Superior de Cajeme (ITESCA).
