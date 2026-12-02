package br.com.tabula.dominio;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Aviso pontual: acontece num instante, sem duração. Não ocupa tempo, então nunca gera conflito.
 */
public class Lembrete extends Evento {

    public Lembrete(String id, String titulo, LocalDateTime momento, Importancia importancia) {
        super(id, titulo, momento, momento, importancia);
    }

    public Lembrete(String titulo, LocalDateTime momento, Importancia importancia) {
        this(null, titulo, momento, importancia);
    }

    public LocalDateTime getMomento() {
        return getInicio();
    }

    public void setMomento(LocalDateTime momento) {
        if (momento == null) {
            throw new IllegalArgumentException("Informe o horário do lembrete.");
        }
        setPeriodo(momento, momento);
    }

    @Override
    public TipoEvento getTipo() {
        return TipoEvento.LEMBRETE;
    }

    @Override
    public boolean ocupaTempo() {
        return false;
    }

    @Override
    protected boolean aceitaDuracaoZero() {
        return true;
    }

    @Override
    protected String descreverHorario() {
        return Formatos.hora(getInicio().toLocalTime());
    }

    @Override
    protected String descreverDuracao() {
        return "";
    }

    @Override
    public ConteudoCartao desenhar() {
        return montarCartao(List.of(), false);
    }
}
