package br.com.tabula.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.Set;
import javax.swing.Icon;

/**
 * Identidade visual do Tabula inspirada em papel/quadro branco editorial:
 * paleta creme/bege, tinta escura e tipografia monoespaçada (Courier Prime).
 */
public final class Tema {

    // Paleta oficial da identidade visual
    public static final Color FUNDO_PAPEL = new Color(0xF6, 0xEF, 0xE1);
    public static final Color FUNDO_QUADRO = new Color(0xEF, 0xE6, 0xD5);
    public static final Color FUNDO_BEGE = new Color(0xE8, 0xDD, 0xC8);
    public static final Color FUNDO_COLUNA_HOJE = new Color(0xE8, 0xDD, 0xC8, 120);
    public static final Color BORDA = new Color(0xD3, 0xC7, 0xAE);
    public static final Color TEXTO_SECUNDARIO = new Color(0x65, 0x5F, 0x52);
    public static final Color TEXTO_PRINCIPAL = new Color(0x1D, 0x1A, 0x15);
    public static final Color PERIGO = new Color(0xC9, 0x4A, 0x42);

    // Constantes de horários padrão para o diálogo
    public static final int HORA_INICIO = 7;
    public static final int HORA_FIM = 22;

    private static final String FAMILIA_MONO = detectarFonteMonoespacada();

    private Tema() {
    }

    private static String detectarFonteMonoespacada() {
        Set<String> disponiveis = Set.of(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()
        );
        String[] preferidas = {"Courier Prime", "JetBrains Mono", "Consolas", "Courier New"};
        for (String nome : preferidas) {
            if (disponiveis.contains(nome)) {
                return nome;
            }
        }
        return Font.MONOSPACED;
    }

    public static String getFamiliaFonte() {
        return FAMILIA_MONO;
    }

    public static Font fonteBase(float tamanho) {
        return new Font(FAMILIA_MONO, Font.PLAIN, Math.round(tamanho)).deriveFont(tamanho);
    }

    public static Font fonteNegrito(float tamanho) {
        return new Font(FAMILIA_MONO, Font.BOLD, Math.round(tamanho)).deriveFont(tamanho);
    }

    /**
     * Ícone vetorial minimalista do caderninho/quadro branco do Tabula.
     */
    public static Icon criarLogoIcon(int tamanho) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int pad = 2;
                    int w = tamanho - pad * 2;
                    int h = tamanho - pad * 2;

                    g2.setColor(FUNDO_BEGE);
                    g2.fill(new RoundRectangle2D.Float(x + pad, y + pad, w, h, 6, 6));

                    g2.setColor(TEXTO_PRINCIPAL);
                    g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new RoundRectangle2D.Float(x + pad, y + pad, w, h, 6, 6));

                    // Três traços sutis lembrando anotações no quadro
                    g2.setColor(BORDA.darker());
                    g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int lx1 = x + pad + 6;
                    int lx2 = x + pad + w - 6;
                    int cy = y + pad + h / 2;
                    g2.drawLine(lx1, cy - 4, lx2 - 2, cy - 6);
                    g2.drawLine(lx1, cy + 1, lx2, cy - 1);
                    g2.drawLine(lx1, cy + 6, lx2 - 4, cy + 4);
                } finally {
                    g2.dispose();
                }
            }

            @Override
            public int getIconWidth() {
                return tamanho;
            }

            @Override
            public int getIconHeight() {
                return tamanho;
            }
        };
    }
}
