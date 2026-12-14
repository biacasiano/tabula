package br.com.tabula.service;

import br.com.tabula.model.Evento;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Implementação em memória de {@link EventoRepository}.
 */
public class EventoRepositoryMemoria implements EventoRepository {

    private final Map<Integer, Evento> armazenamento = new LinkedHashMap<>();
    private final AtomicInteger sequenciaId = new AtomicInteger(1);

    @Override
    public Evento salvar(Evento evento) {
        Objects.requireNonNull(evento, "Evento não pode ser nulo.");
        int novoId = sequenciaId.getAndIncrement();
        evento.setId(novoId);
        armazenamento.put(novoId, evento);
        return evento;
    }

    @Override
    public Evento atualizar(Evento evento) {
        Objects.requireNonNull(evento, "Evento não pode ser nulo.");
        if (!armazenamento.containsKey(evento.getId())) {
            throw new IllegalArgumentException("Evento não encontrado para atualização: id=" + evento.getId());
        }
        armazenamento.put(evento.getId(), evento);
        return evento;
    }

    @Override
    public boolean remover(int id) {
        return armazenamento.remove(id) != null;
    }

    @Override
    public Optional<Evento> buscarPorId(int id) {
        return Optional.ofNullable(armazenamento.get(id));
    }

    @Override
    public List<Evento> listarTodos() {
        return new ArrayList<>(armazenamento.values());
    }
}
