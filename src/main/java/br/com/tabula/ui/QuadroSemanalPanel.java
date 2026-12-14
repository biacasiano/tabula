package br.com.tabula.ui;

import br.com.tabula.model.DiaSemana;
import br.com.tabula.model.Evento;
import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.JPanel;

/**
 * Painel principal estilo quadro branco: 7 colunas (Segunda a Domingo) e eixo vertical
 * de horários (07:00 às 22:00). Posiciona os cartões proporcionalmente à duração e
 * acomoda eventos sobrepostos lado a lado na mesma coluna.
 */
public class QuadroSemanalPanel extends JPanel {

    private static final int TOTAL_DIAS = DiaSemana.values().length;
    private static final int MINUTO_INICIO_GRADE = Tema.HORA_INICIO * 60;
    private static final int MINUTO_FIM_GRADE = Tema.HORA_FIM * 60;
    private static final int TOTAL_HORAS = Tema.HORA_FIM - Tema.HORA_INICIO;

    private final DiaSemana diaAtual = DiaSemana.fromDayOfWeek(LocalDate.now().getDayOfWeek());
    private final Consumer<Evento> onCartaoClicado;
    private final BiConsumer<DiaSemana, LocalTime> onDuploCliqueVazio;
    private final CabecalhoDiasPanel cabecalhoPanel;

    private List<Evento> eventos = List.of();
    private final List<CartaoEvento> cartoes = new ArrayList<>();

