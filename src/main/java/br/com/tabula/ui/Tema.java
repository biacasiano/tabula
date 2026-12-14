package br.com.tabula.ui;

import java.awt.Color;
import java.awt.Font;
import javax.swing.UIManager;

/**
 * Constantes visuais, paleta de cores e tipografia do quadro branco Tabula.
 */
public final class Tema {

    // Paleta do quadro branco
    public static final Color FUNDO_QUADRO = new Color(0xFA, 0xFA, 0xF7);
    public static final Color FUNDO_TOOLBAR = Color.WHITE;
    public static final Color FUNDO_CABECALHO = new Color(0xF8, 0xFA, 0xFC);
    public static final Color FUNDO_DIA_ATUAL_CABECALHO = new Color(0xEF, 0xF6, 0xFF);
    public static final Color FUNDO_DIA_ATUAL_COLUNA = new Color(0xF5, 0xF9, 0xFF);

    // Linhas e divisórias suaves
    public static final Color LINHA_HORA = new Color(0xE2, 0xE8, 0xF0);
    public static final Color LINHA_MEIA_HORA = new Color(0xEC, 0xF0, 0xF5);
    public static final Color LINHA_COLUNA = new Color(0xE2, 0xE8, 0xF0);
    public static final Color BORDA_SUTIL = new Color(0xE2, 0xE8, 0xF0);

    // Textos e destaques
    public static final Color TEXTO_PRINCIPAL = new Color(0x0F, 0x17, 0x2A);
    public static final Color TEXTO_SECUNDARIO = new Color(0x64, 0x74, 0x8B);
    public static final Color DESTAQUE_PRIMARIO = new Color(0x25, 0x63, 0xEB);
    public static final Color PERIGO = new Color(0xDC, 0x26, 0x26);
    public static final Color LINHA_AGORA = new Color(0xEF, 0x44, 0x44);

    // Dimensões da grade semanal (07:00 às 22:00, 60 px por hora)
    public static final int HORA_INICIO = 7;
    public static final int HORA_FIM = 22;
    public static final int PIXELS_POR_HORA = 60;
    public static final int LARGURA_COLUNA_HORA = 68;
    public static final int ALTURA_CABECALHO = 48;
    public static final int MARGEM_SUPERIOR_GRADE = 10;
    public static final int MARGEM_INFERIOR_GRADE = 16;
    public static final int MARGEM_CARTAO = 4;

    private Tema() {
    }

    public static Font fonteBase(float tamanho) {
        Font padrao = UIManager.getFont("Label.font");
        if (padrao == null) {
            return new Font(Font.SANS_SERIF, Font.PLAIN, Math.round(tamanho));
        }
        return padrao.deriveFont(Font.PLAIN, tamanho);
    }

    public static Font fonteNegrito(float tamanho) {
        return fonteBase(tamanho).deriveFont(Font.BOLD);
    }
}
