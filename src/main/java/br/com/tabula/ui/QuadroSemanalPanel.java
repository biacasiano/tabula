package br.com.tabula.ui;

import br.com.tabula.model.DiaSemana;
import br.com.tabula.model.Evento;
import br.com.tabula.model.Importancia;
import br.com.tabula.model.Lembrete;
import br.com.tabula.model.Reuniao;
import br.com.tabula.model.Tarefa;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.JPanel;

/**
 * Quadro branco semanal minimalista (seg a dom), inspirado no estilo editorial:
 * cartões empilhados por dia em ordem de horário com altura proporcional à duração
 * e legenda integrada de cores e transparências no rodapé.
 */
public class QuadroSemanalPanel extends JPanel {

    private static final int TOTAL_DIAS = DiaSemana.values().length;
    private static final int MARGEM_EXTERNA_X = 24;
    private static final int MARGEM_EXTERNA_TOP = 4;
    private static final int MARGEM_EXTERNA_BOTTOM = 20;
    private static final int PADDING_QUADRO = 22;
    private static final int ALTURA_TOPO_QUADRO = 66;
    private static final int ALTURA_RODAPE_QUADRO = 66;
    private static final int GAP_COLUNA = 10;
    private static final int GAP_CARTAO = 8;
    private static final float PIXELS_POR_MINUTO = 1.15f;
    private static final int ALTURA_MINIMA_CARTAO = 48;
    private static final int ALTURA_MINIMA_CONTEUDO = 380;

    private final DiaSemana diaAtual = DiaSemana.fromDayOfWeek(LocalDate.now().getDayOfWeek());
    private final Consumer<Evento> onCartaoClicado;
    private final BiConsumer<DiaSemana, LocalTime> onDuploCliqueColuna;

    private List<Evento> eventos = List.of();
    private final List<CartaoEvento> cartoes = new ArrayList<>();
    private int totalCadastrados;
    private int alturaConteudo = ALTURA_MINIMA_CONTEUDO;

