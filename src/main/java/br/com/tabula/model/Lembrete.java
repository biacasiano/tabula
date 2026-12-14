package br.com.tabula.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.time.LocalTime;

/**
 * Evento do tipo Lembrete, com antecedência de notificação em minutos.
 */
public class Lembrete extends Evento {

    public static final Color COR_BASE = new Color(0xF2, 0xC9, 0x6B);

    private int notificarAntes;

    public Lembrete(int id,
                    String titulo,
                    String descricao,
                    DiaSemana diaSemana,
                    LocalTime horaInicio,
                    int duracaoMinutos,
                    Importancia importancia,
                    int notificarAntes) {
        super(id, titulo, descricao, diaSemana, horaInicio, duracaoMinutos, importancia);
        setNotificarAntes(notificarAntes);
    }

    public int getNotificarAntes() {
        return notificarAntes;
    }

    public void setNotificarAntes(int notificarAntes) {
        if (notificarAntes < 0) {
            throw new IllegalArgumentException("O tempo de aviso prévio não pode ser negativo.");
        }
        this.notificarAntes = notificarAntes;
    }

    @Override
    public Color getCorBase() {
        return COR_BASE;
    }

    @Override
    public TipoEvento getTipo() {
        return TipoEvento.LEMBRETE;
    }

    @Override
    public String getBadge() {
        return "lembrete";
    }

    @Override
    public String getResumoEspecifico() {
        return notificarAntes == 0
                ? "Avisar no horário"
                : "Avisar " + notificarAntes + "m antes";
    }

    @Override
    public void desenharCartao(Graphics2D g2, Rectangle area, boolean hover) {
        Stroke bordaTracejada = new BasicStroke(
                hover ? 1.8f : 1.2f,
                BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND,
                1.0f,
                new float[]{5.0f, 3.5f},
                0.0f);
        desenharFundoPadrao(g2, area, hover, bordaTracejada);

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

        // Aviso prévio se houver espaço
        if (yAtual + 12 <= area.y + area.height - 6) {
            g2.setFont(derivarRegular(g2, 10.5f));
            FontMetrics fmDetalhe = g2.getFontMetrics();
            g2.setColor(getCorTextoSecundario());
            g2.drawString(truncarTexto(fmDetalhe, getResumoEspecifico().toLowerCase(), larguraUtil),
                    xTexto, yAtual + fmDetalhe.getAscent());
        }
    }
}
