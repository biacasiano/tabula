package br.com.tabula.ics;

import br.com.tabula.agenda.Quadro;
import br.com.tabula.dominio.Evento;
import br.com.tabula.dominio.Importancia;
import br.com.tabula.dominio.Lembrete;
import br.com.tabula.dominio.Reuniao;
import br.com.tabula.dominio.Tarefa;
import br.com.tabula.dominio.TipoEvento;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeitorICSTest {

    private static final LocalDate DIA = LocalDate.of(2026, 3, 2);

    /** Parecido com o que o Outlook exporta: alarme interno, participantes, dia inteiro, tarefa e um item quebrado. */
    private static final String AMOSTRA = String.join("\n",
            "BEGIN:VCALENDAR",
            "VERSION:2.0",
            "PRODID:-//Teste//PT",
            "BEGIN:VEVENT",
            "UID:abc-1@exemplo.com",
            "DTSTART:20260302T130000",
            "DTEND:20260302T140000",
            "SUMMARY:Alinhamento\\, com cliente",
            "LOCATION:Sala 3",
            "PRIORITY:1",
            "ATTENDEE;CN=\"Ana Souza\";ROLE=REQ-PARTICIPANT:mailto:ana@exemplo.com",
            "ATTENDEE:mailto:bruno@exemplo.com",
            "URL:https://teams.exemplo.com/abc",
            "BEGIN:VALARM",
            "TRIGGER:-PT15M",
            "ACTION:DISPLAY",
            "DESCRIPTION:Lembrete",
            "END:VALARM",
            "END:VEVENT",
            "BEGIN:VEVENT",
            "UID:abc-2",
            "DTSTART;VALUE=DATE:20260303",
            "SUMMARY:Feriado",
            "END:VEVENT",
            "BEGIN:VTODO",
            "UID:abc-3",
            "DTSTART:20260304T090000",
            "DUE:20260304T100000",
            "SUMMARY:Entregar relatório muito longo",
            "  dobrado em duas linhas",
            "STATUS:COMPLETED",
            "END:VTODO",
            "BEGIN:VEVENT",
            "UID:abc-4",
            "SUMMARY:Sem data",
            "END:VEVENT",
            "END:VCALENDAR");

    private static Evento porId(List<Evento> eventos, String id) {
        return eventos.stream().filter(evento -> evento.getId().equals(id)).findFirst().orElseThrow();
    }

    private static List<Evento> ler(String... linhas) {
        return LeitorICS.ler(String.join("\n", linhas)).eventos();
    }

    @Test
    void leOsComponentesEContaOsIgnorados() {
        LeitorICS.Resultado resultado = LeitorICS.ler(AMOSTRA);

        assertEquals(3, resultado.eventos().size());
        assertEquals(1, resultado.ignorados());
    }

    @Test
    void converteEventoComParticipantesELocal() {
        Evento evento = porId(LeitorICS.ler(AMOSTRA).eventos(), "abc-1@exemplo.com");

        Reuniao reuniao = assertInstanceOf(Reuniao.class, evento);
        assertEquals("Alinhamento, com cliente", reuniao.getTitulo());
        assertEquals(Importancia.ALTA, reuniao.getImportancia());
        assertEquals(DIA.atTime(13, 0), reuniao.getInicio());
        assertEquals(Duration.ofMinutes(60), reuniao.getDuracao());
        assertEquals("Sala 3", reuniao.getLocal());
        assertEquals("https://teams.exemplo.com/abc", reuniao.getLink());
        assertEquals(List.of("Ana Souza", "bruno@exemplo.com"), reuniao.getParticipantes());
    }

    @Test
    void eventoDeDiaInteiroViraLembrete() {
        Evento evento = porId(LeitorICS.ler(AMOSTRA).eventos(), "abc-2");

        Lembrete lembrete = assertInstanceOf(Lembrete.class, evento);
        assertEquals("Feriado", lembrete.getTitulo());
        assertEquals(LocalDate.of(2026, 3, 3).atStartOfDay(), lembrete.getMomento());
    }

    @Test
    void vtodoViraTarefaEJuntaLinhasDobradas() {
        Evento evento = porId(LeitorICS.ler(AMOSTRA).eventos(), "abc-3");

        Tarefa tarefa = assertInstanceOf(Tarefa.class, evento);
        assertEquals("Entregar relatório muito longo dobrado em duas linhas", tarefa.getTitulo());
        assertTrue(tarefa.isConcluida());
        assertEquals(LocalDate.of(2026, 3, 4).atTime(9, 0), tarefa.getInicio());
        assertEquals(LocalDate.of(2026, 3, 4).atTime(10, 0), tarefa.getFim());
    }

    @Test
    void horarioEmUtcEhConvertidoParaOFusoDoComputador() {
        Evento evento = ler(
                "BEGIN:VEVENT", "UID:utc-1", "DTSTART:20260302T130000Z", "DTEND:20260302T140000Z",
                "SUMMARY:Reunião UTC", "END:VEVENT").get(0);

        LocalDateTime esperado = LocalDateTime.of(2026, 3, 2, 13, 0)
                .atOffset(ZoneOffset.UTC)
                .atZoneSameInstant(ZoneId.systemDefault())
                .toLocalDateTime();
        assertEquals(esperado, evento.getInicio());
    }

    @Test
    void semDtendNemDurationDuraTrintaMinutos() {
        Evento evento = ler("BEGIN:VEVENT", "UID:1", "DTSTART:20260302T100000", "SUMMARY:X", "END:VEVENT").get(0);

        assertEquals(Duration.ofMinutes(30), evento.getDuracao());
    }

    @Test
    void usaDurationQuandoNaoHaDtend() {
        Evento evento = ler("BEGIN:VEVENT", "UID:1", "DTSTART:20260302T100000", "DURATION:PT1H30M",
                "SUMMARY:X", "END:VEVENT").get(0);

        assertEquals(Duration.ofMinutes(90), evento.getDuracao());
    }

    @Test
    void eventoQueAtravessaAMeiaNoiteEhCortadoNoFimDoDia() {
        Evento evento = ler("BEGIN:VEVENT", "UID:1", "DTSTART:20260302T220000", "DTEND:20260303T020000",
                "SUMMARY:Plantão", "END:VEVENT").get(0);

        assertEquals(DIA.atTime(23, 59), evento.getFim());
    }

    @Test
    void eventoSemDuracaoViraLembrete() {
        Evento evento = ler("BEGIN:VEVENT", "UID:1", "DTSTART:20260302T100000", "DTEND:20260302T100000",
                "SUMMARY:Aviso", "END:VEVENT").get(0);

        assertEquals(TipoEvento.LEMBRETE, evento.getTipo());
    }

    @Test
    void importanciaVemDaPrioridadeOuDoCampoDaMicrosoft() {
        Evento baixa = ler("BEGIN:VEVENT", "UID:1", "DTSTART:20260302T100000", "PRIORITY:9", "SUMMARY:X",
                "END:VEVENT").get(0);
        Evento alta = ler("BEGIN:VEVENT", "UID:2", "DTSTART:20260302T100000", "X-MICROSOFT-CDO-IMPORTANCE:2",
                "SUMMARY:X", "END:VEVENT").get(0);
        Evento padrao = ler("BEGIN:VEVENT", "UID:3", "DTSTART:20260302T100000", "SUMMARY:X", "END:VEVENT").get(0);

        assertEquals(Importancia.BAIXA, baixa.getImportancia());
        assertEquals(Importancia.ALTA, alta.getImportancia());
        assertEquals(Importancia.MEDIA, padrao.getImportancia());
    }

    @Test
    void ignoraArquivoSemEventos() {
        LeitorICS.Resultado resultado = LeitorICS.ler("BEGIN:VCALENDAR\nVERSION:2.0\nEND:VCALENDAR");

        assertTrue(resultado.eventos().isEmpty());
        assertEquals(0, resultado.ignorados());
    }

    // -------------------------------------------------------- ida e volta

    @Test
    void exportarEReimportarPreservaOsCompromissos() {
        Reuniao reuniao = new Reuniao("r-1", "Planejamento, trimestre; v2", DIA.atTime(10, 0), DIA.atTime(12, 0),
                Importancia.ALTA, List.of("Silva, João", "Ana"), "Sala 3", "https://meet.exemplo.com/x");
        Tarefa tarefa = new Tarefa("t-1", "Escrever documentação", DIA.atTime(14, 0), DIA.atTime(15, 30),
                Importancia.BAIXA, true);
        Lembrete lembrete = new Lembrete("l-1", "Enviar relatório", DIA.atTime(17, 0), Importancia.MEDIA);
        Quadro quadro = new Quadro();
        quadro.adicionar(reuniao);
        quadro.adicionar(tarefa);
        quadro.adicionar(lembrete);

        List<Evento> lidos = LeitorICS.ler(quadro.exportar()).eventos();

        assertEquals(3, lidos.size());
        for (Evento original : List.of(reuniao, tarefa, lembrete)) {
            Evento lido = porId(lidos, original.getId());
            assertEquals(original.getTipo(), lido.getTipo());
            assertEquals(original.getTitulo(), lido.getTitulo());
            assertEquals(original.getInicio(), lido.getInicio());
            assertEquals(original.getFim(), lido.getFim());
            assertEquals(original.getImportancia(), lido.getImportancia());
        }
        Reuniao reuniaoLida = assertInstanceOf(Reuniao.class, porId(lidos, "r-1"));
        assertEquals(List.of("Silva, João", "Ana"), reuniaoLida.getParticipantes());
        assertEquals("Sala 3", reuniaoLida.getLocal());
        assertEquals("https://meet.exemplo.com/x", reuniaoLida.getLink());
        assertTrue(assertInstanceOf(Tarefa.class, porId(lidos, "t-1")).isConcluida());
    }

    @Test
    void tituloLongoSobreviveAoDobramentoDeLinhas() {
        String titulo = "Título muito longo ".repeat(15).trim();
        Quadro quadro = new Quadro();
        quadro.adicionar(new Reuniao("r-1", titulo, DIA.atTime(9, 0), DIA.atTime(10, 0), Importancia.MEDIA,
                List.of(), "", ""));

        String ics = quadro.exportar();

        for (String linha : ics.split("\r\n")) {
            assertTrue(linha.getBytes(StandardCharsets.UTF_8).length <= 75, "linha longa demais: " + linha);
        }
        assertEquals(titulo, LeitorICS.ler(ics).eventos().get(0).getTitulo());
    }
}
