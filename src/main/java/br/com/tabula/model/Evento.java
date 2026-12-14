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
import java.awt.Shape;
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
    protected static final int RAIO_BORDA = 12;
    protected static final int PADDING_X = 10;
    protected static final int PADDING_Y = 6;
    private static final Color FUNDO_QUADRO_REF = new Color(0xFA, 0xFA, 0xF7);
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
     * Texto curto exibido como badge no cartão.
     */
    public abstract String getBadge();

    /**
     * Resumo legível do atributo específico da subclasse (exibido em tooltips).
     */
    public abstract String getResumoEspecifico();

    /**
     * Renderiza o cartão visual do evento na área informada.
     * Cada subclasse define seu próprio visual (cor, ícone, badge, borda e detalhes).
     */
    public abstract void desenharCartao(Graphics2D g2, Rectangle area, boolean hover);

    // --- Helpers de desenho compartilhados pelas subclasses ---

    /**
     * Desenha o corpo do cartão com cantos arredondados, sombra suave, barra lateral
     * de destaque e opacidade proporcional à {@link Importancia}.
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

        RoundRectangle2D.Float forma = new RoundRectangle2D.Float(x, y, w, h, RAIO_BORDA, RAIO_BORDA);
        Composite originalComposite = g2.getComposite();
        Shape originalClip = g2.getClip();

        // Sombra sutil sob o cartão
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, hover ? 0.14f : 0.08f));
        g2.setColor(Color.BLACK);
        g2.fill(new RoundRectangle2D.Float(x + 1, y + 2, w, h, RAIO_BORDA, RAIO_BORDA));

        // Preenchimento com alpha da importância
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g2.setColor(corBase);
        g2.fill(forma);

        // Faixa lateral esquerda ligeiramente mais saturada para nitidez
        g2.clip(forma);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.min(1.0f, alpha + 0.25f)));
        g2.setColor(corBase.darker());
        g2.fillRect(x, y, 4, h);
        g2.setClip(originalClip);

        // Borda arredondada (realçada no hover)
        float bordaAlpha = hover ? 0.95f : Math.min(0.85f, alpha + 0.25f);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, bordaAlpha));
        g2.setColor(hover ? corBase.darker().darker() : corBase.darker());
        Stroke originalStroke = g2.getStroke();
        g2.setStroke(bordaStroke != null ? bordaStroke : new BasicStroke(hover ? 2.0f : 1.2f));
        g2.draw(forma);

        g2.setStroke(originalStroke);
        g2.setComposite(originalComposite);
    }

    /**
     * Escolhe automaticamente cor de texto de alto contraste (claro ou escuro)
     * com base na luminância da cor do cartão composta sobre o fundo do quadro branco.
     */
    protected Color getCorTextoPrincipal() {
        Color composta = comporSobreFundo(getCorBase(), importancia.getAlpha());
        double luminancia = (0.299 * composta.getRed()
                + 0.587 * composta.getGreen()
                + 0.114 * composta.getBlue()) / 255.0;
        return luminancia < 0.56 ? Color.WHITE : new Color(0x1E, 0x29, 0x3B);
    }

    /**
     * Cor secundária para horário e metadados, mantendo boa legibilidade.
     */
    protected Color getCorTextoSecundario() {
        Color principal = getCorTextoPrincipal();
        return principal.equals(Color.WHITE)
                ? new Color(255, 255, 255, 225)
                : new Color(0x33, 0x41, 0x55);
    }

    private Color comporSobreFundo(Color cor, float alpha) {
        int r = Math.round(cor.getRed() * alpha + FUNDO_QUADRO_REF.getRed() * (1f - alpha));
        int g = Math.round(cor.getGreen() * alpha + FUNDO_QUADRO_REF.getGreen() * (1f - alpha));
        int b = Math.round(cor.getBlue() * alpha + FUNDO_QUADRO_REF.getBlue() * (1f - alpha));
        return new Color(r, g, b);
    }

    /**
     * Desenha uma pílula de badge no canto superior direito do cartão.
     */
    protected void desenharBadge(Graphics2D g2, int direitaX, int topoY, String texto, Color corTexto) {
        Font fonteBadge = g2.getFont().deriveFont(Font.BOLD, 9.5f);
        g2.setFont(fonteBadge);
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(texto);
        int pillW = textW + 10;
        int pillH = 15;
        int pillX = direitaX - pillW;

        Composite original = g2.getComposite();
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.18f));
        g2.setColor(corTexto.equals(Color.WHITE) ? Color.BLACK : Color.WHITE);
        g2.fill(new RoundRectangle2D.Float(pillX, topoY, pillW, pillH, 8, 8));
        g2.setComposite(original);

        g2.setColor(corTexto);
        g2.drawString(texto, pillX + 5, topoY + fm.getAscent() + 2);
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
     * Retorna o intervalo formatado, por exemplo "09:00 – 10:30".
     */
    public String getHorarioFormatado() {
        int fimMin = getMinutoFim();
        String fimTexto = fimMin == 24 * 60
                ? "24:00"
                : LocalTime.of(fimMin / 60, fimMin % 60).format(HORA_FMT);
        return horaInicio.format(HORA_FMT) + " – " + fimTexto;
    }
}
