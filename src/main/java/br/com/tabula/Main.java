package br.com.tabula;

import br.com.tabula.ui.TabulaApp;
import javafx.application.Application;

/**
 * Ponto de entrada da interface gráfica.
 *
 * <p>Fica separado de {@link TabulaApp} de propósito: uma classe principal que estende
 * {@code Application} exige o JavaFX no module path e falha com "JavaFX runtime components are missing"
 * quando o projeto é executado direto do classpath (IDE, java -cp).
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Application.launch(TabulaApp.class, args);
    }
}
