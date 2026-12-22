import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import javax.swing.event.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

public class VentanaPrincipal extends JFrame {

    private static final Color BG_DARK      = new Color(8, 8, 10);
    private static final Color BG_PANEL     = new Color(15, 15, 18);
    private static final Color BG_EDITOR    = new Color(0, 0, 0);       
    private static final Color BG_TABLE     = new Color(6, 6, 8);       
    private static final Color BG_HEADER    = new Color(20, 20, 24);
    private static final Color ACCENT       = new Color(50, 215, 120);  
    private static final Color ACCENT_DARK  = new Color(25, 135, 75);
    private static final Color TEXT_MAIN    = new Color(255, 255, 255); 
    private static final Color TEXT_DIM     = new Color(165, 175, 190); 
    private static final Color BORDER_COLOR = new Color(38, 42, 50);
    private static final Color ROW_SELECT   = new Color(30, 80, 140);
    private static final Color ROW_ALT      = new Color(14, 14, 18);
    private static final Color ERROR_COLOR  = new Color(255, 85, 85);

    private JTextArea editorArea;
    private JLabel statusBar;
    private JTable tablaTokens;
    private JTable tablaErrores;
    private JTable tablaContadoresSint;
    private JTable tablaContadores;
    private DefaultTableModel modeloTokens;
    private DefaultTableModel modeloErrores;
    private DefaultTableModel modeloContadoresSint;
    private DefaultTableModel modeloContadores;
    private DefaultTableModel modeloAmbito;
    private DefaultTableModel modeloSimbolos;
    private JTable tablaAmbito;
    private JTable tablaSimbolos;
    private DefaultTableModel modeloSemantica1;
    private JTable tablaSemantica1;
    private DefaultTableModel modeloSemantica2;
    private JTable tablaSemantica2;
    private DefaultTableModel modeloSemantica2Total;
    private JTable tablaSemantica2Total;
    private DefaultTableModel modeloSemantica3Total;
    private JTable tablaSemantica3Total;
    private DefaultTableModel modeloContCI;
    private JTable tablaContCI;
    private DefaultTableModel modeloCuadruplo;
    private JTable tablaCuadruplo;
    private List<RegistroSemantica2> listaSem2;
    private JTabbedPane tabbedPane;

    private AnalizadorLexico     analizador;
    private AnalizadorSintactico analizadorSint;

    public VentanaPrincipal(MatrizTransicion matriz, AnalizadorSintactico analizadorSint) {
        this.analizador     = new AnalizadorLexico(matriz);
        this.analizadorSint = analizadorSint;
        configurarVentana();
        construirUI();
    }

