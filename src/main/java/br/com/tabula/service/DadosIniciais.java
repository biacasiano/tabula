package br.com.tabula.service;

import br.com.tabula.model.DiaSemana;
import br.com.tabula.model.Importancia;
import br.com.tabula.model.Lembrete;
import br.com.tabula.model.Reuniao;
import br.com.tabula.model.Tarefa;
import java.time.LocalTime;

/**
 * Popula a agenda com eventos iniciais variados para demonstração visual
 * de tipos (cores), durações (alturas) e importâncias (opacidades).
 */
public final class DadosIniciais {

    private DadosIniciais() {
    }

    public static void carregar(AgendaService service) {
        service.adicionar(new Reuniao(
                0,
                "Daily da equipe",
                "Alinhamento rápido de progresso e impedimentos do dia.",
                DiaSemana.SEGUNDA,
                LocalTime.of(9, 0),
                45,
                Importancia.MEDIA,
                "meet.google.com/tabula-daily"
        ));

        service.adicionar(new Reuniao(
                0,
                "Planejamento de sprint",
                "Definição de metas, estimativas e backlog da próxima sprint.",
                DiaSemana.TERCA,
                LocalTime.of(14, 0),
                120,
                Importancia.URGENTE,
                "Sala 3B / Google Meet"
        ));

        service.adicionar(new Tarefa(
                0,
                "Revisar pull requests",
                "Analisar PRs abertos do módulo de autenticação e testes.",
                DiaSemana.QUARTA,
                LocalTime.of(10, 0),
                90,
                Importancia.ALTA,
                false
        ));

        service.adicionar(new Tarefa(
                0,
                "Treino na academia",
                "Treino funcional e cardio matinal.",
                DiaSemana.QUINTA,
                LocalTime.of(7, 30),
                60,
                Importancia.BAIXA,
                true
        ));

        service.adicionar(new Lembrete(
                0,
                "Pagar contas do mês",
                "Energia, internet e fatura do cartão antes do vencimento.",
                DiaSemana.SEXTA,
                LocalTime.of(12, 0),
                45,
                Importancia.ALTA,
                30
        ));

        service.adicionar(new Lembrete(
                0,
                "Ligar para a mãe",
                "Combinar o almoço de família da próxima semana.",
                DiaSemana.DOMINGO,
                LocalTime.of(18, 0),
                45,
                Importancia.BAIXA,
                15
        ));
    }
}
