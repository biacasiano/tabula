package br.com.tabula.agenda;

import br.com.tabula.dominio.Evento;
import br.com.tabula.dominio.Importancia;
import br.com.tabula.dominio.TipoEvento;

import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Números de um dia ou de uma semana: quanto tempo em reunião, quantos compromissos por importância etc.
 *
 * @param total            quantidade de compromissos
 * @param tempoEmReunioes  soma da duração das reuniões
 * @param tempoOcupado     soma da duração de tudo que ocupa tempo (reuniões e tarefas pendentes)
 * @param porImportancia   quantidade por importância (todas as chaves presentes, mesmo com zero)
 * @param porTipo          quantidade por tipo (todas as chaves presentes, mesmo com zero)
 * @param conflitos        pares de compromissos com horários cruzados
 */
public record ResumoDoPeriodo(
        int total,
        Duration tempoEmReunioes,
        Duration tempoOcupado,
        Map<Importancia, Integer> porImportancia,
        Map<TipoEvento, Integer> porTipo,
        int conflitos) {

    public static ResumoDoPeriodo de(Collection<Evento> eventos, ServicoDeConflitos servicoDeConflitos) {
        Map<Importancia, Integer> porImportancia = new EnumMap<>(Importancia.class);
        for (Importancia importancia : Importancia.values()) {
            porImportancia.put(importancia, 0);
        }
        Map<TipoEvento, Integer> porTipo = new EnumMap<>(TipoEvento.class);
        for (TipoEvento tipo : TipoEvento.values()) {
            porTipo.put(tipo, 0);
        }

        Duration emReunioes = Duration.ZERO;
        Duration ocupado = Duration.ZERO;
        for (Evento evento : eventos) {
            porImportancia.merge(evento.getImportancia(), 1, Integer::sum);
            porTipo.merge(evento.getTipo(), 1, Integer::sum);
            if (evento.getTipo() == TipoEvento.REUNIAO) {
                emReunioes = emReunioes.plus(evento.getDuracao());
            }
            if (evento.ocupaTempo()) {
                ocupado = ocupado.plus(evento.getDuracao());
            }
        }

        return new ResumoDoPeriodo(
                eventos.size(),
                emReunioes,
                ocupado,
                Collections.unmodifiableMap(porImportancia),
                Collections.unmodifiableMap(porTipo),
                servicoDeConflitos.detectar(eventos).size());
    }
}
