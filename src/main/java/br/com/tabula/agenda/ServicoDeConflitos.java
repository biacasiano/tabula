package br.com.tabula.agenda;

import br.com.tabula.dominio.Evento;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Detecta sobreposição de horários.
 *
 * <p>Só entram na conta os compromissos que {@link Evento#ocupaTempo() ocupam tempo}: lembretes e
 * tarefas já concluídas nunca geram conflito. Compromissos colados (um termina às 10h, o outro
 * começa às 10h) não são conflito.
 */
public class ServicoDeConflitos {

    /** Todos os pares que se cruzam. Três compromissos que se cruzam entre si geram três pares. */
    public List<Conflito> detectar(Collection<Evento> eventos) {
        List<Evento> ordenados = eventos.stream()
                .filter(Evento::ocupaTempo)
                .sorted()
                .toList();

        List<Conflito> conflitos = new ArrayList<>();
        for (int i = 0; i < ordenados.size(); i++) {
            Evento a = ordenados.get(i);
            for (int j = i + 1; j < ordenados.size(); j++) {
                Evento b = ordenados.get(j);
                // Ordenados por início: se b começa depois do fim de a, todos os seguintes também.
                if (!b.getInicio().isBefore(a.getFim())) {
                    break;
                }
                conflitos.add(new Conflito(a, b));
            }
        }
        return conflitos;
    }

    /** Ids de todos os compromissos que participam de algum conflito. */
    public Set<String> idsEmConflito(Collection<Evento> eventos) {
        Set<String> ids = new HashSet<>();
        for (Conflito conflito : detectar(eventos)) {
            ids.add(conflito.primeiro().getId());
            ids.add(conflito.segundo().getId());
        }
        return ids;
    }

    /** Compromissos da coleção que se cruzam com {@code alvo} (útil para avisar ao criar ou remarcar). */
    public List<Evento> conflitosCom(Evento alvo, Collection<Evento> eventos) {
        if (!alvo.ocupaTempo()) {
            return List.of();
        }
        return eventos.stream()
                .filter(outro -> !outro.equals(alvo))
                .filter(Evento::ocupaTempo)
                .filter(alvo::sobrepoe)
                .sorted()
                .toList();
    }
}
