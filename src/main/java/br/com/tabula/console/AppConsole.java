package br.com.tabula.console;

import br.com.tabula.agenda.FonteDeAgenda;
import br.com.tabula.agenda.FonteMock;
import br.com.tabula.agenda.Quadro;
import br.com.tabula.agenda.ResumoDoPeriodo;
import br.com.tabula.agenda.ServicoDeConflitos;
import br.com.tabula.dominio.ConteudoCartao;
import br.com.tabula.dominio.Evento;
import br.com.tabula.dominio.Formatos;
import br.com.tabula.dominio.Importancia;
import br.com.tabula.ics.FonteArquivoICS;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Versão de console do tabula (passo 2 do roteiro): mostra a semana como texto, com uma barra por
 * compromisso proporcional à duração. Serve para testar o domínio sem a interface gráfica.
 *
 * <pre>
 * mvn compile exec:java                                  (dados de teste, semana atual)
 * mvn compile exec:java -Dexec.args="agenda.ics"         (arquivo .ics)
 * mvn compile exec:java -Dexec.args="agenda.ics 2026-03-04"   (semana que contém essa data)
 * </pre>
 */
public final class AppConsole {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter FORMATO_DIA = DateTimeFormatter.ofPattern("EEEE, dd/MM/uuuu", PT_BR);
    private static final int MAXIMO_DA_BARRA = 24;

    private AppConsole() {
    }

    public static void main(String[] args) {
        LocalDate referencia = args.length > 1 ? LocalDate.parse(args[1]) : LocalDate.now();
        // A mesma interface, duas implementações: o resto do programa não percebe a diferença.
        FonteDeAgenda fonte = args.length > 0 ? new FonteArquivoICS(Path.of(args[0])) : new FonteMock(referencia);

        LocalDate segunda = Quadro.inicioDaSemana(referencia);
        Quadro quadro = new Quadro();
        quadro.importarDe(fonte, segunda, segunda.plusDays(6));

        imprimirSemana(quadro, segunda);
    }

    private static void imprimirSemana(Quadro quadro, LocalDate segunda) {
        ServicoDeConflitos servico = new ServicoDeConflitos();
        List<Evento> semana = quadro.daSemana(segunda);
        Set<String> emConflito = servico.idsEmConflito(semana);

        System.out.println("tabula - semana de " + segunda + " a " + segunda.plusDays(6));
        System.out.println();

        for (int i = 0; i < 7; i++) {
            LocalDate dia = segunda.plusDays(i);
            System.out.println("== " + capitalizar(FORMATO_DIA.format(dia)) + " ==");
            List<Evento> doDia = quadro.doDia(dia);
            if (doDia.isEmpty()) {
                System.out.println("   (sem compromissos)");
            }
            for (Evento evento : doDia) {
                imprimirEvento(evento, emConflito.contains(evento.getId()));
            }
            System.out.println();
        }

        imprimirResumo(ResumoDoPeriodo.de(semana, servico));
    }

    private static void imprimirEvento(Evento evento, boolean emConflito) {
        ConteudoCartao cartao = evento.desenhar();
        long minutos = evento.getDuracao().toMinutes();
        // Uma "#" a cada 15 minutos; lembretes (sem duração) aparecem como "*".
        String barra = minutos == 0
                ? "*"
                : "#".repeat(Math.min(MAXIMO_DA_BARRA, (int) Math.ceil(minutos / 15.0)));
        System.out.printf("   %-11s %-" + MAXIMO_DA_BARRA + "s %-5s %-9s %s%s%n",
                cartao.horario(),
                barra,
                evento.getImportancia().name(),
                evento.getTipo().getRotulo(),
                evento.getTitulo(),
                emConflito ? "   <-- CONFLITO" : "");
    }

    private static void imprimirResumo(ResumoDoPeriodo resumo) {
        System.out.println("---- Resumo da semana ----");
        System.out.println("Compromissos:    " + resumo.total());
        System.out.println("Em reuniões:     " + Formatos.duracao(resumo.tempoEmReunioes()));
        System.out.println("Tempo ocupado:   " + Formatos.duracao(resumo.tempoOcupado()));
        for (Importancia importancia : Importancia.values()) {
            System.out.printf("Importância %-6s %d%n", importancia.getRotulo() + ":", resumo.porImportancia().get(importancia));
        }
        System.out.println("Conflitos:       " + resumo.conflitos());
    }

    private static String capitalizar(String texto) {
        return texto.isEmpty() ? texto : texto.substring(0, 1).toUpperCase(PT_BR) + texto.substring(1);
    }
}
