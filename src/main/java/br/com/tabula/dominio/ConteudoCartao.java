package br.com.tabula.dominio;

import java.util.List;

/**
 * O que um compromisso quer mostrar no seu cartão, sem depender de nenhuma biblioteca gráfica.
 * Cada subclasse de {@link Evento} monta o seu em {@link Evento#desenhar()}; a camada visual
 * só transforma este conteúdo em componentes.
 *
 * @param tipo      tipo do compromisso
 * @param horario   texto do horário (ex.: "09:00–10:30" ou "17:00")
 * @param duracao   texto da duração (ex.: "1h30"); vazio quando não se aplica
 * @param titulo    título
 * @param detalhes  linhas extras, da mais para a menos importante
 * @param concluido true quando o item já foi feito (cartão aparece esmaecido)
 */
public record ConteudoCartao(
        TipoEvento tipo,
        String horario,
        String duracao,
        String titulo,
        List<String> detalhes,
        boolean concluido) {

    public ConteudoCartao {
        detalhes = List.copyOf(detalhes);
    }
}
