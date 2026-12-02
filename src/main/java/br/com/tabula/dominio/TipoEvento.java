package br.com.tabula.dominio;

/**
 * Tipo de compromisso. Usado para filtrar o quadro e para resumos.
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
