package br.com.tabula.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.time.LocalTime;

/**
 * Evento do tipo Reunião, com local físico ou link de videoconferência.
 */
public class Reuniao extends Evento {

    public static final Color COR_BASE = new Color(0x6A, 0xA1, 0xEE);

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
        return "reunião";
    }

    @Override
    public String getResumoEspecifico() {
        return linkOuLocal.isEmpty() ? "Local/link não informado" : "Local/Link: " + linkOuLocal;
    }

    @Override
    public void desenharCartao(Graphics2D g2, Rectangle area, boolean hover) {
        desenharFundoPadrao(g2, area, hover, new BasicStroke(hover ? 1.8f : 1.1f));

        int xTexto = area.x + PADDING_X;
        int larguraUtil = area.width - (PADDING_X * 2);
        int yAtual = area.y + PADDING_Y;

        // Título em negrito
        g2.setFont(derivarNegrito(g2, 12.5f));
        FontMetrics fmTitulo = g2.getFontMetrics();
        g2.setColor(getCorTextoPrincipal());
        g2.drawString(truncarTexto(fmTitulo, getTitulo(), larguraUtil),
                xTexto, yAtual + fmTitulo.getAscent());
        yAtual += fmTitulo.getHeight() + 2;

        // Duração compacta + hora de início
        if (yAtual + 12 <= area.y + area.height - 4) {
            g2.setFont(derivarRegular(g2, 11f));
            FontMetrics fmMeta = g2.getFontMetrics();
            g2.setColor(getCorTextoSecundario());
            g2.drawString(truncarTexto(fmMeta, getSubtituloCompacto(), larguraUtil),
                    xTexto, yAtual + fmMeta.getAscent());
            yAtual += fmMeta.getHeight() + 4;
        }

        // Link ou local (quando houver altura suficiente)
        if (!linkOuLocal.isEmpty() && yAtual + 12 <= area.y + area.height - 6) {
            g2.setFont(derivarRegular(g2, 10.5f));
            FontMetrics fmDetalhe = g2.getFontMetrics();
            g2.setColor(getCorTextoSecundario());
            g2.drawString(truncarTexto(fmDetalhe, linkOuLocal, larguraUtil),
                    xTexto, yAtual + fmDetalhe.getAscent());
        }
    }
}
