package br.com.tabula.agenda;

import br.com.tabula.dominio.Evento;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FonteMockTest {

    private static final LocalDate SEGUNDA = LocalDate.of(2026, 3, 2);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 3, 8);

    private static Set<String> ids(List<Evento> eventos) {
        return eventos.stream().map(Evento::getId).collect(Collectors.toSet());
    }

    @Test
    void respeitaAsDatasPedidas() {
        FonteDeAgenda fonte = new FonteMock(LocalDate.of(2026, 3, 4));

        assertEquals(21, fonte.buscarEventos(SEGUNDA, DOMINGO).size());
        assertEquals(5, fonte.buscarEventos(SEGUNDA, SEGUNDA).size());
        assertEquals(23, fonte.buscarEventos(LocalDate.MIN, LocalDate.MAX).size());
    }

    @Test
    void todosOsIdsSaoDiferentes() {
        List<Evento> eventos = new FonteMock(SEGUNDA).buscarEventos(LocalDate.MIN, LocalDate.MAX);

        assertEquals(eventos.size(), ids(eventos).size());
    }

    @Test
    void qualquerDiaDaSemanaGeraOsMesmosCompromissos() {
        List<Evento> daQuarta = new FonteMock(LocalDate.of(2026, 3, 4)).buscarEventos(LocalDate.MIN, LocalDate.MAX);
        List<Evento> doDomingo = new FonteMock(DOMINGO).buscarEventos(LocalDate.MIN, LocalDate.MAX);

        assertEquals(ids(daQuarta), ids(doDomingo));
    }

    @Test
    void periodoInvertidoEhRecusado() {
        FonteDeAgenda fonte = new FonteMock(SEGUNDA);

        assertThrows(IllegalArgumentException.class, () -> fonte.buscarEventos(DOMINGO, SEGUNDA));
    }
}
