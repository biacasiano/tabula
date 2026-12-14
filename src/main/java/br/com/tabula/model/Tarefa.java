package br.com.tabula.model;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.font.TextAttribute;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Evento do tipo Tarefa, com indicação de conclusão.
 */
public class Tarefa extends Evento {

    public static final Color COR_BASE = new Color(0x10, 0xB9, 0x81);

    private boolean concluida;

    public Tarefa(int id,
                  String titulo,
                  String descricao,
                  DiaSemana diaSemana,
                  LocalTime horaInicio,
                  int duracaoMinutos,
                  Importancia importancia,
                  boolean concluida) {
        super(id, titulo, descricao, diaSemana, horaInicio, duracaoMinutos, importancia);
        this.concluida = concluida;
    }

    public boolean isConcluida() {
        return concluida;
    }

    public void setConcluida(boolean concluida) {
        this.concluida = concluida;
    }

    @Override
    public Color getCorBase() {
        return COR_BASE;
    }

    @Override
    public TipoEvento getTipo() {
        return TipoEvento.TAREFA;
    }

    @Override
    public String getBadge() {
        return concluida ? "CONCLUÍDA" : "TAREFA";
    }

    @Override
    public String getResumoEspecifico() {
        return concluida ? "Status: Concluída" : "Status: Pendente";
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

        // Checkbox vetorial
        int boxTam = 11;
        desenharCheckbox(g2, xTexto, yAtual + 2, boxTam, corPrincipal);

        int espacoBadge = 0;
        if (mostraBadge) {
            desenharBadge(g2, area.x + area.width - 8, yAtual, getBadge(), corPrincipal);
            espacoBadge = concluida ? 72 : 56;
        }

        // Título (riscado se concluída)
        Font fonteBase = g2.getFont().deriveFont(Font.BOLD, compacto ? 11.5f : 12.5f);
        Font fonteTitulo = fonteBase;
        if (concluida) {
            Map<TextAttribute, Object> attrs = new HashMap<>(fonteBase.getAttributes());
            attrs.put(TextAttribute.STRIKETHROUGH, TextAttribute.STRIKETHROUGH_ON);
            fonteTitulo = fonteBase.deriveFont(attrs);
        }
        g2.setFont(fonteTitulo);
        FontMetrics fmTitulo = g2.getFontMetrics();
        g2.setColor(concluida ? corSecundaria : corPrincipal);
        int tituloX = xTexto + boxTam + 6;
        int tituloMaxW = Math.max(20, larguraUtil - boxTam - 6 - espacoBadge);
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

        // Descrição resumida se houver espaço vertical
        if (!getDescricao().isEmpty() && yAtual + 12 <= area.y + area.height - 4) {
            Font fonteDetalhe = g2.getFont().deriveFont(Font.PLAIN, 10.5f);
            g2.setFont(fonteDetalhe);
            FontMetrics fmDetalhe = g2.getFontMetrics();
            g2.setColor(corSecundaria);
            g2.drawString(truncarTexto(fmDetalhe, getDescricao(), larguraUtil),
                    xTexto, yAtual + fmDetalhe.getAscent());
        }
    }

    private void desenharCheckbox(Graphics2D g2, int x, int y, int tam, Color cor) {
        Stroke anterior = g2.getStroke();
        g2.setColor(cor);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(new RoundRectangle2D.Float(x, y, tam, tam, 3, 3));
        if (concluida) {
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + tam / 2, x + tam / 2 - 1, y + tam - 3);
            g2.drawLine(x + tam / 2 - 1, y + tam - 3, x + tam - 2, y + 3);
        }
        g2.setStroke(anterior);
    }
}
