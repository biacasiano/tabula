package br.com.tabula.dominio;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Abstração de tudo o que pode aparecer no quadro: título, período e importância.
 *
 * <p>Regras garantidas pelo encapsulamento (atributos privados + setters que validam):
 * <ul>
 *   <li>título obrigatório;</li>
 *   <li>o fim não pode ser antes do início (e, exceto para lembretes, precisa ser depois);</li>
 *   <li>o compromisso começa e termina no mesmo dia;</li>
 *   <li>importância obrigatória.</li>
 * </ul>
 * Qualquer violação lança {@link IllegalArgumentException} com uma mensagem pronta para o usuário,
 * e o objeto continua com o estado anterior.
 *
 * <p>Polimorfismo: cada subtipo decide o seu tipo, se ocupa tempo (para conflitos),
 * como se desenha ({@link #desenhar()}) e o que exporta além do básico.
 */
public abstract class Evento implements Exportavel, Comparable<Evento> {

    private final String id;
    private String titulo;
    private LocalDateTime inicio;
    private LocalDateTime fim;
    private Importancia importancia;

    /**
     * @param id identificador; se nulo ou em branco, é gerado um novo
     */
    protected Evento(String id, String titulo, LocalDateTime inicio, LocalDateTime fim, Importancia importancia) {
        this.id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id.trim();
        setTitulo(titulo);
        setPeriodo(inicio, fim);
        setImportancia(importancia);
    }

    // ---------------------------------------------------------------- leitura

    public final String getId() {
        return id;
    }

    public final String getTitulo() {
        return titulo;
    }

    public final LocalDateTime getInicio() {
        return inicio;
    }

    public final LocalDateTime getFim() {
        return fim;
    }

    /** Dia em que o compromisso acontece. */
    public final LocalDate getData() {
        return inicio.toLocalDate();
    }

    public final Duration getDuracao() {
        return Duration.between(inicio, fim);
    }

    public final Importancia getImportancia() {
        return importancia;
    }

    // ------------------------------------------------------- escrita validada

    public final void setTitulo(String novoTitulo) {
        if (novoTitulo == null || novoTitulo.isBlank()) {
            throw new IllegalArgumentException("O título é obrigatório.");
        }
        this.titulo = novoTitulo.trim();
    }

    public final void setImportancia(Importancia novaImportancia) {
        if (novaImportancia == null) {
            throw new IllegalArgumentException("Escolha a importância.");
        }
        this.importancia = novaImportancia;
    }

    /** Troca início e fim de uma vez só, para que a validação veja os dois valores. */
    public final void setPeriodo(LocalDateTime novoInicio, LocalDateTime novoFim) {
        if (novoInicio == null || novoFim == null) {
            throw new IllegalArgumentException("Informe o início e o fim.");
        }
        if (novoFim.isBefore(novoInicio)) {
            throw new IllegalArgumentException("O fim não pode ser antes do início.");
        }
        if (novoFim.equals(novoInicio) && !aceitaDuracaoZero()) {
            throw new IllegalArgumentException("O fim deve ser depois do início.");
        }
        if (!novoInicio.toLocalDate().equals(novoFim.toLocalDate())) {
            throw new IllegalArgumentException("O compromisso deve começar e terminar no mesmo dia.");
        }
        this.inicio = novoInicio;
        this.fim = novoFim;
    }

    /** Remarca para outro dia, mantendo os mesmos horários. */
    public final void moverParaDia(LocalDate novoDia) {
        if (novoDia == null) {
            throw new IllegalArgumentException("Informe o dia.");
        }
        setPeriodo(novoDia.atTime(inicio.toLocalTime()), novoDia.atTime(fim.toLocalTime()));
    }

    /** Verdadeiro se os períodos se cruzam. Compromissos colados (um termina quando o outro começa) não se cruzam. */
    public final boolean sobrepoe(Evento outro) {
        return inicio.isBefore(outro.fim) && outro.inicio.isBefore(fim);
    }

    // ------------------------------------------------- pontos de polimorfismo

    public abstract TipoEvento getTipo();

    /** Se o compromisso "consome" tempo da agenda. Só os que consomem entram na detecção de conflitos. */
    public abstract boolean ocupaTempo();

    /** Monta o conteúdo do cartão deste compromisso. */
    public abstract ConteudoCartao desenhar();

    /** Texto usado na busca do filtro. Subclasses acrescentam o que for relevante. */
    public String textoParaBusca() {
        return titulo;
    }

    /** Lembretes são pontuais: início e fim coincidem. */
    protected boolean aceitaDuracaoZero() {
        return false;
    }

    protected String descreverHorario() {
        return Formatos.hora(inicio.toLocalTime()) + "–" + Formatos.hora(fim.toLocalTime());
    }

    protected String descreverDuracao() {
        return Formatos.duracao(getDuracao());
    }

    protected final ConteudoCartao montarCartao(List<String> detalhes, boolean concluido) {
        return new ConteudoCartao(getTipo(), descreverHorario(), descreverDuracao(), titulo, detalhes, concluido);
    }

    /** Nome do componente iCalendar: VEVENT (padrão) ou VTODO. */
    protected String componenteICS() {
        return "VEVENT";
    }

    /** Linhas iCalendar extras, já escapadas (sem dobra). */
    protected List<String> propriedadesICS() {
        return List.of();
    }

    // ------------------------------------------------------------ exportação

    @Override
    public final String exportar() {
        String componente = componenteICS();
        boolean tarefa = componente.equals("VTODO");

        StringBuilder ics = new StringBuilder();
        adicionarLinha(ics, "BEGIN:" + componente);
        adicionarLinha(ics, "UID:" + id);
        adicionarLinha(ics, "DTSTAMP:" + FormatoICS.agoraUtc());
        adicionarLinha(ics, "DTSTART:" + FormatoICS.dataHora(inicio));
        adicionarLinha(ics, (tarefa ? "DUE:" : "DTEND:") + FormatoICS.dataHora(fim));
        adicionarLinha(ics, "SUMMARY:" + FormatoICS.escapar(titulo));
        adicionarLinha(ics, "PRIORITY:" + importancia.paraIcsPrioridade());
        adicionarLinha(ics, "X-TABULA-TIPO:" + getTipo().name());
        adicionarLinha(ics, "X-TABULA-IMPORTANCIA:" + importancia.name());
        for (String extra : propriedadesICS()) {
            adicionarLinha(ics, extra);
        }
        adicionarLinha(ics, "END:" + componente);
        return ics.toString();
    }

    private static void adicionarLinha(StringBuilder destino, String linha) {
        destino.append(FormatoICS.dobrar(linha));
    }

    // ------------------------------------------------------ igualdade e ordem

    /** Dois eventos são o mesmo se têm o mesmo id. */
    @Override
    public final boolean equals(Object outro) {
        if (this == outro) {
            return true;
        }
        if (!(outro instanceof Evento evento)) {
            return false;
        }
        return id.equals(evento.id);
    }

    @Override
    public final int hashCode() {
        return id.hashCode();
    }

    /** Ordem cronológica: início, depois fim, depois título. */
    @Override
    public final int compareTo(Evento outro) {
        int comparacao = inicio.compareTo(outro.inicio);
        if (comparacao != 0) {
            return comparacao;
        }
        comparacao = fim.compareTo(outro.fim);
        if (comparacao != 0) {
            return comparacao;
        }
        comparacao = titulo.compareToIgnoreCase(outro.titulo);
        return comparacao != 0 ? comparacao : id.compareTo(outro.id);
    }

    @Override
    public String toString() {
        return getTipo().getRotulo() + "[" + titulo + ", " + inicio + "–" + fim.toLocalTime() + ", " + importancia + "]";
    }
}
