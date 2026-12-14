package br.com.tabula.ui;

import br.com.tabula.model.Evento;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.JComponent;

/**
 * Componente visual de um cartão na agenda.
 * Delega o desenho ao método polimórfico {@link Evento#desenharCartao(Graphics2D, Rectangle, boolean)}.
 */
public class CartaoEvento extends JComponent {

    private final Evento evento;
    private boolean hover;

    public CartaoEvento(Evento evento, Consumer<Evento> onClick) {
        this.evento = Objects.requireNonNull(evento, "Evento não pode ser nulo.");
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(Tema.fonteBase(12f));
        setToolTipText(montarTooltip(evento));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hover = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON1 && onClick != null) {
                    onClick.accept(evento);
                }
            }
        });
    }

    public Evento getEvento() {
        return evento;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            evento.desenharCartao(g2, new Rectangle(0, 0, getWidth(), getHeight()), hover);
        } finally {
            g2.dispose();
        }
    }

    private static String montarTooltip(Evento e) {
        int opacidadePct = Math.round(e.getImportancia().getAlpha() * 100);
        StringBuilder sb = new StringBuilder("<html><body style='width:240px; padding:4px;'>");
        sb.append("<b>").append(escaparHtml(e.getTitulo())).append("</b><br/>");
        sb.append("<span style='color:#475569;'>")
                .append(escaparHtml(e.getTipo().getRotulo()))
                .append(" • ")
                .append(escaparHtml(e.getDiaSemana().getNome()))
                .append(", ")
                .append(escaparHtml(e.getHorarioFormatado()))
                .append("</span><br/>");
        sb.append("Importância: <b>").append(escaparHtml(e.getImportancia().getRotulo()))
                .append("</b> (").append(opacidadePct).append("%)<br/>");
        sb.append(escaparHtml(e.getResumoEspecifico()));
        if (!e.getDescricao().isEmpty()) {
            sb.append("<br/><br/><i>").append(escaparHtml(e.getDescricao())).append("</i>");
        }
        sb.append("<br/><br/><span style='color:#64748B;'>Clique para editar ou remover</span>");
        sb.append("</body></html>");
        return sb.toString();
    }

    private static String escaparHtml(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
