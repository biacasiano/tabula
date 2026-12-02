package br.com.tabula.dominio;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventoTest {

    private static final LocalDate DIA = LocalDate.of(2026, 3, 2);

    private static LocalDateTime as(int hora, int minuto) {
        return DIA.atTime(hora, minuto);
    }

    @Test
    void duracaoEhFimMenosInicio() {
        Reuniao reuniao = new Reuniao("Daily", as(9, 0), as(10, 30), Importancia.MEDIA);

        assertEquals(Duration.ofMinutes(90), reuniao.getDuracao());
    }

    @Test
    void rejeitaFimAntesDoInicio() {
        IllegalArgumentException erro = assertThrows(IllegalArgumentException.class,
                () -> new Reuniao("X", as(10, 0), as(9, 0), Importancia.ALTA));

        assertEquals("O fim não pode ser antes do início.", erro.getMessage());
    }

    @Test
    void reuniaoETarefaExigemDuracaoPositiva() {
        assertThrows(IllegalArgumentException.class, () -> new Reuniao("X", as(9, 0), as(9, 0), Importancia.MEDIA));
        assertThrows(IllegalArgumentException.class, () -> new Tarefa("X", as(9, 0), as(9, 0), Importancia.MEDIA));
    }

    @Test
    void lembreteTemDuracaoZeroENaoOcupaTempo() {
        Lembrete lembrete = new Lembrete("Pagar boleto", as(8, 0), Importancia.BAIXA);

        assertEquals(Duration.ZERO, lembrete.getDuracao());
        assertFalse(lembrete.ocupaTempo());
    }

    @Test
    void rejeitaTituloEmBranco() {
        assertThrows(IllegalArgumentException.class, () -> new Tarefa("   ", as(9, 0), as(10, 0), Importancia.MEDIA));
        assertThrows(IllegalArgumentException.class, () -> new Tarefa(null, as(9, 0), as(10, 0), Importancia.MEDIA));
    }

    @Test
    void rejeitaImportanciaNula() {
        assertThrows(IllegalArgumentException.class, () -> new Tarefa("X", as(9, 0), as(10, 0), null));
    }

    @Test
    void rejeitaCompromissoQueAtravessaAMeiaNoite() {
        assertThrows(IllegalArgumentException.class,
                () -> new Reuniao("Plantão", as(23, 0), DIA.plusDays(1).atTime(1, 0), Importancia.ALTA));
    }

    @Test
    void tituloEhAparado() {
        Reuniao reuniao = new Reuniao("  Daily  ", as(9, 0), as(9, 30), Importancia.MEDIA);

        assertEquals("Daily", reuniao.getTitulo());
    }

    @Test
    void periodoInvalidoNaoAlteraOEstado() {
        Reuniao reuniao = new Reuniao("Daily", as(9, 0), as(10, 0), Importancia.MEDIA);

        assertThrows(IllegalArgumentException.class, () -> reuniao.setPeriodo(as(11, 0), as(10, 0)));

        assertEquals(as(9, 0), reuniao.getInicio());
        assertEquals(as(10, 0), reuniao.getFim());
    }

    @Test
    void moverParaDiaMantemOsHorarios() {
        Reuniao reuniao = new Reuniao("Daily", as(9, 0), as(9, 30), Importancia.MEDIA);

        reuniao.moverParaDia(DIA.plusDays(2));

        assertEquals(DIA.plusDays(2).atTime(9, 0), reuniao.getInicio());
        assertEquals(DIA.plusDays(2).atTime(9, 30), reuniao.getFim());
    }

    @Test
    void lembretePodeSerMovidoDeDia() {
        Lembrete lembrete = new Lembrete("Enviar relatório", as(17, 0), Importancia.MEDIA);

        lembrete.moverParaDia(DIA.plusDays(1));

        assertEquals(DIA.plusDays(1).atTime(17, 0), lembrete.getMomento());
    }

    @Test
    void sobreposicaoIgnoraCompromissosColados() {
        Reuniao a = new Reuniao("A", as(9, 0), as(10, 0), Importancia.MEDIA);
        Reuniao b = new Reuniao("B", as(10, 0), as(11, 0), Importancia.MEDIA);
        Reuniao c = new Reuniao("C", as(9, 30), as(10, 30), Importancia.MEDIA);

        assertFalse(a.sobrepoe(b));
        assertFalse(b.sobrepoe(a));
        assertTrue(a.sobrepoe(c));
        assertTrue(c.sobrepoe(a));
        assertTrue(c.sobrepoe(b));
    }

    @Test
    void participantesSaoLimposECopiados() {
        Reuniao reuniao = new Reuniao(null, "Planejamento", as(10, 0), as(12, 0), Importancia.ALTA,
                List.of("Ana", " ", "Bruno", "Ana"), "Sala 3", "");

        assertEquals(List.of("Ana", "Bruno"), reuniao.getParticipantes());
        assertThrows(UnsupportedOperationException.class, () -> reuniao.getParticipantes().add("Carla"));
    }

    @Test
    void semIdUmNovoEhGeradoEIgualdadeUsaOId() {
        Reuniao a = new Reuniao(null, "A", as(9, 0), as(10, 0), Importancia.MEDIA, List.of(), "", "");
        Reuniao b = new Reuniao(null, "A", as(9, 0), as(10, 0), Importancia.MEDIA, List.of(), "", "");
        Reuniao mesmoIdQueA = new Reuniao(a.getId(), "Outro título", as(15, 0), as(16, 0), Importancia.BAIXA,
                List.of(), "", "");

        assertFalse(a.getId().isBlank());
        assertFalse(a.equals(b));
        assertEquals(a, mesmoIdQueA);
        assertEquals(a.hashCode(), mesmoIdQueA.hashCode());
    }

    @Test
    void ordemNaturalEhCronologica() {
        Reuniao tarde = new Reuniao("Tarde", as(15, 0), as(16, 0), Importancia.MEDIA);
        Reuniao manha = new Reuniao("Manhã", as(9, 0), as(10, 0), Importancia.MEDIA);

        assertTrue(manha.compareTo(tarde) < 0);
        assertTrue(tarde.compareTo(manha) > 0);
    }

    @Test
    void cadaTipoDesenhaOSeuCartao() {
        Reuniao reuniao = new Reuniao(null, "Planejamento", as(10, 0), as(12, 0), Importancia.ALTA,
                List.of("Ana", "Bruno", "Carla"), "Sala 3", "https://meet.exemplo.com/x");
        ConteudoCartao cartaoDaReuniao = reuniao.desenhar();

        assertEquals(TipoEvento.REUNIAO, cartaoDaReuniao.tipo());
        assertEquals("10:00–12:00", cartaoDaReuniao.horario());
        assertEquals("2h", cartaoDaReuniao.duracao());
        assertEquals(List.of("Com: Ana, Bruno +1", "Local: Sala 3", "Link: https://meet.exemplo.com/x"),
                cartaoDaReuniao.detalhes());

        Tarefa tarefa = new Tarefa("Escrever", as(15, 0), as(17, 0), Importancia.MEDIA);
        assertEquals(List.of("Pendente"), tarefa.desenhar().detalhes());
        assertFalse(tarefa.desenhar().concluido());
        tarefa.setConcluida(true);
        assertEquals(List.of("Concluída"), tarefa.desenhar().detalhes());
        assertTrue(tarefa.desenhar().concluido());

        ConteudoCartao cartaoDoLembrete = new Lembrete("Enviar", as(8, 0), Importancia.BAIXA).desenhar();
        assertEquals("08:00", cartaoDoLembrete.horario());
        assertEquals("", cartaoDoLembrete.duracao());
        assertTrue(cartaoDoLembrete.detalhes().isEmpty());
    }

    @Test
    void tarefaConcluidaDeixaDeOcuparTempo() {
        Tarefa tarefa = new Tarefa("Escrever", as(15, 0), as(17, 0), Importancia.MEDIA);
        assertTrue(tarefa.ocupaTempo());

        tarefa.setConcluida(true);

        assertFalse(tarefa.ocupaTempo());
    }

    @Test
    void buscaEncontraParticipanteELocalDaReuniao() {
        Reuniao reuniao = new Reuniao(null, "Planejamento", as(10, 0), as(12, 0), Importancia.ALTA,
                List.of("Ana"), "Sala 3", "");

        assertTrue(reuniao.textoParaBusca().contains("Ana"));
        assertTrue(reuniao.textoParaBusca().contains("Sala 3"));
    }
}
