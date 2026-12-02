package br.com.tabula.agenda;

import br.com.tabula.dominio.Evento;

/**
 * Par de compromissos cujos horários se cruzam. {@code primeiro} é o que começa antes.
 */
public record Conflito(Evento primeiro, Evento segundo) {
}