    public QuadroSemanalPanel(Consumer<Evento> onCartaoClicado,
                              BiConsumer<DiaSemana, LocalTime> onDuploCliqueColuna) {
        this.onCartaoClicado = onCartaoClicado;
        this.onDuploCliqueColuna = onDuploCliqueColuna;

        setLayout(null);
        setBackground(Tema.FUNDO_PAPEL);
        setOpaque(true);
        atualizarTamanhoPreferido();

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && e.getButton() == MouseEvent.BUTTON1 && onDuploCliqueColuna != null) {
                    tratarDuploClique(e.getX(), e.getY());
                }
            }
        });
    }

    /**
     * Atualiza os eventos exibidos e o contador total.
     */
    public void setEventos(List<Evento> novosEventos, int totalCadastrados) {
        this.eventos = novosEventos == null ? List.of() : List.copyOf(novosEventos);
        this.totalCadastrados = totalCadastrados;
        reconstruirCartoes();
    }

    private void reconstruirCartoes() {
        removeAll();
        cartoes.clear();
        for (Evento evento : eventos) {
            CartaoEvento cartao = new CartaoEvento(evento, onCartaoClicado);
            cartoes.add(cartao);
            add(cartao);
        }
        posicionarCartoes();
        atualizarTamanhoPreferido();
        revalidate();
        repaint();
    }

    @Override
    public void doLayout() {
        super.doLayout();
        posicionarCartoes();
    }

    private void posicionarCartoes() {
        int larguraQuadro = Math.max(600, getWidth() - MARGEM_EXTERNA_X * 2);
        int larguraInterna = larguraQuadro - PADDING_QUADRO * 2;
        double larguraColuna = (double) (larguraInterna - GAP_COLUNA * (TOTAL_DIAS - 1)) / TOTAL_DIAS;

        int xInicioColunas = MARGEM_EXTERNA_X + PADDING_QUADRO;
        int yInicioCartoes = MARGEM_EXTERNA_TOP + PADDING_QUADRO + ALTURA_TOPO_QUADRO;

        Map<DiaSemana, List<CartaoEvento>> porDia = new EnumMap<>(DiaSemana.class);
        for (CartaoEvento cartao : cartoes) {
            porDia.computeIfAbsent(cartao.getEvento().getDiaSemana(), d -> new ArrayList<>()).add(cartao);
        }

        int maiorAlturaColuna = 0;

        for (DiaSemana dia : DiaSemana.values()) {
            List<CartaoEvento> listaDia = porDia.get(dia);
            if (listaDia == null || listaDia.isEmpty()) {
                continue;
            }
            listaDia.sort(Comparator
                    .comparing(c -> c.getEvento().getHoraInicio()));

            int xCol = (int) Math.round(xInicioColunas + dia.ordinal() * (larguraColuna + GAP_COLUNA));
            int wCol = Math.max(60, (int) Math.round(larguraColuna));
            int yAtual = yInicioCartoes;

            for (CartaoEvento cartao : listaDia) {
                int altura = calcularAlturaCartao(cartao.getEvento().getDuracaoMinutos());
                cartao.setBounds(xCol, yAtual, wCol, altura);
                yAtual += altura + GAP_CARTAO;
            }

            int alturaUsada = yAtual - yInicioCartoes;
            if (alturaUsada > maiorAlturaColuna) {
                maiorAlturaColuna = alturaUsada;
            }
        }

        alturaConteudo = Math.max(ALTURA_MINIMA_CONTEUDO, maiorAlturaColuna + 16);
    }

    private int calcularAlturaCartao(int duracaoMinutos) {
        return Math.max(ALTURA_MINIMA_CARTAO, Math.round(duracaoMinutos * PIXELS_POR_MINUTO));
    }

    private void atualizarTamanhoPreferido() {
        int alturaTotal = MARGEM_EXTERNA_TOP
                + PADDING_QUADRO * 2
                + ALTURA_TOPO_QUADRO
                + alturaConteudo
                + ALTURA_RODAPE_QUADRO
                + MARGEM_EXTERNA_BOTTOM;
        setPreferredSize(new Dimension(1120, alturaTotal));
    }

    private void tratarDuploClique(int x, int y) {
        int xInicio = MARGEM_EXTERNA_X + PADDING_QUADRO;
        int larguraQuadro = Math.max(600, getWidth() - MARGEM_EXTERNA_X * 2);
        int larguraInterna = larguraQuadro - PADDING_QUADRO * 2;
        int yInicio = MARGEM_EXTERNA_TOP + PADDING_QUADRO + ALTURA_TOPO_QUADRO - 24;
        int yFim = yInicio + alturaConteudo + 24;

        if (x < xInicio || x > xInicio + larguraInterna || y < yInicio || y > yFim) {
            return;
        }
        double passo = (double) (larguraInterna + GAP_COLUNA) / TOTAL_DIAS;
        int indiceDia = Math.min(TOTAL_DIAS - 1, Math.max(0, (int) ((x - xInicio) / passo)));
        onDuploCliqueColuna.accept(DiaSemana.values()[indiceDia], LocalTime.of(9, 0));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

            int xQuadro = MARGEM_EXTERNA_X;
            int yQuadro = MARGEM_EXTERNA_TOP;
            int wQuadro = Math.max(600, getWidth() - MARGEM_EXTERNA_X * 2);
            int hQuadro = Math.max(
                    PADDING_QUADRO * 2 + ALTURA_TOPO_QUADRO + alturaConteudo + ALTURA_RODAPE_QUADRO,
                    getHeight() - MARGEM_EXTERNA_TOP - MARGEM_EXTERNA_BOTTOM
            );

            // Container arredondado do quadro branco
            RoundRectangle2D.Float quadro = new RoundRectangle2D.Float(xQuadro, yQuadro, wQuadro - 1, hQuadro - 1, 12, 12);
            g2.setColor(Tema.FUNDO_QUADRO);
            g2.fill(quadro);
            g2.setColor(Tema.BORDA);
            g2.setStroke(new BasicStroke(1.1f));
            g2.draw(quadro);

            int xInterno = xQuadro + PADDING_QUADRO;
            int wInterno = wQuadro - PADDING_QUADRO * 2;
            int yInterno = yQuadro + PADDING_QUADRO;

            // Linha superior discreta: "semana · segunda a domingo" e contador/dica
            g2.setFont(Tema.fonteBase(12f));
            g2.setColor(Tema.TEXTO_SECUNDARIO);
            FontMetrics fmTopo = g2.getFontMetrics();
            g2.drawString("semana · segunda a domingo", xInterno, yInterno + fmTopo.getAscent());

            String textoDireita = formatarContador() + " · duplo clique na coluna para criar";
            int wDireita = fmTopo.stringWidth(textoDireita);
            if (wInterno - wDireita > 240) {
                g2.drawString(textoDireita, xInterno + wInterno - wDireita, yInterno + fmTopo.getAscent());
            }

            // Cabeçalhos das 7 colunas (seg a dom) com linha divisória fina abaixo
            double larguraColuna = (double) (wInterno - GAP_COLUNA * (TOTAL_DIAS - 1)) / TOTAL_DIAS;
            int yCabecalhoDia = yInterno + 32;
            int yLinhaDia = yCabecalhoDia + 18;
            int yTopoRodape = yQuadro + hQuadro - PADDING_QUADRO - ALTURA_RODAPE_QUADRO + 8;

            DiaSemana[] dias = DiaSemana.values();
            for (int i = 0; i < TOTAL_DIAS; i++) {
                DiaSemana dia = dias[i];
                int xCol = (int) Math.round(xInterno + i * (larguraColuna + GAP_COLUNA));
                int wCol = (int) Math.round(larguraColuna);
                boolean ehHoje = dia == diaAtual;

                // Fundo bem sutil na coluna do dia atual
                if (ehHoje) {
                    g2.setColor(Tema.FUNDO_COLUNA_HOJE);
                    g2.fill(new RoundRectangle2D.Float(xCol - 3, yLinhaDia + 4, wCol + 6,
                            Math.max(40, yTopoRodape - yLinhaDia - 14), 8, 8));
                }

                String rotuloDia = dia.getAbreviacao().toLowerCase() + (ehHoje ? " •" : "");
                g2.setFont(ehHoje ? Tema.fonteNegrito(12.5f) : Tema.fonteBase(12.5f));
                g2.setColor(ehHoje ? Tema.TEXTO_PRINCIPAL : Tema.TEXTO_SECUNDARIO);
                g2.drawString(rotuloDia, xCol, yCabecalhoDia + g2.getFontMetrics().getAscent());

                // Linha horizontal fina sob cada coluna (estilo do mockup)
                g2.setColor(Tema.BORDA);
                g2.setStroke(new BasicStroke(1.0f));
                g2.drawLine(xCol, yLinhaDia, xCol + wCol, yLinhaDia);
            }

            // Mensagem suave se o filtro não encontrar nenhum evento
            if (eventos.isEmpty()) {
                g2.setFont(Tema.fonteBase(13f));
                g2.setColor(Tema.TEXTO_SECUNDARIO);
                String vazio = "nenhum evento encontrado para este filtro.";
                int vw = g2.getFontMetrics().stringWidth(vazio);
                int centroY = (yLinhaDia + yTopoRodape) / 2;
                g2.drawString(vazio, xInterno + (wInterno - vw) / 2, centroY);
            }

            // Rodapé integrado dentro do quadro (legenda de cores + opacidades)
            desenharRodapeLegenda(g2, xInterno, yTopoRodape, wInterno);
        } finally {
            g2.dispose();
        }
    }

    private void desenharRodapeLegenda(Graphics2D g2, int x, int y, int largura) {
        // Linha divisória bem sutil acima do rodapé
        g2.setColor(Tema.BORDA);
        g2.setStroke(new BasicStroke(0.9f));
        g2.drawLine(x, y, x + largura, y);

        int yLinha1 = y + 16;
        int quad = 12;

        g2.setFont(Tema.fonteBase(11.5f));
        FontMetrics fm = g2.getFontMetrics();

        // Esquerda: legenda de tipos (cores)
        int cx = x;
        cx = desenharItemLegenda(g2, fm, cx, yLinha1, quad, Reuniao.COR_BASE, 1.0f, "reunião") + 16;
        cx = desenharItemLegenda(g2, fm, cx, yLinha1, quad, Tarefa.COR_BASE, 1.0f, "tarefa") + 16;
        desenharItemLegenda(g2, fm, cx, yLinha1, quad, Lembrete.COR_BASE, 1.0f, "lembrete");

        // Direita: legenda de importância (transparência)
        Importancia[] ordem = {Importancia.URGENTE, Importancia.ALTA, Importancia.MEDIA, Importancia.BAIXA};
        int larguraDireita = 0;
        for (int i = 0; i < ordem.length; i++) {
            larguraDireita += quad + 6 + fm.stringWidth(ordem[i].getRotulo().toLowerCase());
            if (i < ordem.length - 1) {
                larguraDireita += 14;
            }
        }
        int rx = x + largura - larguraDireita;
        if (rx > x + 280) {
            for (Importancia imp : ordem) {
                rx = desenharItemLegenda(g2, fm, rx, yLinha1, quad,
                        Reuniao.COR_BASE, imp.getAlpha(), imp.getRotulo().toLowerCase()) + 14;
            }
        }

        // Linha inferior explicativa
        g2.setFont(Tema.fonteBase(11f));
        g2.setColor(Tema.TEXTO_SECUNDARIO);
        g2.drawString("cor = tipo · transparência = importância · altura = duração",
                x, yLinha1 + quad + 19);
    }

    private int desenharItemLegenda(Graphics2D g2, FontMetrics fm, int x, int y, int quad,
                                    Color cor, float alpha, String rotulo) {
        Composite anterior = g2.getComposite();
        RoundRectangle2D.Float box = new RoundRectangle2D.Float(x, y, quad, quad, 3, 3);

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g2.setColor(cor);
        g2.fill(box);

        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(0.85f, alpha + 0.30f)));
        g2.setColor(cor.darker());
        g2.setStroke(new BasicStroke(1.0f));
        g2.draw(box);

        g2.setComposite(anterior);
        g2.setColor(Tema.TEXTO_SECUNDARIO);
        g2.drawString(rotulo, x + quad + 6, y + quad - 1);

        return x + quad + 6 + fm.stringWidth(rotulo);
    }

    private String formatarContador() {
        int exibidos = eventos.size();
        if (exibidos == totalCadastrados) {
            return totalCadastrados == 1 ? "1 evento" : totalCadastrados + " eventos";
        }
        return exibidos + " de " + totalCadastrados + " eventos";
    }
}
