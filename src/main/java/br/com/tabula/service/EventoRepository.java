package br.com.tabula.service;

import br.com.tabula.model.Evento;
import java.util.List;
import java.util.Optional;

/**
 * Contrato de persistência para os eventos da agenda.
 */
public interface EventoRepository {

    Evento salvar(Evento evento);

    Evento atualizar(Evento evento);

    boolean remover(int id);

    Optional<Evento> buscarPorId(int id);

    List<Evento> listarTodos();
}
