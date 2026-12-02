package br.com.tabula.agenda;

import br.com.tabula.dominio.Evento;
import br.com.tabula.dominio.Importancia;
import br.com.tabula.dominio.Reuniao;
import br.com.tabula.dominio.TipoEvento;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuadroTest {

    private static final LocalDate QUARTA = LocalDate.of(2026, 3, 4);
    private static final LocalDate SEGUNDA = LocalDate.of(2026, 3, 2);
    private static final LocalDate DOMINGO = LocalDate.of(2026, 3, 8);

    private static Reuniao reuniao(String id, String titulo, int hora) {
        return new Reuniao(id, titulo, SEGUNDA.atTime(hora, 0), SEGUNDA.atTime(hora + 1, 0), Importancia.MEDIA,
                List.of(), "", "");
    }

    private static Quadro quadroComExemplo() {
        Quadro quadro = new Quadro();
        quadro.importarDe(new FonteMock(QUARTA), LocalDate.MIN, LocalDate.MAX);
        return quadro;
    }

    private static FiltroEventos semana() {
        return FiltroEventos.nenhum().noPeriodo(SEGUNDA, DOMINGO);
    }

    // ------------------------------------------------------------------ CRUD

    @Test
    void adicionarComMesmoIdNaoDuplica() {
        Quadro quadro = new Quadro();

        assertTrue(quadro.adicionar(reuniao("1", "A", 9)));
        assertFalse(quadro.adicionar(reuniao("1", "B", 10)));

        assertEquals(1, quadro.tamanho());
        assertEquals("A", quadro.buscar("1").orElseThrow().getTitulo());
    }

    @Test
    void removePeloId() {
        Quadro quadro = new Quadro();
        quadro.adicionar(reuniao("1", "A", 9));

        assertTrue(quadro.remover("1"));
        assertFalse(quadro.remover("1"));
        assertEquals(0, quadro.tamanho());
    }

    @Test
    void substituirTrocaOCompromissoDeMesmoId() {
        Quadro quadro = new Quadro();
        quadro.adicionar(reuniao("1", "Antigo", 9));

        quadro.substituir(reuniao("1", "Novo", 14));

        assertEquals(1, quadro.tamanho());
        assertEquals("Novo", quadro.buscar("1").orElseThrow().getTitulo());
    }

    @Test
    void substituirIdDesconhecidoFalha() {
        Quadro quadro = new Quadro();

        assertThrows(IllegalArgumentException.class, () -> quadro.substituir(reuniao("x", "A", 9)));
    }

    @Test
    void listaEmOrdemCronologica() {
        Quadro quadro = new Quadro();
        quadro.adicionar(reuniao("3", "Tarde", 15));
        quadro.adicionar(reuniao("1", "Manhã", 9));
        quadro.adicionar(reuniao("2", "Meio-dia", 12));

        List<String> titulos = quadro.listar().stream().map(Evento::getTitulo).toList();

        assertEquals(List.of("Manhã", "Meio-dia", "Tarde"), titulos);
    }

    // --------------------------------------------------------------- semana

    @Test
    void semanaComecaNaSegunda() {
        assertEquals(SEGUNDA, Quadro.inicioDaSemana(QUARTA));
        assertEquals(SEGUNDA, Quadro.inicioDaSemana(SEGUNDA));
        assertEquals(SEGUNDA, Quadro.inicioDaSemana(DOMINGO));
    }

    @Test
    void semanaEDiaDoExemplo() {
        Quadro quadro = quadroComExemplo();

        assertEquals(23, quadro.tamanho());
        assertEquals(21, quadro.daSemana(QUARTA).size());
        assertEquals(5, quadro.doDia(SEGUNDA).size());
        assertTrue(quadro.doDia(DOMINGO).isEmpty());
    }

    @Test
    void importarDuasVezesNaoDuplica() {
        Quadro quadro = quadroComExemplo();

        List<Evento> segundaImportacao = quadro.importarDe(new FonteMock(QUARTA), LocalDate.MIN, LocalDate.MAX);

        assertTrue(segundaImportacao.isEmpty());
        assertEquals(23, quadro.tamanho());
    }

    // --------------------------------------------------------------- filtros

    @Test
    void filtraPorImportancia() {
        List<Evento> altas = quadroComExemplo()
                .filtrar(semana().comImportancias(List.of(Importancia.ALTA)));

        assertEquals(4, altas.size());
        assertTrue(altas.stream().allMatch(evento -> evento.getImportancia() == Importancia.ALTA));
    }

    @Test
    void filtraPorTipo() {
        List<Evento> lembretes = quadroComExemplo()
                .filtrar(semana().comTipos(List.of(TipoEvento.LEMBRETE)));

        assertEquals(3, lembretes.size());
    }

    @Test
    void filtraPorTextoSemDiferenciarAcentosNemMaiusculas() {
        Quadro quadro = quadroComExemplo();

        List<Evento> porTitulo = quadro.filtrar(semana().comTexto("CAFE"));
        List<Evento> porParticipante = quadro.filtrar(semana().comTexto("helena"));

        assertEquals(1, porTitulo.size());
        assertEquals("Café com mentor", porTitulo.get(0).getTitulo());
        assertEquals(porTitulo, porParticipante);
    }

    @Test
    void criteriosSeCombinamComE() {
        List<Evento> altasReunioes = quadroComExemplo().filtrar(semana()
                .comImportancias(List.of(Importancia.ALTA))
                .comTipos(List.of(TipoEvento.REUNIAO)));

        // Planejamento, Workshop e Apresentação da sprint (a quarta ALTA da semana é um lembrete).
        assertEquals(3, altasReunioes.size());
    }

    @Test
    void filtroDeDiaSoDevolveOQueAconteceNoDia() {
        List<Evento> daTerca = quadroComExemplo().filtrar(FiltroEventos.doDia(SEGUNDA.plusDays(1)));

        assertEquals(4, daTerca.size());
        assertTrue(daTerca.stream().allMatch(evento -> evento.getData().equals(SEGUNDA.plusDays(1))));
    }

    @Test
    void periodoInvertidoEhRecusado() {
        assertThrows(IllegalArgumentException.class, () -> FiltroEventos.nenhum().noPeriodo(DOMINGO, SEGUNDA));
    }

    @Test
    void filtroVazioAceitaTudo() {
        Quadro quadro = quadroComExemplo();

        assertEquals(quadro.tamanho(), quadro.filtrar(FiltroEventos.nenhum()).size());
    }

    // ------------------------------------------------------------ exportação

    @Test
    void exportaUmCalendarioComUmComponentePorCompromisso() {
        Quadro quadro = quadroComExemplo();

        String ics = quadro.exportar();

        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"));
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"));
        int componentes = contar(ics, "BEGIN:VEVENT") + contar(ics, "BEGIN:VTODO");
        assertEquals(quadro.tamanho(), componentes);
    }

    private static int contar(String texto, String trecho) {
        int total = 0;
        int posicao = texto.indexOf(trecho);
        while (posicao >= 0) {
            total++;
            posicao = texto.indexOf(trecho, posicao + trecho.length());
        }
        return total;
    }
}
