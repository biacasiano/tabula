package br.com.tabula.dominio;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Trabalho reservado na agenda que pode ser marcado como concluído.
 * Tarefa concluída deixa de ocupar tempo (não gera conflito).
 */
public class Tarefa extends Evento {

    private boolean concluida;

    public Tarefa(String id, String titulo, LocalDateTime inicio, LocalDateTime fim, Importancia importancia,
                  boolean concluida) {
        super(id, titulo, inicio, fim, importancia);
        this.concluida = concluida;
    }

    public Tarefa(String titulo, LocalDateTime inicio, LocalDateTime fim, Importancia importancia) {
        this(null, titulo, inicio, fim, importancia, false);
    }

    public boolean isConcluida() {
        return concluida;
    }

    public void setConcluida(boolean concluida) {
        this.concluida = concluida;
    }

    @Override
    public TipoEvento getTipo() {
        return TipoEvento.TAREFA;
    }

    @Override
    public boolean ocupaTempo() {
        return !concluida;
    }

    @Override
    public ConteudoCartao desenhar() {
        return montarCartao(List.of(concluida ? "Concluída" : "Pendente"), concluida);
    }

    @Override
    protected String componenteICS() {
        return "VTODO";
    }

    @Override
    protected List<String> propriedadesICS() {
        return List.of("STATUS:" + (concluida ? "COMPLETED" : "NEEDS-ACTION"));
    }
}
