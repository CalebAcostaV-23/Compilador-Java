import java.io.File;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class App {
    public static void main(String[] args) {
        String rutaMatrizLex  = resolverRuta("Matriz_v11.xlsx");
        String rutaMatrizSint = resolverRuta("Matriz_Sintactica_v6.xlsx");

        
        MatrizTransicion matrizLex;
        try {
            matrizLex = new MatrizTransicion(rutaMatrizLex);
        } catch (Exception e) {
            System.err.println("No se pudo cargar la matriz léxica: " + e.getMessage());
            JOptionPane.showMessageDialog(null, "Error al cargar la matriz léxica:\n" + e.getMessage(), "Error al iniciar", JOptionPane.ERROR_MESSAGE);
            return;
        }

        MatrizSintactica matrizSint;
        try {
            matrizSint = new MatrizSintactica(rutaMatrizSint);
        } catch (Exception e) {
            System.err.println("No se pudo cargar la matriz sintáctica: " + e.getMessage());
            JOptionPane.showMessageDialog(null, "Error al cargar la matriz sintáctica:\n" + e.getMessage(), "Error al iniciar", JOptionPane.ERROR_MESSAGE);
            return;
        }

        AnalizadorSintactico analizadorSint = new AnalizadorSintactico(matrizSint);

        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}

        MatrizTransicion    mlFinal = matrizLex;
        AnalizadorSintactico asFinal = analizadorSint;
        SwingUtilities.invokeLater(() -> {
            VentanaPrincipal ventana = new VentanaPrincipal(mlFinal, asFinal);
            ventana.setVisible(true);
        });
    }

    private static String resolverRuta(String nombreArchivo) {
        File fDirecto = new File(nombreArchivo);
        if (fDirecto.exists()) return fDirecto.getAbsolutePath();

        try {
            File base = new File(App.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            File dirBase = base.isDirectory() ? base : base.getParentFile();

            File fEnBase = new File(dirBase, nombreArchivo);
            if (fEnBase.exists()) return fEnBase.getAbsolutePath();

            if (dirBase.getParentFile() != null) {
                File fEnPadre = new File(dirBase.getParentFile(), nombreArchivo);
                if (fEnPadre.exists()) return fEnPadre.getAbsolutePath();
            }
        } catch (Exception ignored) {}

        return nombreArchivo;
    }
}

