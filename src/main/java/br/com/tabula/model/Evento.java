package br.com.tabula.model;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Classe abstrata base para todos os compromissos da agenda Tabula.
 * Encapsula os dados comuns e define o contrato polimórfico de renderização visual.
 */
public abstract class Evento {

    public static final int DURACAO_MINIMA_MINUTOS = 15;
    protected static final int RAIO_BORDA = 8;
    protected static final int PADDING_X = 10;
    protected static final int PADDING_Y = 8;
    protected static final Color TINTA_PRINCIPAL = new Color(0x1D, 0x1A, 0x15);
    protected static final Color TINTA_SECUNDARIA = new Color(0x3B, 0x36, 0x2E);
    private static final DateTimeFormatter HORA_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private int id;
    private String titulo;
    private String descricao;
    private DiaSemana diaSemana;
    private LocalTime horaInicio;
    private int duracaoMinutos;
    private Importancia importancia;

    protected Evento(int id,
                     String titulo,
                     String descricao,
                     DiaSemana diaSemana,
                     LocalTime horaInicio,
                     int duracaoMinutos,
                     Importancia importancia) {
        this.id = id;
        setTitulo(titulo);
        setDescricao(descricao);
        setDiaSemana(diaSemana);
        setHorarioEDuracao(horaInicio, duracaoMinutos);
        setImportancia(importancia);
    }

    // --- Contrato polimórfico ---

    /**
     * Cor base que identifica visualmente o tipo do evento.
     */
    public abstract Color getCorBase();

    /**
     * Tipo do evento para filtragem e edição.
     */
    public abstract TipoEvento getTipo();

    /**
     * Texto curto exibido como identificador do tipo.
     */
    public abstract String getBadge();

    /**
     * Resumo legível do atributo específico da subclasse (exibido em tooltips e cartões).
     */
    public abstract String getResumoEspecifico();

    /**
     * Renderiza o cartão visual do evento na área informada.
     * Cada subclasse define sua cor, borda e detalhes específicos.
     */
    public abstract void desenharCartao(Graphics2D g2, Rectangle area, boolean hover);

    // --- Helpers de desenho compartilhados pelas subclasses ---

