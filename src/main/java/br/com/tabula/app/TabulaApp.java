package br.com.tabula.app;

import br.com.tabula.service.AgendaService;
import br.com.tabula.service.DadosIniciais;
import br.com.tabula.service.EventoRepositoryMemoria;
import br.com.tabula.ui.TabulaFrame;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.fonts.inter.FlatInterFont;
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
            AgendaService service = new AgendaService(new EventoRepositoryMemoria());
            DadosIniciais.carregar(service);

            TabulaFrame frame = new TabulaFrame(service);
            frame.setVisible(true);
        });
    }

    private static void configurarVisual() {
        try {
            FlatInterFont.install();
            FlatLaf.setPreferredFontFamily(FlatInterFont.FAMILY);
            FlatLaf.setPreferredLightFontFamily(FlatInterFont.FAMILY_LIGHT);
            FlatLaf.setPreferredSemiboldFontFamily(FlatInterFont.FAMILY_SEMIBOLD);

            FlatLightLaf.setup();
            UIManager.put("Component.arc", 10);
            UIManager.put("Button.arc", 10);
            UIManager.put("TextComponent.arc", 8);
            UIManager.put("ScrollBar.width", 10);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.showButtons", false);
        } catch (Exception ex) {
            System.err.println("Aviso: não foi possível inicializar FlatLaf, usando Look and Feel padrão: " + ex.getMessage());
        }
    }
}
