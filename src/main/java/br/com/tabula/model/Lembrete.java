package br.com.tabula.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.geom.Arc2D;
import java.time.LocalTime;

/**
 * Evento do tipo Lembrete, com antecedência de notificação em minutos.
 */
public class Lembrete extends Evento {

    public static final Color COR_BASE = new Color(0xF5, 0x9E, 0x0B);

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
        return "LEMBRETE";
    }

    @Override
    public String getResumoEspecifico() {
        return notificarAntes == 0
                ? "Avisar no horário"
                : "Avisar " + notificarAntes + " min antes";
    }

    @Override
    public void desenharCartao(Graphics2D g2, Rectangle area, boolean hover) {
        // Borda tracejada para distinguir lembretes visualmente
        Stroke bordaTracejada = new BasicStroke(
                hover ? 2.0f : 1.4f,
                BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND,
                1.0f,
                new float[]{5.0f, 3.5f},
                0.0f);
        desenharFundoPadrao(g2, area, hover, bordaTracejada);

        Color corPrincipal = getCorTextoPrincipal();
        Color corSecundaria = getCorTextoSecundario();

        int xTexto = area.x + PADDING_X + 3;
        int larguraUtil = area.width - (PADDING_X * 2) - 4;
        int yAtual = area.y + PADDING_Y;

        boolean compacto = area.height < 42;
        boolean mostraBadge = area.width >= 120 && area.height >= 48;

        // Ícone vetorial de sino
        int iconeTam = 11;
        desenharIconeSino(g2, xTexto, yAtual + 2, iconeTam, corPrincipal);

        int espacoBadge = 0;
        if (mostraBadge) {
            desenharBadge(g2, area.x + area.width - 8, yAtual, getBadge(), corPrincipal);
            espacoBadge = 68;
        }

        // Título
        Font fonteTitulo = g2.getFont().deriveFont(Font.BOLD, compacto ? 11.5f : 12.5f);
        g2.setFont(fonteTitulo);
        FontMetrics fmTitulo = g2.getFontMetrics();
        g2.setColor(corPrincipal);
        int tituloX = xTexto + iconeTam + 5;
        int tituloMaxW = Math.max(20, larguraUtil - iconeTam - 5 - espacoBadge);
        g2.drawString(truncarTexto(fmTitulo, getTitulo(), tituloMaxW),
                tituloX, yAtual + fmTitulo.getAscent());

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

        // Aviso prévio
        if (yAtual + 12 <= area.y + area.height - 4) {
            Font fonteDetalhe = g2.getFont().deriveFont(Font.PLAIN, 10.5f);
            g2.setFont(fonteDetalhe);
            FontMetrics fmDetalhe = g2.getFontMetrics();
            g2.setColor(corSecundaria);
            g2.drawString(truncarTexto(fmDetalhe, getResumoEspecifico(), larguraUtil),
                    xTexto, yAtual + fmDetalhe.getAscent());
        }
    }

    private void desenharIconeSino(Graphics2D g2, int x, int y, int tam, Color cor) {
        g2.setColor(cor);
        // Cúpula do sino
        g2.fill(new Arc2D.Float(x + 1, y + 1, tam - 2, tam - 2, 0, 180, Arc2D.CHORD));
        g2.fillRect(x + 1, y + tam / 2, tam - 2, 3);
        // Base e badalo
        g2.fillRect(x, y + tam - 3, tam, 2);
        g2.fillOval(x + tam / 2 - 1, y + tam - 1, 3, 2);
    }
}
