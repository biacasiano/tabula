package br.com.tabula.app;

import br.com.tabula.service.AgendaService;
import br.com.tabula.service.DadosIniciais;
import br.com.tabula.service.EventoRepositoryArquivo;
import br.com.tabula.ui.TabulaFrame;
import br.com.tabula.ui.Tema;
import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Ponto de entrada da aplicação desktop Tabula.
 */
public final class TabulaApp {

    private TabulaApp() {
    }

    public static void main(String[] args) {
        configurarVisual();

        SwingUtilities.invokeLater(() -> {
            EventoRepositoryArquivo repository = new EventoRepositoryArquivo();
            AgendaService service = new AgendaService(repository);
            if (repository.isPrimeiraExecucao()) {
                DadosIniciais.carregar(service);
            }

            TabulaFrame frame = new TabulaFrame(service);
            frame.setVisible(true);
        });
    }

    private static void configurarVisual() {
        try {
            FlatLightLaf.setup();
            UIManager.put("defaultFont", Tema.fonteBase(12.5f));
            UIManager.put("Panel.background", Tema.FUNDO_PAPEL);
            UIManager.put("OptionPane.background", Tema.FUNDO_PAPEL);
            UIManager.put("Component.arc", 8);
            UIManager.put("Button.arc", 8);
            UIManager.put("TextComponent.arc", 6);
            UIManager.put("Component.borderColor", Tema.BORDA);
            UIManager.put("Component.focusedBorderColor", Tema.TEXTO_PRINCIPAL);
            UIManager.put("Component.focusColor", Tema.BORDA);
            UIManager.put("ScrollBar.width", 10);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.showButtons", false);
            UIManager.put("ScrollBar.thumb", Tema.BORDA);
            UIManager.put("ScrollBar.track", Tema.FUNDO_PAPEL);
        } catch (Exception ex) {
            System.err.println("Aviso: não foi possível inicializar FlatLaf, usando Look and Feel padrão: " + ex.getMessage());
        }
    }
}
