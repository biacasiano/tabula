package br.com.tabula.agenda;

import br.com.tabula.dominio.Evento;

import java.util.List;

/**
 * Coleção de compromissos que sabe se filtrar.
 */
public interface Filtravel {

    /** Compromissos que passam no filtro, em ordem cronológica. */
    List<Evento> filtrar(FiltroEventos filtro);
}
