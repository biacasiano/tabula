package br.com.tabula.dominio;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FormatoICSTest {

    @Test
    void escapaEDesfazOEscape() {
        String original = "a, b; c\\d\nlinha";

        String escapado = FormatoICS.escapar(original);

        assertEquals("a\\, b\\; c\\\\d\\nlinha", escapado);
        assertEquals(original, FormatoICS.desescapar(escapado));
    }

    @Test
    void formataDataEHoraSemFuso() {
        assertEquals("20260302T093005", FormatoICS.dataHora(LocalDateTime.of(2026, 3, 2, 9, 30, 5)));
    }

    @Test
    void dobraLinhasLongasEmNoMaximo75Bytes() {
        String original = "SUMMARY:" + "ã".repeat(120);

        String dobrada = FormatoICS.dobrar(original);

        assertTrue(dobrada.endsWith("\r\n"));
        String[] fisicas = dobrada.split("\r\n");
        assertTrue(fisicas.length > 1);
        for (String fisica : fisicas) {
            assertTrue(fisica.getBytes(StandardCharsets.UTF_8).length <= 75, "linha longa demais: " + fisica);
        }
        assertEquals(original, dobrada.replace("\r\n ", "").replace("\r\n", ""));
    }

    @Test
    void linhaCurtaNaoEhDobrada() {
        assertEquals("BEGIN:VEVENT\r\n", FormatoICS.dobrar("BEGIN:VEVENT"));
    }
}
