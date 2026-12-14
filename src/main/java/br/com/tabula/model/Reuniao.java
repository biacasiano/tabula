package br.com.tabula.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalTime;

/**
 * Evento do tipo Reunião, com local físico ou link de videoconferência.
 */
public class Reuniao extends Evento {

    public static final Color COR_BASE = new Color(0x3B, 0x82, 0xF6);

    private String linkOuLocal;

    public Reuniao(int id,
                   String titulo,
                   String descricao,
                   DiaSemana diaSemana,
                   LocalTime horaInicio,
                   int duracaoMinutos,
                   Importancia importancia,
                   String linkOuLocal) {
        super(id, titulo, descricao, diaSemana, horaInicio, duracaoMinutos, importancia);
        setLinkOuLocal(linkOuLocal);
    }

    public String getLinkOuLocal() {
        return linkOuLocal;
    }

    public void setLinkOuLocal(String linkOuLocal) {
        this.linkOuLocal = linkOuLocal == null ? "" : linkOuLocal.trim();
    }

    @Override
    public Color getCorBase() {
        return COR_BASE;
    }

    @Override
    public TipoEvento getTipo() {
        return TipoEvento.REUNIAO;
    }

    @Override
    public String getBadge() {
        return "REUNIÃO";
    }

    @Override
    public String getResumoEspecifico() {
        return linkOuLocal.isEmpty() ? "Local/link não informado" : "Local/Link: " + linkOuLocal;
    }

    @Override
    public void desenharCartao(Graphics2D g2, Rectangle area, boolean hover) {
        desenharFundoPadrao(g2, area, hover, new BasicStroke(hover ? 2.0f : 1.2f));

        Color corPrincipal = getCorTextoPrincipal();
        Color corSecundaria = getCorTextoSecundario();

        int xTexto = area.x + PADDING_X + 3;
        int larguraUtil = area.width - (PADDING_X * 2) - 4;
        int yAtual = area.y + PADDING_Y;

        boolean compacto = area.height < 42;
        boolean mostraBadge = area.width >= 120 && area.height >= 48;

        // Ícone vetorial de câmera/reunião
        int iconeTam = 12;
        desenharIconeCamera(g2, xTexto, yAtual + 2, iconeTam, corPrincipal);

        // Badge no canto superior direito quando há espaço
        int espacoBadge = 0;
        if (mostraBadge) {
            desenharBadge(g2, area.x + area.width - 8, yAtual, getBadge(), corPrincipal);
            espacoBadge = 62;
        }

        // Título
        Font fonteTitulo = g2.getFont().deriveFont(Font.BOLD, compacto ? 11.5f : 12.5f);
        g2.setFont(fonteTitulo);
        FontMetrics fmTitulo = g2.getFontMetrics();
        g2.setColor(corPrincipal);
        int tituloX = xTexto + iconeTam + 5;
        int tituloMaxW = Math.max(20, larguraUtil - iconeTam - 5 - espacoBadge);
        String tituloExibido = truncarTexto(fmTitulo, getTitulo(), tituloMaxW);
        g2.drawString(tituloExibido, tituloX, yAtual + fmTitulo.getAscent());

        yAtual += fmTitulo.getHeight() + 1;

        // Horário
        if (yAtual + 12 <= area.y + area.height - 3) {
            Font fonteMeta = g2.getFont().deriveFont(Font.PLAIN, 10.5f);
            g2.setFont(fonteMeta);
            FontMetrics fmMeta = g2.getFontMetrics();
            g2.setColor(corSecundaria);
            g2.drawString(truncarTexto(fmMeta, getHorarioFormatado(), larguraUtil),
                    xTexto, yAtual + fmMeta.getAscent());
            yAtual += fmMeta.getHeight() + 2;
        }

        // Link ou local
        if (!linkOuLocal.isEmpty() && yAtual + 12 <= area.y + area.height - 4) {
            Font fonteDetalhe = g2.getFont().deriveFont(Font.PLAIN, 10.5f);
            g2.setFont(fonteDetalhe);
            FontMetrics fmDetalhe = g2.getFontMetrics();
            g2.setColor(corSecundaria);
            String textoLocal = truncarTexto(fmDetalhe, linkOuLocal, larguraUtil);
            g2.drawString(textoLocal, xTexto, yAtual + fmDetalhe.getAscent());
        }
    }

    private void desenharIconeCamera(Graphics2D g2, int x, int y, int tam, Color cor) {
        g2.setColor(cor);
        g2.fill(new RoundRectangle2D.Float(x, y + 2, tam - 4, tam - 4, 3, 3));
        int[] px = {x + tam - 4, x + tam, x + tam};
        int[] py = {y + tam / 2, y + 3, y + tam - 3};
        g2.fillPolygon(px, py, 3);
    }
}
