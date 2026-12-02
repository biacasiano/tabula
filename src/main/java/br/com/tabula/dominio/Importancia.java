package br.com.tabula.dominio;

/**
 * Nível de importância de um compromisso. Define a cor do cartão no quadro.
 */
public enum Importancia {
    ALTA("Alta", 3),
    MEDIA("Média", 2),
    BAIXA("Baixa", 1);

    private final String rotulo;
    private final int peso;

    Importancia(String rotulo, int peso) {
        this.rotulo = rotulo;
        this.peso = peso;
    }

    public String getRotulo() {
        return rotulo;
    }

    /** Maior peso = mais importante. Útil para ordenar. */
    public int getPeso() {
        return peso;
    }

    /**
     * Converte o campo PRIORITY do iCalendar (RFC 5545):
     * 1–4 = alta, 5 = média, 6–9 = baixa, 0 ou ausente = média.
     */
    public static Importancia deIcsPrioridade(int prioridade) {
        if (prioridade >= 1 && prioridade <= 4) {
            return ALTA;
        }
        if (prioridade >= 6 && prioridade <= 9) {
            return BAIXA;
        }
        return MEDIA;
    }

    /** Inverso de {@link #deIcsPrioridade(int)}. */
    public int paraIcsPrioridade() {
        return switch (this) {
            case ALTA -> 1;
            case MEDIA -> 5;
            case BAIXA -> 9;
        };
    }

    @Override
    public String toString() {
        return rotulo;
    }
}
