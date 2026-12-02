package br.com.tabula.agenda;

import br.com.tabula.dominio.Evento;

import java.time.LocalDate;
import java.util.List;

/**
 * De onde vêm os compromissos. O quadro só conhece esta interface, então a origem dos dados
 * (dados de teste, arquivo .ics, Outlook via Microsoft Graph...) pode ser trocada sem mexer no resto.
 */
public interface FonteDeAgenda {

    /**
     * Compromissos que acontecem entre as duas datas, ambas inclusive (vale o dia de início do compromisso).
     *
     * @throws IllegalArgumentException se {@code fim} for antes de {@code inicio}
     */
    List<Evento> buscarEventos(LocalDate inicio, LocalDate fim);
}
