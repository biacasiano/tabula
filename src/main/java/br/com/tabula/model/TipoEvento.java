package br.com.tabula.model;

/**
 * Tipos concretos de evento suportados pela agenda.
 */
public enum TipoEvento {
    REUNIAO("Reunião"),
    TAREFA("Tarefa"),
    LEMBRETE("Lembrete");

    private final String rotulo;

    TipoEvento(String rotulo) {
        this.rotulo = rotulo;
    }

    public String getRotulo() {
        return rotulo;
    }

    @Override
    public String toString() {
        return rotulo;
    }
}
