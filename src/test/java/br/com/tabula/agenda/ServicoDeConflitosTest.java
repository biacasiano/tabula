package br.com.tabula.agenda;

import br.com.tabula.dominio.Evento;
import br.com.tabula.dominio.Importancia;
import br.com.tabula.dominio.Lembrete;
import br.com.tabula.dominio.Reuniao;
import br.com.tabula.dominio.Tarefa;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServicoDeConflitosTest {

    private static final LocalDate DIA = LocalDate.of(2026, 3, 2);

    private final ServicoDeConflitos servico = new ServicoDeConflitos();

    private static Reuniao reuniao(String titulo, int horaInicio, int minutoInicio, int horaFim, int minutoFim) {
        return new Reuniao(titulo, DIA.atTime(horaInicio, minutoInicio), DIA.atTime(horaFim, minutoFim),
                Importancia.MEDIA);
    }

    @Test
    void detectaSobreposicao() {
        Reuniao a = reuniao("A", 9, 0, 10, 0);
        Reuniao b = reuniao("B", 9, 30, 10, 30);

        List<Conflito> conflitos = servico.detectar(List.of(b, a));

        assertEquals(1, conflitos.size());
        assertSame(a, conflitos.get(0).primeiro());
        assertSame(b, conflitos.get(0).segundo());
    }

    @Test
    void compromissosColadosNaoConflitam() {
        List<Evento> eventos = List.of(reuniao("A", 9, 0, 10, 0), reuniao("B", 10, 0, 11, 0));

        assertTrue(servico.detectar(eventos).isEmpty());
    }

    @Test
    void lembreteNuncaConflita() {
        List<Evento> eventos = List.of(
                reuniao("Reunião", 9, 0, 11, 0),
                new Lembrete("Aviso", DIA.atTime(10, 0), Importancia.ALTA));

        assertTrue(servico.detectar(eventos).isEmpty());
    }

    @Test
    void tarefaConcluidaNaoConflita() {
        Tarefa tarefa = new Tarefa(null, "Revisar", DIA.atTime(9, 0), DIA.atTime(11, 0), Importancia.BAIXA, true);
        Reuniao reuniao = reuniao("Reunião", 10, 0, 11, 0);

        assertTrue(servico.detectar(List.of(tarefa, reuniao)).isEmpty());

        tarefa.setConcluida(false);

        assertEquals(1, servico.detectar(List.of(tarefa, reuniao)).size());
    }

    @Test
    void tresCompromissosGeramApenasOsParesQueSeCruzam() {
        Reuniao a = reuniao("A", 9, 0, 12, 0);
        Reuniao b = reuniao("B", 10, 0, 11, 0);
        Reuniao c = reuniao("C", 11, 0, 13, 0);
        List<Evento> eventos = List.of(a, b, c);

        // A cruza com B e com C; B e C só se encostam.
        assertEquals(2, servico.detectar(eventos).size());
        assertEquals(Set.of(a.getId(), b.getId(), c.getId()), servico.idsEmConflito(eventos));
        assertEquals(List.of(b, c), servico.conflitosCom(a, eventos));
        assertTrue(servico.conflitosCom(b, List.of(b, c)).isEmpty());
    }

    @Test
    void listaVaziaNaoTemConflitos() {
        assertTrue(servico.detectar(List.of()).isEmpty());
        assertTrue(servico.idsEmConflito(List.of()).isEmpty());
    }
}
