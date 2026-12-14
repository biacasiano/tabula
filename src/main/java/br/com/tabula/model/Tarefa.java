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

    public static final Color COR_BASE = new Color(0x72, 0xC8, 0x87);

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
        return concluida ? "concluída" : "tarefa";
    }

    @Override
    public String getResumoEspecifico() {
        return concluida ? "Status: Concluída" : "Status: Pendente";
    }

    @Override
    public void desenharCartao(Graphics2D g2, Rectangle area, boolean hover) {
        desenharFundoPadrao(g2, area, hover, new BasicStroke(hover ? 1.8f : 1.1f));

        int xTexto = area.x + PADDING_X;
        int larguraUtil = area.width - (PADDING_X * 2);
        int yAtual = area.y + PADDING_Y;

        // Pequeno checkbox vetorial alinhado ao título
        int boxTam = 10;
        desenharCheckbox(g2, xTexto, yAtual + 2, boxTam, getCorTextoPrincipal());

        Font fonteBase = derivarNegrito(g2, 12.5f);
        Font fonteTitulo = fonteBase;
        if (concluida) {
            Map<TextAttribute, Object> attrs = new HashMap<>(fonteBase.getAttributes());
            attrs.put(TextAttribute.STRIKETHROUGH, TextAttribute.STRIKETHROUGH_ON);
            fonteTitulo = fonteBase.deriveFont(attrs);
        }
        g2.setFont(fonteTitulo);
        FontMetrics fmTitulo = g2.getFontMetrics();
        g2.setColor(concluida ? getCorTextoSecundario() : getCorTextoPrincipal());

        int tituloX = xTexto + boxTam + 6;
        int tituloMaxW = Math.max(20, larguraUtil - boxTam - 6);
        g2.drawString(truncarTexto(fmTitulo, getTitulo(), tituloMaxW),
                tituloX, yAtual + fmTitulo.getAscent());
        yAtual += fmTitulo.getHeight() + 2;

        // Restaura fonte sem tachado para os metadados
        g2.setFont(fonteBase);

        // Duração compacta + hora de início
        if (yAtual + 12 <= area.y + area.height - 4) {
            g2.setFont(derivarRegular(g2, 11f));
            FontMetrics fmMeta = g2.getFontMetrics();
            g2.setColor(getCorTextoSecundario());
            g2.drawString(truncarTexto(fmMeta, getSubtituloCompacto(), larguraUtil),
                    xTexto, yAtual + fmMeta.getAscent());
            yAtual += fmMeta.getHeight() + 4;
        }

        // Descrição curta se houver espaço
        if (!getDescricao().isEmpty() && yAtual + 12 <= area.y + area.height - 6) {
            g2.setFont(derivarRegular(g2, 10.5f));
            FontMetrics fmDetalhe = g2.getFontMetrics();
            g2.setColor(getCorTextoSecundario());
            g2.drawString(truncarTexto(fmDetalhe, getDescricao(), larguraUtil),
                    xTexto, yAtual + fmDetalhe.getAscent());
        }
    }

    private void desenharCheckbox(Graphics2D g2, int x, int y, int tam, Color cor) {
        Stroke anterior = g2.getStroke();
        g2.setColor(cor);
        g2.setStroke(new BasicStroke(1.3f));
        g2.draw(new RoundRectangle2D.Float(x, y, tam, tam, 2, 2));
        if (concluida) {
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 2, y + tam / 2, x + tam / 2 - 1, y + tam - 2);
            g2.drawLine(x + tam / 2 - 1, y + tam - 2, x + tam - 2, y + 2);
        }
        g2.setStroke(anterior);
    }
}
