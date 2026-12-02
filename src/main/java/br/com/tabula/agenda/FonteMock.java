package br.com.tabula.agenda;

import br.com.tabula.dominio.Evento;
import br.com.tabula.dominio.Importancia;
import br.com.tabula.dominio.Lembrete;
import br.com.tabula.dominio.Reuniao;
import br.com.tabula.dominio.Tarefa;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Dados de teste: uma semana cheia (21 compromissos, com dois conflitos de propósito)
 * mais dois compromissos na semana seguinte.
 *
 * <p>Os ids são fixos para uma mesma semana, então importar duas vezes não duplica.
 */
public class FonteMock implements FonteDeAgenda {

    private static final String[] TIME = {"Ana", "Bruno", "Carla", "Diego"};

    private final LocalDate segunda;

    /** Semana atual. */
    public FonteMock() {
        this(LocalDate.now());
    }

    /** Semana que contém a data de referência (útil em testes). */
    public FonteMock(LocalDate referencia) {
        this.segunda = Quadro.inicioDaSemana(referencia);
    }

    @Override
    public List<Evento> buscarEventos(LocalDate inicio, LocalDate fim) {
        if (fim.isBefore(inicio)) {
            throw new IllegalArgumentException("O fim do período não pode ser antes do início.");
        }
        return gerar().stream()
                .filter(evento -> !evento.getData().isBefore(inicio) && !evento.getData().isAfter(fim))
                .toList();
    }

    private List<Evento> gerar() {
        String p = "mock-" + segunda + "-";
        List<Evento> eventos = new ArrayList<>();

        // Segunda
        eventos.add(reuniao(p + "r1", 0, "09:00", "09:30", "Daily do time", Importancia.MEDIA,
                "", "https://meet.exemplo.com/daily", TIME));
        eventos.add(reuniao(p + "r2", 0, "10:00", "12:00", "Planejamento do trimestre", Importancia.ALTA,
                "Sala 3", "", "Diretoria", "Marina", "Paulo"));
        eventos.add(reuniao(p + "r3", 0, "11:00", "11:45", "1:1 com gestor", Importancia.MEDIA,
                "Sala 1", "", "Marina"));
        eventos.add(tarefa(p + "t1", 0, "14:00", "15:00", "Revisar pull requests", Importancia.BAIXA, true));
        eventos.add(lembrete(p + "l1", 0, "17:00", "Enviar relatório semanal", Importancia.MEDIA));

        // Terça
        eventos.add(reuniao(p + "r4", 1, "09:00", "09:30", "Daily do time", Importancia.MEDIA,
                "", "https://meet.exemplo.com/daily", TIME));
        eventos.add(tarefa(p + "t2", 1, "10:00", "12:00", "Preparar apresentação", Importancia.MEDIA, false));
        eventos.add(reuniao(p + "r5", 1, "13:30", "15:30", "Workshop com cliente", Importancia.ALTA,
                "Auditório", "", "Cliente Alfa", "Marina", "Paulo"));
        eventos.add(reuniao(p + "r6", 1, "16:00", "16:45", "Alinhamento de design", Importancia.MEDIA,
                "", "https://meet.exemplo.com/design", "Carla", "Fernanda"));

        // Quarta
        eventos.add(reuniao(p + "r7", 2, "09:00", "09:30", "Daily do time", Importancia.MEDIA,
                "", "https://meet.exemplo.com/daily", TIME));
        eventos.add(reuniao(p + "r8", 2, "10:00", "11:00", "Entrevista de candidato", Importancia.MEDIA,
                "Sala 2", "", "Candidato", "RH"));
        eventos.add(tarefa(p + "t3", 2, "15:00", "17:00", "Escrever documentação", Importancia.MEDIA, false));
        eventos.add(lembrete(p + "l2", 2, "18:00", "Pagar mensalidade da faculdade", Importancia.BAIXA));

        // Quinta
        eventos.add(reuniao(p + "r9", 3, "09:00", "09:30", "Daily do time", Importancia.MEDIA,
                "", "https://meet.exemplo.com/daily", TIME));
        eventos.add(reuniao(p + "r10", 3, "11:00", "12:30", "Apresentação da sprint", Importancia.ALTA,
                "Auditório", "", "Diretoria", "Marina", "Time de produto"));
        eventos.add(reuniao(p + "r11", 3, "14:00", "14:30", "Café com mentor", Importancia.BAIXA,
                "Copa", "", "Helena"));
        eventos.add(reuniao(p + "r12", 3, "14:15", "15:15", "Treinamento de segurança", Importancia.MEDIA,
                "", "https://meet.exemplo.com/treinamento", "TI"));

        // Sexta
        eventos.add(reuniao(p + "r13", 4, "09:00", "09:30", "Daily do time", Importancia.MEDIA,
                "", "https://meet.exemplo.com/daily", TIME));
        eventos.add(reuniao(p + "r14", 4, "10:00", "11:00", "Retrospectiva da sprint", Importancia.MEDIA,
                "", "https://meet.exemplo.com/retro", TIME));
        eventos.add(lembrete(p + "l3", 4, "15:00", "Entregar projeto de P.O.O.", Importancia.ALTA));
        eventos.add(reuniao(p + "r15", 4, "16:30", "17:30", "Happy hour do time", Importancia.BAIXA,
                "Bar da esquina", "", TIME));

        // Semana seguinte
        eventos.add(reuniao(p + "r16", 7, "10:00", "11:00", "Kickoff do próximo ciclo", Importancia.ALTA,
                "Sala 3", "", "Diretoria", "Marina"));
        eventos.add(tarefa(p + "t4", 7, "14:00", "15:30", "Revisar metas", Importancia.MEDIA, false));

        return eventos;
    }

    private LocalDateTime em(int diasAposSegunda, String hora) {
        return segunda.plusDays(diasAposSegunda).atTime(LocalTime.parse(hora));
    }

    private Reuniao reuniao(String id, int dia, String de, String ate, String titulo, Importancia importancia,
                            String local, String link, String... pessoas) {
        return new Reuniao(id, titulo, em(dia, de), em(dia, ate), importancia, List.of(pessoas), local, link);
    }

    private Tarefa tarefa(String id, int dia, String de, String ate, String titulo, Importancia importancia,
                          boolean concluida) {
        return new Tarefa(id, titulo, em(dia, de), em(dia, ate), importancia, concluida);
    }

    private Lembrete lembrete(String id, int dia, String hora, String titulo, Importancia importancia) {
        return new Lembrete(id, titulo, em(dia, hora), importancia);
    }
}