    /**
     * Desenha o corpo minimalista do cartão: cantos arredondados, preenchimento com
     * opacidade proporcional à {@link Importancia} e borda fina no mesmo matiz.
     */
    protected void desenharFundoPadrao(Graphics2D g2, Rectangle area, boolean hover, Stroke bordaStroke) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);

        float alpha = importancia.getAlpha();
        Color corBase = getCorBase();

        int x = area.x;
        int y = area.y;
        int w = Math.max(1, area.width - 1);
        int h = Math.max(1, area.height - 1);

        RoundRectangle2D.Float forma = new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1f, h - 1f, RAIO_BORDA, RAIO_BORDA);
        Composite originalComposite = g2.getComposite();
        Stroke originalStroke = g2.getStroke();

        // Preenchimento translúcido/sólido conforme a importância
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g2.setColor(corBase);
        g2.fill(forma);

        // Borda fina editorial (realçada no hover)
        float bordaAlpha = hover ? 0.95f : Math.min(0.85f, alpha + 0.30f);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, bordaAlpha));
        g2.setColor(hover ? TINTA_PRINCIPAL : corBase.darker());
        g2.setStroke(bordaStroke != null ? bordaStroke : new BasicStroke(hover ? 1.8f : 1.1f));
        g2.draw(forma);

        g2.setStroke(originalStroke);
        g2.setComposite(originalComposite);
    }

    /**
     * Cor principal do texto sobre o cartão (tinta escura editorial para alto contraste).
     */
    protected Color getCorTextoPrincipal() {
        return TINTA_PRINCIPAL;
    }

    /**
     * Cor secundária para duração, horário e metadados.
     */
    protected Color getCorTextoSecundario() {
        return TINTA_SECUNDARIA;
    }

    /**
     * Trunca um texto com reticências para caber na largura disponível.
     */
    protected String truncarTexto(FontMetrics fm, String texto, int maxLargura) {
        if (texto == null || maxLargura <= 0) {
            return "";
        }
        if (fm.stringWidth(texto) <= maxLargura) {
            return texto;
        }
        String sufixo = "...";
        int sufixoW = fm.stringWidth(sufixo);
        int limite = Math.max(0, maxLargura - sufixoW);
        int fim = texto.length();
        while (fim > 0 && fm.stringWidth(texto.substring(0, fim)) > limite) {
            fim--;
        }
        return texto.substring(0, fim).trim() + sufixo;
    }

    // --- Getters, setters e utilitários de tempo ---

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("O título do evento não pode ser vazio.");
        }
        this.titulo = titulo.trim();
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao == null ? "" : descricao.trim();
    }

    public DiaSemana getDiaSemana() {
        return diaSemana;
    }

    public void setDiaSemana(DiaSemana diaSemana) {
        this.diaSemana = Objects.requireNonNull(diaSemana, "O dia da semana é obrigatório.");
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public int getDuracaoMinutos() {
        return duracaoMinutos;
    }

    public void setHorarioEDuracao(LocalTime horaInicio, int duracaoMinutos) {
        Objects.requireNonNull(horaInicio, "A hora de início é obrigatória.");
        if (duracaoMinutos < DURACAO_MINIMA_MINUTOS) {
            throw new IllegalArgumentException(
                    "A duração mínima de um evento é de " + DURACAO_MINIMA_MINUTOS + " minutos.");
        }
        int minutoInicio = horaInicio.getHour() * 60 + horaInicio.getMinute();
        if (minutoInicio + duracaoMinutos > 24 * 60) {
            throw new IllegalArgumentException("O evento ultrapassa o limite do dia (24:00).");
        }
        this.horaInicio = horaInicio;
        this.duracaoMinutos = duracaoMinutos;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        setHorarioEDuracao(horaInicio, this.duracaoMinutos > 0 ? this.duracaoMinutos : DURACAO_MINIMA_MINUTOS);
    }

    public void setDuracaoMinutos(int duracaoMinutos) {
        setHorarioEDuracao(this.horaInicio, duracaoMinutos);
    }

    public Importancia getImportancia() {
        return importancia;
    }

    public void setImportancia(Importancia importancia) {
        this.importancia = Objects.requireNonNull(importancia, "A importância é obrigatória.");
    }

    public int getMinutoInicio() {
        return horaInicio.getHour() * 60 + horaInicio.getMinute();
    }

    public int getMinutoFim() {
        return getMinutoInicio() + duracaoMinutos;
    }

    /**
     * Retorna a duração em formato compacto, ex: "30m", "1h", "1h30", "2h".
     */
    public String getDuracaoCompacta() {
        int horas = duracaoMinutos / 60;
        int minutos = duracaoMinutos % 60;
        if (horas == 0) {
            return minutos + "m";
        }
        if (minutos == 0) {
            return horas + "h";
        }
        return String.format("%dh%02d", horas, minutos);
    }

    /**
     * Retorna o intervalo formatado, por exemplo "09:00 – 10:30".
     */
    public String getHorarioFormatado() {
        int fimMin = getMinutoFim();
        String fimTexto = fimMin == 24 * 60
                ? "24:00"
                : LocalTime.of(fimMin / 60, fimMin % 60).format(HORA_FMT);
        return horaInicio.format(HORA_FMT) + " – " + fimTexto;
    }

    /**
     * Linha compacta de duração e horário exibida nos cartões, ex: "1h30 · 10:00".
     */
    protected String getSubtituloCompacto() {
        return getDuracaoCompacta() + " · " + horaInicio.format(HORA_FMT);
    }

    protected Font derivarNegrito(Graphics2D g2, float tamanho) {
        return g2.getFont().deriveFont(Font.BOLD, tamanho);
    }

    protected Font derivarRegular(Graphics2D g2, float tamanho) {
        return g2.getFont().deriveFont(Font.PLAIN, tamanho);
    }
}
