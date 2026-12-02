package br.com.tabula.ui;

import br.com.tabula.agenda.FonteMock;
import br.com.tabula.agenda.Quadro;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDate;

public class TabulaApp extends Application {

    @Override
    public void start(Stage palco) {
        Quadro quadro = new Quadro();
        // Começa com dados de teste para o quadro não abrir vazio.
        quadro.importarDe(new FonteMock(), LocalDate.MIN, LocalDate.MAX);

        Scene cena = new Scene(new TelaPrincipal(quadro, palco), 1320, 820);
        URL estilos = TabulaApp.class.getResource("/tabula.css");
        if (estilos != null) {
            cena.getStylesheets().add(estilos.toExternalForm());
        }

        palco.setTitle("tabula — quadro visual de agenda");
        palco.setMinWidth(980);
        palco.setMinHeight(620);
        palco.setScene(cena);
        palco.show();
    }
}
