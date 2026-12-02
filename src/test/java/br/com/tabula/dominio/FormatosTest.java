package br.com.tabula.dominio;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FormatosTest {

    @Test
    void formataDuracoes() {
        assertEquals("0 min", Formatos.duracao(Duration.ZERO));
        assertEquals("45 min", Formatos.duracao(Duration.ofMinutes(45)));
        assertEquals("1h", Formatos.duracao(Duration.ofMinutes(60)));
        assertEquals("1h30", Formatos.duracao(Duration.ofMinutes(90)));
        assertEquals("2h05", Formatos.duracao(Duration.ofMinutes(125)));
    }

    @Test
    void formataHoraComDoisDigitos() {
        assertEquals("09:05", Formatos.hora(LocalTime.of(9, 5)));
        assertEquals("17:30", Formatos.hora(LocalTime.of(17, 30)));
    }
}
