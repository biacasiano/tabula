package br.com.tabula.dominio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ImportanciaTest {

    @Test
    void converteAPrioridadeDoICalendar() {
        assertEquals(Importancia.MEDIA, Importancia.deIcsPrioridade(0));
        assertEquals(Importancia.ALTA, Importancia.deIcsPrioridade(1));
        assertEquals(Importancia.ALTA, Importancia.deIcsPrioridade(4));
        assertEquals(Importancia.MEDIA, Importancia.deIcsPrioridade(5));
        assertEquals(Importancia.BAIXA, Importancia.deIcsPrioridade(6));
        assertEquals(Importancia.BAIXA, Importancia.deIcsPrioridade(9));
    }

    @Test
    void voltaParaOMesmoNivelNaIdaEVolta() {
        for (Importancia importancia : Importancia.values()) {
            assertEquals(importancia, Importancia.deIcsPrioridade(importancia.paraIcsPrioridade()));
        }
    }
}
