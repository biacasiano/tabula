package br.com.tabula.agenda;

import br.com.tabula.dominio.Importancia;
import br.com.tabula.dominio.TipoEvento;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ResumoDoPeriodoTest {

    private static final LocalDate QUARTA = LocalDate.of(2026, 3, 4);

    @Test
    void resumeASemanaDoExemplo() {
        Quadro quadro = new Quadro();
        quadro.importarDe(new FonteMock(QUARTA), LocalDate.MIN, LocalDate.MAX);

        ResumoDoPeriodo resumo = ResumoDoPeriodo.de(quadro.daSemana(QUARTA), new ServicoDeConflitos());

        assertEquals(21, resumo.total());
        // 15 reuniões somam 14h.
        assertEquals(Duration.ofMinutes(840), resumo.tempoEmReunioes());
        // + duas tarefas pendentes de 2h cada (a terceira, de 1h, já está concluída).
        assertEquals(Duration.ofMinutes(1080), resumo.tempoOcupado());
        assertEquals(4, resumo.porImportancia().get(Importancia.ALTA));
        assertEquals(13, resumo.porImportancia().get(Importancia.MEDIA));
        assertEquals(4, resumo.porImportancia().get(Importancia.BAIXA));
        assertEquals(15, resumo.porTipo().get(TipoEvento.REUNIAO));
        assertEquals(3, resumo.porTipo().get(TipoEvento.TAREFA));
        assertEquals(3, resumo.porTipo().get(TipoEvento.LEMBRETE));
        // Planejamento x 1:1 (segunda) e Café x Treinamento (quinta).
        assertEquals(2, resumo.conflitos());
    }

    @Test
    void periodoVazioTemTodasAsChavesComZero() {
        ResumoDoPeriodo resumo = ResumoDoPeriodo.de(List.of(), new ServicoDeConflitos());

        assertEquals(0, resumo.total());
        assertEquals(Duration.ZERO, resumo.tempoEmReunioes());
        assertEquals(Duration.ZERO, resumo.tempoOcupado());
        assertEquals(0, resumo.conflitos());
        for (Importancia importancia : Importancia.values()) {
            assertEquals(0, resumo.porImportancia().get(importancia));
        }
        for (TipoEvento tipo : TipoEvento.values()) {
            assertEquals(0, resumo.porTipo().get(tipo));
        }
    }
}
