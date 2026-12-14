package br.com.tabula.service;

import br.com.tabula.model.Evento;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Serviço central da agenda: coordena CRUD, filtragem e notificação de mudanças para a UI.
 */
public class AgendaService {

    private static final Comparator<Evento> ORDENACAO_PADRAO = Comparator
            .comparing((Evento e) -> e.getDiaSemana().ordinal())
            .thenComparing(Evento::getHoraInicio)
            .thenComparing(Comparator.comparingInt(Evento::getDuracaoMinutos).reversed())
            .thenComparingInt(Evento::getId);

    private final EventoRepository repository;
    private final List<Runnable> listeners = new ArrayList<>();

    public AgendaService(EventoRepository repository) {
        this.repository = Objects.requireNonNull(repository, "Repositório é obrigatório.");
    }

    public Evento adicionar(Evento evento) {
        Evento salvo = repository.salvar(evento);
        notificarMudanca();
        return salvo;
    }

    public Evento atualizar(Evento evento) {
        Evento atualizado = repository.atualizar(evento);
        notificarMudanca();
        return atualizado;
    }

    public boolean remover(int id) {
        boolean removido = repository.remover(id);
        if (removido) {
            notificarMudanca();
        }
        return removido;
    }

    public List<Evento> listar(FiltroEventos filtro) {
        FiltroEventos criterio = filtro != null ? filtro : FiltroEventos.TODOS;
        return repository.listarTodos().stream()
                .filter(criterio)
                .sorted(ORDENACAO_PADRAO)
                .toList();
    }

    public int contarTotal() {
        return repository.listarTodos().size();
    }

    public void adicionarListener(Runnable listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    private void notificarMudanca() {
        for (Runnable listener : List.copyOf(listeners)) {
            listener.run();
        }
    }
}