    public QuadroSemanalPanel(Consumer<Evento> onCartaoClicado,
                              BiConsumer<DiaSemana, LocalTime> onDuploCliqueVazio) {
        this.onCartaoClicado = onCartaoClicado;
        this.onDuploCliqueVazio = onDuploCliqueVazio;
        this.cabecalhoPanel = new CabecalhoDiasPanel();

        setLayout(null);
        setBackground(Tema.FUNDO_QUADRO);
        setOpaque(true);

        int alturaTotal = Tema.MARGEM_SUPERIOR_GRADE
                + TOTAL_HORAS * Tema.PIXELS_POR_HORA
                + Tema.MARGEM_INFERIOR_GRADE;
        setPreferredSize(new Dimension(1120, alturaTotal));

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && e.getButton() == MouseEvent.BUTTON1 && onDuploCliqueVazio != null) {
                    tratarDuploCliqueVazio(e.getX(), e.getY());
                }
            }
        });
    }

    /**
     * Retorna o cabeçalho fixo com os nomes dos dias da semana para usar no JScrollPane.
     */
    public JPanel getCabecalhoPanel() {
        return cabecalhoPanel;
    }

    /**
     * Atualiza a lista de eventos exibidos no quadro.
     */
    public void setEventos(List<Evento> novosEventos) {
        this.eventos = novosEventos == null ? List.of() : List.copyOf(novosEventos);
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
        revalidate();
        repaint();
    }

    @Override
    public void doLayout() {
        super.doLayout();
        posicionarCartoes();
        cabecalhoPanel.repaint();
    }

    private void posicionarCartoes() {
        int larguraDisponivel = Math.max(280, getWidth() - Tema.LARGURA_COLUNA_HORA);
        double larguraColuna = (double) larguraDisponivel / TOTAL_DIAS;

        // Agrupa cartões por dia para resolver eventuais sobreposições
        Map<DiaSemana, List<CartaoEvento>> porDia = new EnumMap<>(DiaSemana.class);
        for (CartaoEvento cartao : cartoes) {
            porDia.computeIfAbsent(cartao.getEvento().getDiaSemana(), d -> new ArrayList<>()).add(cartao);
        }

        for (Map.Entry<DiaSemana, List<CartaoEvento>> entry : porDia.entrySet()) {
            int indiceDia = entry.getKey().ordinal();
            List<CartaoEvento> listaDia = entry.getValue();
            listaDia.sort(Comparator
                    .comparingInt((CartaoEvento c) -> c.getEvento().getMinutoInicio())
                    .thenComparing(Comparator.comparingInt((CartaoEvento c) -> c.getEvento().getDuracaoMinutos()).reversed()));

            Map<CartaoEvento, PosicaoSubColuna> layoutDia = calcularSubColunas(listaDia);

            double xBaseDia = Tema.LARGURA_COLUNA_HORA + indiceDia * larguraColuna;
            for (CartaoEvento cartao : listaDia) {
                Evento ev = cartao.getEvento();
                PosicaoSubColuna pos = layoutDia.get(cartao);

                double larguraSub = larguraColuna / pos.totalSubColunas;
                int x = (int) Math.round(xBaseDia + pos.indiceSubColuna * larguraSub) + Tema.MARGEM_CARTAO;
                int w = Math.max(24, (int) Math.round(larguraSub) - Tema.MARGEM_CARTAO * 2);

                int minInicioVisivel = Math.max(MINUTO_INICIO_GRADE, ev.getMinutoInicio());
                int minFimVisivel = Math.min(MINUTO_FIM_GRADE, ev.getMinutoFim());
                int y = minutoParaY(minInicioVisivel);
                int alturaBruta = minutoParaY(minFimVisivel) - y;
                int h = Math.max(24, alturaBruta - 2);

                cartao.setBounds(x, y + 1, w, h);
            }
        }
    }

    /**
     * Divide eventos sobrepostos do mesmo dia em subcolunas lado a lado (estilo agenda moderna).
     */
    private Map<CartaoEvento, PosicaoSubColuna> calcularSubColunas(List<CartaoEvento> listaDia) {
        Map<CartaoEvento, PosicaoSubColuna> resultado = new HashMap<>();
        List<CartaoEvento> grupoAtual = new ArrayList<>();
        int fimGrupo = -1;

        for (CartaoEvento cartao : listaDia) {
            Evento ev = cartao.getEvento();
            if (grupoAtual.isEmpty() || ev.getMinutoInicio() < fimGrupo) {
                grupoAtual.add(cartao);
                fimGrupo = Math.max(fimGrupo, ev.getMinutoFim());
            } else {
                atribuirSubColunasDoGrupo(grupoAtual, resultado);
                grupoAtual = new ArrayList<>();
                grupoAtual.add(cartao);
                fimGrupo = ev.getMinutoFim();
            }
        }
        if (!grupoAtual.isEmpty()) {
            atribuirSubColunasDoGrupo(grupoAtual, resultado);
        }
        return resultado;
    }

    private void atribuirSubColunasDoGrupo(List<CartaoEvento> grupo,
                                           Map<CartaoEvento, PosicaoSubColuna> destino) {
        List<Integer> fimPorColuna = new ArrayList<>();
        Map<CartaoEvento, Integer> colunaAtribuida = new HashMap<>();

        for (CartaoEvento cartao : grupo) {
            int inicio = cartao.getEvento().getMinutoInicio();
            int colunaLivre = -1;
            for (int i = 0; i < fimPorColuna.size(); i++) {
                if (fimPorColuna.get(i) <= inicio) {
                    colunaLivre = i;
                    break;
                }
            }
            if (colunaLivre == -1) {
                colunaLivre = fimPorColuna.size();
                fimPorColuna.add(cartao.getEvento().getMinutoFim());
            } else {
                fimPorColuna.set(colunaLivre, cartao.getEvento().getMinutoFim());
            }
            colunaAtribuida.put(cartao, colunaLivre);
        }

        int totalColunas = Math.max(1, fimPorColuna.size());
        for (CartaoEvento cartao : grupo) {
            destino.put(cartao, new PosicaoSubColuna(colunaAtribuida.get(cartao), totalColunas));
        }
    }

    private int minutoParaY(int minutoDoDia) {
        double pixelsPorMinuto = Tema.PIXELS_POR_HORA / 60.0;
        return Tema.MARGEM_SUPERIOR_GRADE + (int) Math.round((minutoDoDia - MINUTO_INICIO_GRADE) * pixelsPorMinuto);
    }

    private void tratarDuploCliqueVazio(int x, int y) {
        if (x < Tema.LARGURA_COLUNA_HORA) {
            return;
        }
        int larguraDisponivel = Math.max(1, getWidth() - Tema.LARGURA_COLUNA_HORA);
        double larguraColuna = (double) larguraDisponivel / TOTAL_DIAS;
        int indiceDia = Math.min(TOTAL_DIAS - 1, Math.max(0, (int) ((x - Tema.LARGURA_COLUNA_HORA) / larguraColuna)));

        double pixelsPorMinuto = Tema.PIXELS_POR_HORA / 60.0;
        int minutosDesdeInicio = (int) Math.round((y - Tema.MARGEM_SUPERIOR_GRADE) / pixelsPorMinuto);
        int minutoBruto = MINUTO_INICIO_GRADE + Math.max(0, minutosDesdeInicio);
        // Arredonda para múltiplos de 30 minutos dentro da faixa da grade
        int minutoArredondado = (minutoBruto / 30) * 30;
        minutoArredondado = Math.max(MINUTO_INICIO_GRADE, Math.min(MINUTO_FIM_GRADE - 30, minutoArredondado));

        LocalTime hora = LocalTime.of(minutoArredondado / 60, minutoArredondado % 60);
        onDuploCliqueVazio.accept(DiaSemana.values()[indiceDia], hora);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

            int largura = getWidth();
            int altura = getHeight();
            int larguraGrade = Math.max(1, largura - Tema.LARGURA_COLUNA_HORA);
            double larguraColuna = (double) larguraGrade / TOTAL_DIAS;

            // Fundo suave na coluna do dia atual
            int xHoje = (int) Math.round(Tema.LARGURA_COLUNA_HORA + diaAtual.ordinal() * larguraColuna);
            int wHoje = (int) Math.round(larguraColuna);
            g2.setColor(Tema.FUNDO_DIA_ATUAL_COLUNA);
            g2.fillRect(xHoje, 0, wHoje, altura);

            // Linhas horizontais (hora cheia sólida + meia hora pontilhada) e rótulos de horário
            Stroke strokeSolido = new BasicStroke(1.0f);
            Stroke strokeMeiaHora = new BasicStroke(
                    1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    1.0f, new float[]{3.0f, 4.0f}, 0.0f);

            g2.setFont(Tema.fonteBase(11.5f));
            FontMetrics fmHora = g2.getFontMetrics();

            for (int h = Tema.HORA_INICIO; h <= Tema.HORA_FIM; h++) {
                int y = minutoParaY(h * 60);

                // Rótulo do horário à esquerda
                String rotulo = String.format("%02d:00", h);
                int textoW = fmHora.stringWidth(rotulo);
                g2.setColor(Tema.TEXTO_SECUNDARIO);
                g2.drawString(rotulo, Tema.LARGURA_COLUNA_HORA - textoW - 10, y + fmHora.getAscent() / 2 - 1);

                // Linha sólida da hora cheia
                g2.setStroke(strokeSolido);
                g2.setColor(Tema.LINHA_HORA);
                g2.drawLine(Tema.LARGURA_COLUNA_HORA, y, largura, y);

                // Linha pontilhada da meia hora
                if (h < Tema.HORA_FIM) {
                    int yMeia = minutoParaY(h * 60 + 30);
                    g2.setStroke(strokeMeiaHora);
                    g2.setColor(Tema.LINHA_MEIA_HORA);
                    g2.drawLine(Tema.LARGURA_COLUNA_HORA, yMeia, largura, yMeia);
                }
            }

            // Divisórias verticais entre os dias
            g2.setStroke(strokeSolido);
            g2.setColor(Tema.LINHA_COLUNA);
            for (int i = 0; i <= TOTAL_DIAS; i++) {
                int x = (int) Math.round(Tema.LARGURA_COLUNA_HORA + i * larguraColuna);
                g2.drawLine(x, 0, x, altura);
            }

            // Indicador sutil do horário atual (se estiver dentro de 07:00–22:00)
            LocalTime agora = LocalTime.now();
            int minutoAgora = agora.getHour() * 60 + agora.getMinute();
            if (minutoAgora >= MINUTO_INICIO_GRADE && minutoAgora <= MINUTO_FIM_GRADE) {
                int yAgora = minutoParaY(minutoAgora);
                g2.setColor(Tema.LINHA_AGORA);
                g2.setStroke(new BasicStroke(1.6f));
                g2.drawLine(xHoje, yAgora, xHoje + wHoje, yAgora);
                g2.fillOval(xHoje - 4, yAgora - 4, 8, 8);
            }
        } finally {
            g2.dispose();
        }
    }

    private record PosicaoSubColuna(int indiceSubColuna, int totalSubColunas) {
    }

    /**
     * Cabeçalho fixo com os 7 dias da semana alinhados às colunas do quadro.
     */
    private class CabecalhoDiasPanel extends JPanel {

        CabecalhoDiasPanel() {
            setPreferredSize(new Dimension(1120, Tema.ALTURA_CABECALHO));
            setBackground(Tema.FUNDO_CABECALHO);
            setOpaque(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

                int largura = getWidth();
                int altura = getHeight();
                int larguraGrade = Math.max(1, largura - Tema.LARGURA_COLUNA_HORA);
                double larguraColuna = (double) larguraGrade / TOTAL_DIAS;

                // Rótulo "Hora" no canto superior esquerdo
                g2.setFont(Tema.fonteBase(11f));
                g2.setColor(Tema.TEXTO_SECUNDARIO);
                FontMetrics fmGutter = g2.getFontMetrics();
                String rotuloHora = "Hora";
                g2.drawString(rotuloHora,
                        (Tema.LARGURA_COLUNA_HORA - fmGutter.stringWidth(rotuloHora)) / 2,
                        (altura + fmGutter.getAscent()) / 2 - 2);

                DiaSemana[] dias = DiaSemana.values();
                for (int i = 0; i < TOTAL_DIAS; i++) {
                    DiaSemana dia = dias[i];
                    int x = (int) Math.round(Tema.LARGURA_COLUNA_HORA + i * larguraColuna);
                    int w = (int) Math.round(larguraColuna);
                    boolean ehHoje = dia == diaAtual;

                    if (ehHoje) {
                        g2.setColor(Tema.FUNDO_DIA_ATUAL_CABECALHO);
                        g2.fillRect(x, 0, w, altura);
                        g2.setColor(Tema.DESTAQUE_PRIMARIO);
                        g2.fillRect(x, altura - 3, w, 3);
                    }

                    // Nome completo ou abreviação conforme largura disponível
                    g2.setFont(ehHoje ? Tema.fonteNegrito(13f) : Tema.fonteNegrito(12.5f));
                    FontMetrics fm = g2.getFontMetrics();
                    String textoDia = larguraColuna >= 115 ? dia.getNome() : dia.getAbreviacao();
                    g2.setColor(ehHoje ? Tema.DESTAQUE_PRIMARIO : Tema.TEXTO_PRINCIPAL);
                    int textoX = x + (w - fm.stringWidth(textoDia)) / 2;
                    int textoY = (altura + fm.getAscent()) / 2 - 2;
                    g2.drawString(textoDia, textoX, textoY);

                    // Divisória vertical
                    g2.setColor(Tema.LINHA_COLUNA);
                    g2.drawLine(x, 0, x, altura);
                }

                // Borda inferior do cabeçalho
                g2.setColor(Tema.BORDA_SUTIL);
                g2.drawLine(0, altura - 1, largura, altura - 1);
            } finally {
                g2.dispose();
            }
        }
    }
}