    // ── Configuración base ───────────────────────────────────────────────────
    private void configurarVentana() {
        setTitle("Compilador");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1300, 760);
        setMinimumSize(new Dimension(900, 550));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_DARK);
    }

    // ── Construcción de la UI ────────────────────────────────────────────────
    private void construirUI() {
        setLayout(new BorderLayout());
        add(construirTopBar(),   BorderLayout.NORTH);
        add(construirCuerpo(),   BorderLayout.CENTER);
        add(construirStatusBar(),BorderLayout.SOUTH);
    }

    // ── Barra superior ───────────────────────────────────────────────────────
    private JPanel construirTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(BG_PANEL);
        bar.setBorder(new MatteBorder(0, 0, 2, 0, ACCENT_DARK));
        bar.setPreferredSize(new Dimension(0, 52));

        // Título
        JLabel titulo = new JLabel("");
        titulo.setFont(new Font("Consolas", Font.BOLD, 18));
        titulo.setForeground(ACCENT);
        bar.add(titulo, BorderLayout.WEST);

        // Botones
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        botones.setOpaque(false);
        botones.add(crearBoton("Cargar Archivo",   ACCENT_DARK,  e -> cargarArchivo()));
        botones.add(crearBoton("Compilar",  ACCENT,       e -> compilar()));
        botones.add(crearBoton("Exportar Resultados", new Color(60, 100, 170), e -> exportarExcel()));
        bar.add(botones, BorderLayout.EAST);

        return bar;
    }

    // ── Cuerpo principal ─────────────────────────────────────────────────────
    private JSplitPane construirCuerpo() {
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                                          construirPanelEditor(),
                                          construirPanelResultados());
        split.setDividerLocation(480);
        split.setDividerSize(5);
        split.setBackground(BG_DARK);
        split.setBorder(null);
        split.setContinuousLayout(true);
        return split;
    }

    // ── Editor ───────────────────────────────────────────────────────────────
    private JPanel construirPanelEditor() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_DARK);
        panel.setBorder(new EmptyBorder(8, 8, 4, 4));

        // Encabezado del editor
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setBackground(BG_HEADER);
        cabecera.setBorder(new CompoundBorder(
            new MatteBorder(1, 1, 0, 1, BORDER_COLOR),
            new EmptyBorder(4, 10, 4, 10)));

        JLabel lblEditor = new JLabel("Código fuente");
        lblEditor.setForeground(TEXT_DIM);
        lblEditor.setFont(new Font("SansSerif", Font.PLAIN, 12));
        cabecera.add(lblEditor, BorderLayout.WEST);

        // Área de texto
        editorArea = new JTextArea();
        editorArea.setBackground(BG_EDITOR);
        editorArea.setForeground(TEXT_MAIN);
        editorArea.setCaretColor(ACCENT);
        editorArea.setFont(new Font("Consolas", Font.PLAIN, 14));
        editorArea.setMargin(new Insets(8, 8, 8, 8));
        editorArea.setTabSize(4);
        editorArea.setLineWrap(false);
        editorArea.setText("// Escribe o carga tu código aquí\n");

        // Números de línea
        JTextArea numLineas = new JTextArea("1");
        numLineas.setBackground(BG_HEADER);
        numLineas.setForeground(TEXT_DIM);
        numLineas.setFont(new Font("Consolas", Font.PLAIN, 14));
        numLineas.setEditable(false);
        numLineas.setMargin(new Insets(8, 8, 8, 4));

        editorArea.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { syncLineas(numLineas); }
            public void removeUpdate(DocumentEvent e)  { syncLineas(numLineas); }
            public void changedUpdate(DocumentEvent e) { syncLineas(numLineas); }
        });

        JScrollPane scroll = new JScrollPane(editorArea);
        scroll.setRowHeaderView(numLineas);
        scroll.setBorder(new MatteBorder(0, 1, 1, 1, BORDER_COLOR));
        scroll.getViewport().setBackground(BG_EDITOR);
        estilizarScrollBar(scroll);

        panel.add(cabecera, BorderLayout.NORTH);
        panel.add(scroll,   BorderLayout.CENTER);
        return panel;
    }

    private void syncLineas(JTextArea numLineas) {
        int n = editorArea.getLineCount();
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= n; i++) {
            if (i > 1) sb.append('\n');
            sb.append(i);
        }
        numLineas.setText(sb.toString());
    }

    // ── Panel de resultados (tabs) ────────────────────────────────────────────
    private JPanel construirPanelResultados() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_DARK);
        panel.setBorder(new EmptyBorder(8, 4, 4, 8));

        tabbedPane = new JTabbedPane();
        tabbedPane.setBackground(BG_PANEL);
        tabbedPane.setForeground(TEXT_MAIN);
        tabbedPane.setFont(new Font("SansSerif", Font.BOLD, 12));
        tabbedPane.setBorder(new MatteBorder(1, 1, 1, 1, BORDER_COLOR));
        UIManager.put("TabbedPane.selected",            BG_HEADER);
        UIManager.put("TabbedPane.selectedForeground",  TEXT_MAIN);
        UIManager.put("TabbedPane.foreground",          TEXT_DIM);

        // Tab Tokens
        modeloTokens = new DefaultTableModel(new Object[]{"Token", "Lexema", "Línea"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaTokens = crearTabla(modeloTokens, false);
        tabbedPane.addTab("  Tokens  ", iconoColor(ACCENT), envolverTabla(tablaTokens));

        // Tab Errores (léxicos + sintácticos unificados)
        modeloErrores = new DefaultTableModel(
            new Object[]{"Código", "Descripción", "Lexema", "Tipo", "Línea", "Categoría"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaErrores = crearTabla(modeloErrores, true);
        tabbedPane.addTab("  Errores  ", iconoColor(ERROR_COLOR), envolverTabla(tablaErrores));

        // Tab Contadores sintácticos
        modeloContadoresSint = new DefaultTableModel(new Object[]{"Categoría", "Cantidad", "Línea(s)"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaContadoresSint = crearTabla(modeloContadoresSint, false);
        inicializarContadoresSint();
        tabbedPane.addTab("  Contadores Sint.  ", iconoColor(new Color(220, 140, 40)), envolverTabla(tablaContadoresSint));

        // Tab Contadores
        modeloContadores = new DefaultTableModel(new Object[]{"Categoría", "Cantidad"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaContadores = crearTabla(modeloContadores, false);
        inicializarContadores();
        tabbedPane.addTab("  Contadores  ", iconoColor(new Color(120, 160, 220)), envolverTabla(tablaContadores));

        // Tab Ámbito
        modeloAmbito = new DefaultTableModel(
            new Object[]{"Ambito", "Bin", "Dec", "Oct", "Hex", "Real", "exp", "Cadena", "Boolean", "Errores", "total"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaAmbito = crearTabla(modeloAmbito, false);
        tabbedPane.addTab("  Ámbito  ", iconoColor(new Color(175, 100, 230)), envolverTabla(tablaAmbito));

        // Tab Tabla de Símbolos
        modeloSimbolos = new DefaultTableModel(
            new Object[]{"id", "tipo", "Clase", "amb", "Tarr", "DimArr", "NoPar", "TParr"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaSimbolos = crearTabla(modeloSimbolos, false);
        tabbedPane.addTab("  Tabla de Símbolos  ", iconoColor(new Color(60, 200, 200)), envolverTabla(tablaSimbolos));

        // Tab Semántica 1 (Plantilla BASE 2026.xls)
        modeloSemantica1 = new DefaultTableModel(
            new Object[]{"Línea", "TBin", "TDec", "TOct", "THex", "TReal", "TExp", "TCad", "TBool", "TVar", "Asignación Final", "Errores Semánticos"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaSemantica1 = crearTabla(modeloSemantica1, false);
        tabbedPane.addTab("  Semántica 1  ", iconoColor(new Color(40, 180, 120)), envolverTabla(tablaSemantica1));

        // Tab Semántica 2-Base (Con columna Función para Semántica 3)
        modeloSemantica2 = new DefaultTableModel(
            new Object[]{"Regla", "Función", "Tope Pila", "Valor Real", "Linea", "Edo", "Ambito"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaSemantica2 = crearTabla(modeloSemantica2, false);
        tabbedPane.addTab("  Semántica 2-Base  ", iconoColor(new Color(230, 110, 50)), envolverTabla(tablaSemantica2));

        // Tab Semántica 2-Total (Resumen de reglas 1010-1160)
        modeloSemantica2Total = new DefaultTableModel(
            new Object[]{"Reglas", "Aparecen", "Aceptada", "Errores"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaSemantica2Total = crearTabla(modeloSemantica2Total, false);
        tabbedPane.addTab("  Semántica 2-Total  ", iconoColor(new Color(240, 150, 40)), envolverTabla(tablaSemantica2Total));

        // Tab Semántica 3-Total (Resumen de funciones predefinidas sin columna Uso)
        modeloSemantica3Total = new DefaultTableModel(
            new Object[]{"Función", "Entradas", "Salida", "Aceptados", "Errores"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaSemantica3Total = crearTabla(modeloSemantica3Total, false);
        tabbedPane.addTab("  Semántica 3-Total  ", iconoColor(new Color(200, 70, 180)), envolverTabla(tablaSemantica3Total));

        // Tab Cont-CI (Contador de Código Intermedio)
        String[] colsContCI = {
            "Ambitos", "TBin", "TDec", "TOct", "THex", "TReal", "Texp", "TCadena", "TBoolean",
            "Arr", "call", "=", "Op-Rel", "Ope-Log", "Oper-Arit", "op-turno", "JF", "JMP",
            "if-E", "For-E", "do-E", "Whi-E", "Switch-E", "DEF", "main"
        };
        modeloContCI = new DefaultTableModel(colsContCI, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaContCI = crearTabla(modeloContCI, false);
        tabbedPane.addTab("  Cont-CI  ", iconoColor(new Color(50, 180, 200)), envolverTabla(tablaContCI));

        // Tab Cuadruplo (Código Intermedio)
        modeloCuadruplo = new DefaultTableModel(
            new Object[]{"Etiqueta", "Acción", "Val1", "Val2", "Result"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tablaCuadruplo = crearTabla(modeloCuadruplo, false);
        tabbedPane.addTab("  Cuádruplo  ", iconoColor(new Color(100, 210, 120)), envolverTabla(tablaCuadruplo));


        // Asegurar que el texto de la pestaña seleccionada siempre sea visible.
        // UIManager no es suficiente en todos los L&F; setForegroundAt es directo.
        actualizarColorPestanas();
        tabbedPane.addChangeListener(e -> actualizarColorPestanas());

        panel.add(tabbedPane, BorderLayout.CENTER);
        return panel;
    }

    private JScrollPane envolverTabla(JTable tabla) {
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(BG_TABLE);
        estilizarScrollBar(scroll);
        return scroll;
    }

    // ── Status bar ───────────────────────────────────────────────────────────
    private JPanel construirStatusBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        bar.setBackground(new Color(14, 17, 24));
        bar.setBorder(new MatteBorder(1, 0, 0, 0, BORDER_COLOR));

        statusBar = new JLabel("Listo — escribe código o carga un archivo");
        statusBar.setForeground(TEXT_DIM);
        statusBar.setFont(new Font("Consolas", Font.PLAIN, 12));
        bar.add(statusBar);
        return bar;
    }

    // ── Helpers UI ────────────────────────────────────────────────────────────
    private JButton crearBoton(String texto, Color color, ActionListener listener) {
        JButton btn = new JButton(texto) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isPressed()  ? color.darker() :
                            getModel().isRollover() ? color.brighter() : color);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(140, 32));
        btn.addActionListener(listener);
        return btn;
    }

    private JTable crearTabla(DefaultTableModel modelo, boolean esErrores) {
        JTable tabla = new JTable(modelo) {
            @Override public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                if (isRowSelected(row)) {
                    c.setBackground(ROW_SELECT);
                    c.setForeground(Color.WHITE);
                } else {
                    c.setBackground(row % 2 == 0 ? BG_TABLE : ROW_ALT);
                    c.setForeground(esErrores ? ERROR_COLOR : TEXT_MAIN);
                }
                return c;
            }
        };
        tabla.setBackground(BG_TABLE);
        tabla.setForeground(TEXT_MAIN);
        tabla.setGridColor(BORDER_COLOR);
        tabla.setSelectionBackground(ROW_SELECT);
        tabla.setSelectionForeground(Color.WHITE);
        tabla.setRowHeight(24);
        tabla.setFont(new Font("Consolas", Font.PLAIN, 12));
        tabla.setShowGrid(true);
        tabla.setIntercellSpacing(new Dimension(1, 1));
        tabla.setFillsViewportHeight(true);

        JTableHeader header = tabla.getTableHeader();
        header.setBackground(BG_HEADER);
        header.setForeground(ACCENT);
        header.setFont(new Font("SansSerif", Font.BOLD, 12));
        header.setBorder(new MatteBorder(0, 0, 2, 0, ACCENT_DARK));
        header.setReorderingAllowed(false);

        return tabla;
    }

    private void estilizarScrollBar(JScrollPane scroll) {
        scroll.getVerticalScrollBar().setBackground(BG_PANEL);
        scroll.getHorizontalScrollBar().setBackground(BG_PANEL);
        scroll.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
            protected void configureScrollBarColors() {
                thumbColor = BORDER_COLOR; trackColor = BG_PANEL;
            }
            protected JButton createDecreaseButton(int o) { return botónScrollInvisible(); }
            protected JButton createIncreaseButton(int o) { return botónScrollInvisible(); }
        });
    }

    private JButton botónScrollInvisible() {
        JButton b = new JButton();
        b.setPreferredSize(new Dimension(0, 0));
        return b;
    }

    private void actualizarColorPestanas() {
        int sel = tabbedPane.getSelectedIndex();
        for (int i = 0; i < tabbedPane.getTabCount(); i++) {
            tabbedPane.setForegroundAt(i, i == sel ? ACCENT : TEXT_DIM);
        }
    }

    private Icon iconoColor(Color color) {
        return new Icon() {
            public void paintIcon(Component c, Graphics g, int x, int y) {
                g.setColor(color);
                g.fillOval(x, y + 2, 10, 10);
            }
            public int getIconWidth()  { return 12; }
            public int getIconHeight() { return 14; }
        };
    }

    // ── Contadores iniciales ──────────────────────────────────────────────────
    private void inicializarContadores() {
        String[] categorias = {
            "Errores", "Identificadores", "Comentarios", "Palabras reservadas",
            "Constantes de cadena", "Constante numérica (dec)", "Constante numérica (bin)",
            "Constante numérica (oct)", "Constante numérica (hex)",
            "Constante real", "Constante exponencial", "Constante booleana", "Constante nula",
            "Op. de postfix", "Op. lógico binario", "Op. de control", "Op. matemático",
            "Op. exponente", "Op. de turno", "Op. relacional", "Op. sin igualdad de conv.",
            "Op. lógico", "Op. ternario", "Op. de asignación", "De agrupamiento"
        };
        modeloContadores.setRowCount(0);
        for (String cat : categorias) modeloContadores.addRow(new Object[]{cat, "0"});
    }

    // ── Acciones ──────────────────────────────────────────────────────────────
    private void cargarArchivo() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Abrir archivo de código");
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File sel = fc.getSelectedFile();
            try {
                byte[] bytes = java.nio.file.Files.readAllBytes(sel.toPath());
                String contenido;
                try {
                    java.nio.charset.CharsetDecoder decoder = java.nio.charset.StandardCharsets.UTF_8.newDecoder();
                    contenido = decoder.decode(java.nio.ByteBuffer.wrap(bytes)).toString();
                } catch (Exception exEncoding) {
                    contenido = new String(bytes, java.nio.charset.Charset.forName("Windows-1252"));
                }
                editorArea.setText(contenido);
                editorArea.setCaretPosition(0);
                setStatus("Archivo cargado: " + sel.getName(), false);
            } catch (IOException ex) {
                setStatus("Error al leer archivo: " + ex.getMessage(), true);
            }
        }
    }

    private void compilar() {
        String codigo = editorArea.getText();
        if (codigo.trim().isEmpty()) {
            setStatus("El editor está vacío — escribe algo primero", true);
            return;
        }

        analizador.analizar(codigo);

        // Fase 2: análisis sintáctico
        analizadorSint.analizar(analizador.getTokens());

        // Actualizar tabla de tokens
        modeloTokens.setRowCount(0);
        for (Token t : analizador.getTokens()) {
            modeloTokens.addRow(new Object[]{t.getToken(), t.getLexema(), t.getLinea()});
        }

        actualizarContadoresSint();
        actualizarContadores();
        actualizarTablasAmbitoYSimbolos();
        actualizarTablaSemantica1();
        actualizarTablaSemantica2();

        // Tabla de errores unificada: léxicos, sintácticos, ámbito y semánticos
        modeloErrores.setRowCount(0);
        for (ErrorLexico e : analizador.getErrores()) {
            modeloErrores.addRow(new Object[]{
                e.getToken(), e.getDescripcion(), e.getLexema(), e.getTipoError(), e.getLinea(), "Léxico"
            });
        }
        for (ErrorSintactico e : analizadorSint.getErrores()) {
            modeloErrores.addRow(new Object[]{
                e.getCodigo(), e.getDescripcion(), e.getLexema(), e.getTipo(), e.getLinea(), e.getTipo()
            });
        }
        int nErrSem1 = 0;
        int nErrSem2 = 0;
        int nErrSem3 = 0;
        if (listaSem2 != null) {
            for (RegistroSemantica2 reg : listaSem2) {
                if (reg.esError()) {
                    if (reg.getCve() >= 2001 && reg.getCve() <= 2018) {
                        nErrSem3++;
                        modeloErrores.addRow(new Object[]{
                            reg.getCve(), reg.getNombreRegla(), reg.getLexemaOriginal(), "Semántica 3", reg.getLinea(), "Semántica 3"
                        });
                    } else if (reg.getCve() == 1160) {
                        nErrSem2++;
                        modeloErrores.addRow(new Object[]{
                            565, "Incompatibilidad de tipos en argumentos: el tipo enviado no coincide con el parámetro declarado (Regla 1160)", reg.getLexema(), "Semántica 2", reg.getLinea(), "Semántica 2"
                        });
                    } else if (reg.getCve() == 1020) {
                        nErrSem1++;
                        String lexAsig = (reg.getIdDestino() != null && !reg.getIdDestino().isEmpty())
                                ? (reg.getIdDestino() + " = " + reg.getLexema())
                                : reg.getLexema();
                        modeloErrores.addRow(new Object[]{
                            535, "Incompatibilidad de tipos en sentencia de asignación: el identificador de destino no admite el tipo de la expresión evaluada", lexAsig, "Semántica 1", reg.getLinea(), "Semántica 1"
                        });
                    }
                }
            }
        }

        int nTok     = analizador.getTokens().size();
        int nErrLex  = analizador.getErrores().size();
        int nErrSint = 0;
        int nErrAmb  = 0;
        for (ErrorSintactico e : analizadorSint.getErrores()) {
            if ("Ambito".equals(e.getTipo())) nErrAmb++;
            else nErrSint++;
        }
        int totErrores = nErrLex + nErrSint + nErrAmb + nErrSem1 + nErrSem2 + nErrSem3;
        setStatus("Análisis completo — " + nTok + " tokens, " +
                  nErrLex + " err. léx., " + nErrSint + " err. sint., " + nErrAmb + " err. ámbito, " +
                  nErrSem1 + " err. Semántica 1, " + nErrSem2 + " err. Semántica 2, " + nErrSem3 + " err. Semántica 3",
                  totErrores > 0);

        modeloContCI.setRowCount(0);
        modeloCuadruplo.setRowCount(0);

        if (totErrores == 0) {
            GeneradorCuadruplos.ResultadoCuadruplos resCuad = GeneradorCuadruplos.generar(
                analizador.getTokens(),
                analizadorSint.getListaSimbolos(),
                analizadorSint.getRegistrosAmbitos()
            );

            for (Map.Entry<Integer, ConteoAmbitoCI> entry : resCuad.getConteosPorAmbito().entrySet()) {
                Object[] fila = new Object[25];
                fila[0] = entry.getKey();
                int[] vals = entry.getValue().toArray();
                for (int c = 0; c < vals.length; c++) fila[c + 1] = vals[c];
                modeloContCI.addRow(fila);
            }
            Object[] filaTot = new Object[25];
            filaTot[0] = "totales";
            int[] valsTot = resCuad.getTotal().toArray();
            for (int c = 0; c < valsTot.length; c++) filaTot[c + 1] = valsTot[c];
            modeloContCI.addRow(filaTot);

            for (Cuadruplo q : resCuad.getCuadruplos()) {
                modeloCuadruplo.addRow(new Object[]{
                    q.getEtiqueta(), q.getAccion(), q.getVal1(), q.getVal2(), q.getResult()
                });
            }
        }

        if (totErrores > 0) tabbedPane.setSelectedIndex(1);
        else                tabbedPane.setSelectedIndex(0);
    }

    private void exportarExcel() {
        if (analizador.getTokens() == null || analizador.getTokens().isEmpty()) {
            setStatus("Primero analiza el código", true);
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Guardar resultado (.xlsx)");
        fc.setSelectedFile(new File("CI_Segunda_Josue_Caleb_Acosta_Velarde.xlsx"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                ExportadorExcel.exportar(fc.getSelectedFile().getAbsolutePath(), analizador, analizadorSint, listaSem2);
                setStatus("Exportado: " + fc.getSelectedFile().getName(), false);
            } catch (IOException ex) {
                setStatus("Error al exportar: " + ex.getMessage(), true);
            }
        }
    }

    private void exportarTxtSem2() {
        if (listaSem2 == null || listaSem2.isEmpty()) {
            setStatus("Primero compila el código para generar Semántica 2", true);
            return;
        }
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Guardar Reporte Semántica 2 - Avance 3 (.txt)");
        fc.setSelectedFile(new File("Semantica2_Avance3_Josue_Caleb_Acosta.txt"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File sel = fc.getSelectedFile();
            boolean ok = ValidadorSemantico2.exportarATexto(listaSem2, sel);
            if (ok) setStatus("Exportado TXT: " + sel.getName(), false);
            else setStatus("Error al exportar TXT", true);
        }
    }

    private void actualizarTablaSemantica2() {
        modeloSemantica2.setRowCount(0);
        modeloSemantica2Total.setRowCount(0);

        listaSem2 = ValidadorSemantico2.procesarAvance1(
            analizador.getTokens(),
            analizadorSint.getListaSimbolos(),
            analizadorSint.getRegistrosAmbitos(),
            resultadoSem1
        );

        Map<Integer, int[]> conteoReglas = new LinkedHashMap<>();
        int[] catalogoReglas = {
            1010, 1011, 1012, 1013, 1020, 1021, 1022, 1030, 1040, 1050,
            1060, 1061, 1070, 1080, 1081, 1082, 1083, 1084, 1090, 1100,
            1110, 1120, 1130, 1131, 1140, 1150, 1160
        };
        for (int r : catalogoReglas) {
            conteoReglas.put(r, new int[]{0, 0, 0});
        }

        modeloSemantica3Total.setRowCount(0);

        String[] catalogoFunciones = {
            "CLEAR", "chr_p1", "concat", "concat_p1", "concat_p2", "copy", "copy_p1", "copy_p2",
            "cos", "cos_p1", "dec", "dec_p1", "inc", "inc_p1", "pow", "pow_p1", "pow_p2",
            "pred", "sin", "sin_p1", "sqr", "sqr_p1", "sqrt", "sqrt_p1", "sqrtv", "sqrtv_p1", "sqrtv_p2",
            "str", "str_p2", "strlen", "strlen_p1", "succ", "tan", "tan_p1", "val", "val_p1", "val_p2"
        };
        Map<String, int[]> statsFunc = new LinkedHashMap<>();
        for (String fName : catalogoFunciones) {
            statsFunc.put(fName.toLowerCase(), new int[]{0, 0, 0, 0});
        }

        if (listaSem2 != null) {
            for (RegistroSemantica2 reg : listaSem2) {
                String topePila = (reg.getCve() >= 2001 && reg.getCve() <= 2018) ? reg.getTopePila() : ExportadorExcel.obtenerTopePilaBrandon(reg);
                modeloSemantica2.addRow(new Object[]{
                    reg.getCve(),
                    reg.getFuncion(),
                    topePila,
                    reg.getLexema(),
                    reg.getLinea(),
                    reg.getEstadoEdo(),
                    reg.getAmbito()
                });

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

                if (reg.getCve() >= 2001 && reg.getCve() <= 2018) {
                    String fKey = reg.getFuncion().toLowerCase();
                    int[] st = statsFunc.get(fKey);
                    if (st == null) {
                        st = new int[]{0, 0, 0, 0};
                        statsFunc.put(fKey, st);
                    }
                    if (reg.getCve() <= 2010) {
                        st[0]++; // Entrada
                    } else {
                        st[1]++; // Salida
                    }
                    if (reg.esError()) {
                        st[3]++; // Errores
                    } else {
                        st[2]++; // Aceptados
                    }
                }
            }
        }

        for (int cveRegla : catalogoReglas) {
            int[] cnt = conteoReglas.get(cveRegla);
            int numAparecen = (cnt != null) ? cnt[0] : 0;
            int numAceptadas = (cnt != null) ? cnt[1] : 0;
            int numErrores = (cnt != null) ? cnt[2] : 0;

            modeloSemantica2Total.addRow(new Object[]{
                cveRegla, numAparecen, numAceptadas, numErrores
            });
        }

        for (String fName : catalogoFunciones) {
            int[] st = statsFunc.get(fName.toLowerCase());
            modeloSemantica3Total.addRow(new Object[]{
                fName,
                st != null ? st[0] : 0,
                st != null ? st[1] : 0,
                st != null ? st[2] : 0,
                st != null ? st[3] : 0
            });
        }
    }

    private void actualizarTablasAmbitoYSimbolos() {
        modeloAmbito.setRowCount(0);
        java.util.List<Simbolo> listaSim = analizadorSint.getListaSimbolos();
        java.util.Map<Integer, Integer> errsPorAmb = analizadorSint.getErroresPorAmbito();
        int numAmbitos = Math.max(1, analizadorSint.getContadorAmbitos());

        int totBin = 0, totDec = 0, totOct = 0, totHex = 0, totReal = 0, totExp = 0;
        int totCadena = 0, totBool = 0, totErrores = 0, totGlobal = 0;

        for (int amb = 0; amb < numAmbitos; amb++) {
            int cBin = 0, cDec = 0, cOct = 0, cHex = 0, cReal = 0, cExp = 0;
            int cCadena = 0, cBool = 0;

            for (Simbolo s : listaSim) {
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

            modeloAmbito.addRow(new Object[]{
                String.valueOf(amb), cBin, cDec, cOct, cHex, cReal, cExp, cCadena, cBool, cErrores, cTotal
            });
        }

        modeloAmbito.addRow(new Object[]{
            "Total", totBin, totDec, totOct, totHex, totReal, totExp, totCadena, totBool, totErrores, totGlobal
        });

        modeloSimbolos.setRowCount(0);
        for (Simbolo s : listaSim) {
            String tarr = (s.getTarr() != null && !s.getTarr().isEmpty() && !"-".equals(s.getTarr())) ? s.getTarr() : "-";
            String dim = (s.getDimArr() != null && !s.getDimArr().isEmpty() && !"0".equals(s.getDimArr()) && !"-".equals(s.getDimArr())) ? s.getDimArr() : "-";
            String npar = (s.getNoPar() != null && !s.getNoPar().isEmpty() && !"0".equals(s.getNoPar()) && !"-".equals(s.getNoPar())) ? s.getNoPar() : "-";
            String tparr = (s.getTParr() != null && !s.getTParr().isEmpty() && !"0".equals(s.getTParr()) && !"-".equals(s.getTParr())) ? s.getTParr() : "-";

            modeloSimbolos.addRow(new Object[]{
                s.getId(), s.getTipo(), s.getClase(), s.getAmbito(),
                tarr, dim, npar, tparr
            });
        }
    }

    private ValidadorSemantico1.ResultadoSemantico1 resultadoSem1;

    private void actualizarTablaSemantica1() {
        modeloSemantica1.setRowCount(0);
        List<Token> toks = analizador.getTokens();
        if (toks == null || toks.isEmpty()) {
            resultadoSem1 = null;
            return;
        }

        resultadoSem1 = ValidadorSemantico1.procesarSemantica1DesdeTokens(
            toks, analizadorSint.getListaSimbolos(), analizadorSint.getRegistrosAmbitos()
        );

        int totBin = 0, totDec = 0, totOct = 0, totHex = 0, totReal = 0;
        int totExp = 0, totCad = 0, totBool = 0, totVar = 0, totAsig = 0, totErr = 0;

        for (ValidadorSemantico1.FilaSemantica1 f : resultadoSem1.getFilas()) {
            modeloSemantica1.addRow(f.toArray());
            totBin  += f.getTBin();
            totDec  += f.getTDec();
            totOct  += f.getTOct();
            totHex  += f.getTHex();
            totReal += f.getTReal();
            totExp  += f.getTExp();
            totCad  += f.getTCadena();
            totBool += f.getTBoolean();
            totVar  += f.getTVariant();
            totAsig += (f.getAsignacionFinal() != null && !f.getAsignacionFinal().isEmpty() ? 1 : 0);
            totErr  += f.getErrores();
        }

        // Fila Totales (formato exacto BASE 2026.xls / Brandon)
        modeloSemantica1.addRow(new Object[]{
            "Totales", totBin, totDec, totOct, totHex, totReal, totExp, totCad, totBool, totVar, totAsig, totErr
        });
    }

    private void actualizarContadores() {
        int[] vals = {
            analizador.getCntErrores(),           // 0
            analizador.getCntIdentificadores(),    // 1
            analizador.getCntComentarios(),        // 2
            analizador.getCntPalabraReservada(),   // 3
            analizador.getCntCadena(),             // 4
            analizador.getCntNumericaDec(),        // 5
            analizador.getCntNumericaBin(),        // 6
            analizador.getCntNumericaOct(),        // 7
            analizador.getCntNumericaHex(),        // 8
            analizador.getCntReal(),               // 9
            analizador.getCntExponencial(),        // 10
            analizador.getCntBooleana(),           // 11
            analizador.getCntNula(),               // 12
            analizador.getCntOpPostfix(),          // 13
            analizador.getCntOpLogicoBin(),        // 14
            analizador.getCntOpControl(),          // 15
            analizador.getCntOpMatematico(),       // 16
            analizador.getCntOpExponente(),        // 17
            analizador.getCntOpTurno(),            // 18
            analizador.getCntOpRelacional(),       // 19
            analizador.getCntOpSinIgualdad(),      // 20
            analizador.getCntOpLogico(),           // 21
            analizador.getCntOpTernario(),         // 22
            analizador.getCntOpAsignacion(),       // 23
            analizador.getCntAgrupamiento()        // 24
        };
        for (int i = 0; i < vals.length; i++) {
            modeloContadores.setValueAt(String.valueOf(vals[i]), i, 1);
        }
    }

    private void inicializarContadoresSint() {
        String[] categorias = {
            "Errores sint.", "PROGRAMA", "LISTA DE PARAMETROS", "EXP PAS",
            "CONSTANTE S/SIGNO", "CONST NUMÉRICA", "OR", "AND",
            "DECLARACION CONSTANTES", "FACTOR", "ELEVACION",
            "TERMINO PASCAL", "Simple Exp Pascal", "STATU",
            "Funcion", "ASIG", "ARR"
        };
        modeloContadoresSint.setRowCount(0);
        for (String cat : categorias) modeloContadoresSint.addRow(new Object[]{cat, "0", ""});
    }

    private void actualizarContadoresSint() {
        String[] ntKeys = {
            null,
            "Programa", "LISTA_DE_PARAMETROS", "EXP_PAS", "CONSTANTE_S/SIGNO",
            "CONST_NUMERICA", "OR", "AND", "DECLARACION_CONSTANTES",
            "FACTOR", "ELEVACION", "TERMINO_PASCAL", "SIMPLE_EXP_PASCAL",
            "STATU", "FUNCION", "ASIG", "ARR"
        };
        for (int i = 0; i < ntKeys.length; i++) {
            if (ntKeys[i] == null) {
                // Fila de errores: cantidad + líneas
                java.util.List<ErrorSintactico> errs = analizadorSint.getErrores();
                modeloContadoresSint.setValueAt(String.valueOf(errs.size()), i, 1);
                StringBuilder lineas = new StringBuilder();
                for (ErrorSintactico e : errs) {
                    if (lineas.length() > 0) lineas.append(", ");
                    lineas.append(e.getLinea());
                }
                modeloContadoresSint.setValueAt(lineas.toString(), i, 2);
            } else {
                int total = analizadorSint.getContadorNT(ntKeys[i]);
                // PROGRAMA muestra suma de "Programa" (símbolo inicial) + "PROGRAMA" (cuerpos de def)
                if (ntKeys[i].equals("Programa")) {
                    total += analizadorSint.getContadorNT("PROGRAMA");
                }
                modeloContadoresSint.setValueAt(String.valueOf(total), i, 1);
                modeloContadoresSint.setValueAt("", i, 2);
            }
        }
    }

    private void exportarOperacionesTxt() {
        java.util.List<RegistroPrefijo> lista = analizadorSint != null ? analizadorSint.getRegistrosPrefijo() : null;
        if (lista == null || lista.isEmpty()) {
            setStatus("No hay operaciones generadas aún. Compila primero el código.", true);
            JOptionPane.showMessageDialog(this,
                "No hay ecuaciones para exportar.\nPrimero compila el código fuente.",
                "Exportar Operaciones", JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<GeneradorOperaciones.EcuacionDesglosada> desgloses = GeneradorOperaciones.desglosarTodas(lista);

        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Guardar archivo de operaciones");
        fc.setSelectedFile(new File("Semantica1-Avance2_Josue_Caleb_Acosta_Velarde_22130220.txt"));
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Archivos de texto (*.txt)", "txt"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File destino = fc.getSelectedFile();
            if (!destino.getName().toLowerCase().endsWith(".txt")) {
                destino = new File(destino.getAbsolutePath() + ".txt");
            }
            boolean ok = GeneradorOperaciones.exportarATexto(desgloses, destino);
            if (ok) {
                setStatus("Archivo de operaciones guardado en: " + destino.getName(), false);
            } else {
                setStatus("Error al guardar el archivo de operaciones", true);
            }
        }
    }

    private void setStatus(String msg, boolean esError) {
        statusBar.setText(msg);
        statusBar.setForeground(esError ? ERROR_COLOR : ACCENT);
    }
}
