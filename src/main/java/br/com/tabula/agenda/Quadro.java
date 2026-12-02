package br.com.tabula.agenda;

import br.com.tabula.dominio.Evento;
import br.com.tabula.dominio.Exportavel;
import br.com.tabula.dominio.FormatoICS;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * O quadro: guarda os compromissos, aplica filtros e devolve tudo em ordem cronológica.
 * Não sabe nada de tela nem de onde os dados vieram.
 */
public class Quadro implements Filtravel, Exportavel {

    private final Map<String, Evento> eventos = new LinkedHashMap<>();

    /**
     * Adiciona um compromisso.
     *
     * @return false (e não faz nada) se já existe um compromisso com o mesmo id
     */
    public boolean adicionar(Evento evento) {
        Objects.requireNonNull(evento, "evento");
        return eventos.putIfAbsent(evento.getId(), evento) == null;
    }

    /**
     * Troca o compromisso que tem o mesmo id (usado ao editar).
     *
     * @throws IllegalArgumentException se não existir compromisso com esse id
     */
    public void substituir(Evento evento) {
        Objects.requireNonNull(evento, "evento");
        if (!eventos.containsKey(evento.getId())) {
            throw new IllegalArgumentException("Compromisso não encontrado no quadro.");
        }
        eventos.put(evento.getId(), evento);
    }

    /** @return true se existia e foi removido */
    public boolean remover(String id) {
        return eventos.remove(id) != null;
    }

    public Optional<Evento> buscar(String id) {
        return Optional.ofNullable(eventos.get(id));
    }

    public int tamanho() {
        return eventos.size();
    }

    /** Todos os compromissos, em ordem cronológica. */
    public List<Evento> listar() {
        return filtrar(FiltroEventos.nenhum());
    }

    public List<Evento> doDia(LocalDate dia) {
        return filtrar(FiltroEventos.doDia(dia));
    }

    /** Compromissos da semana (segunda a domingo) que contém o dia informado. */
    public List<Evento> daSemana(LocalDate qualquerDiaDaSemana) {
        LocalDate segunda = inicioDaSemana(qualquerDiaDaSemana);
        return filtrar(FiltroEventos.nenhum().noPeriodo(segunda, segunda.plusDays(6)));
    }

    public static LocalDate inicioDaSemana(LocalDate dia) {
        return dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    @Override
    public List<Evento> filtrar(FiltroEventos filtro) {
        Objects.requireNonNull(filtro, "filtro");
        return eventos.values().stream()
                .filter(filtro::aceita)
                .sorted()
                .toList();
    }

    /**
     * Traz compromissos de uma fonte de agenda. Os que já estão no quadro (mesmo id) são ignorados,
     * então importar duas vezes não duplica nada.
     *
     * @return só os compromissos que foram de fato adicionados
     */
    public List<Evento> importarDe(FonteDeAgenda fonte, LocalDate inicio, LocalDate fim) {
        Objects.requireNonNull(fonte, "fonte");
        List<Evento> adicionados = new ArrayList<>();
        for (Evento evento : fonte.buscarEventos(inicio, fim)) {
            if (adicionar(evento)) {
                adicionados.add(evento);
            }
        }
        return List.copyOf(adicionados);
    }

    /** O quadro inteiro como um calendário iCalendar (.ics). */
    @Override
    public String exportar() {
        StringBuilder ics = new StringBuilder();
        ics.append("BEGIN:VCALENDAR").append(FormatoICS.CRLF);
        ics.append("VERSION:2.0").append(FormatoICS.CRLF);
        ics.append("PRODID:-//tabula//Quadro visual de agenda//PT").append(FormatoICS.CRLF);
        ics.append("CALSCALE:GREGORIAN").append(FormatoICS.CRLF);
        for (Evento evento : listar()) {
            ics.append(evento.exportar());
        }
        ics.append("END:VCALENDAR").append(FormatoICS.CRLF);
        return ics.toString();
    }
}
