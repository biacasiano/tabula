package br.com.tabula.service;

import br.com.tabula.model.Evento;
import br.com.tabula.model.Importancia;
import br.com.tabula.model.TipoEvento;
import java.util.function.Predicate;

/**
 * Critérios combináveis para filtrar eventos por tipo e/ou importância.
 * Valores {@code null} indicam "Todos/Todas".
 */
public record FiltroEventos(TipoEvento tipo, Importancia importancia) implements Predicate<Evento> {

    public static final FiltroEventos TODOS = new FiltroEventos(null, null);

    @Override
    public boolean test(Evento evento) {
        if (evento == null) {
            return false;
        }
        if (tipo != null && evento.getTipo() != tipo) {
            return false;
        }
        if (importancia != null && evento.getImportancia() != importancia) {
            return false;
        }
        return true;
    }
}
