package br.com.tabula.ics;

import br.com.tabula.dominio.Evento;
import br.com.tabula.dominio.FormatoICS;
import br.com.tabula.dominio.Importancia;
import br.com.tabula.dominio.Lembrete;
import br.com.tabula.dominio.Reuniao;
import br.com.tabula.dominio.Tarefa;
import br.com.tabula.dominio.TipoEvento;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lê arquivos iCalendar (.ics), como os exportados pelo Outlook, e converte em compromissos.
 *
 * <p>Regras de conversão:
 * <ul>
 *   <li>VEVENT vira {@link Reuniao}; VTODO vira {@link Tarefa}; evento de dia inteiro ou sem duração vira
 *       {@link Lembrete}. Arquivos exportados pelo próprio tabula voltam exatamente como eram
 *       (propriedades X-TABULA-*).</li>
 *   <li>Horário em UTC (com "Z") é convertido para o fuso do computador; horário com TZID é lido como
 *       horário de parede, sem converter.</li>
 *   <li>Sem DTEND nem DURATION, o compromisso dura 30 minutos. Compromisso que atravessa a meia-noite
 *       é cortado às 23:59 do dia em que começa.</li>
 *   <li>Importância: PRIORITY (1–4 alta, 5 média, 6–9 baixa) ou X-MICROSOFT-CDO-IMPORTANCE.</li>
 *   <li>Recorrência (RRULE) não é expandida: só a primeira ocorrência aparece.</li>
 *   <li>Componente que não puder ser lido (ex.: sem DTSTART) é ignorado e contado em
 *       {@link Resultado#ignorados()}; o resto do arquivo é importado normalmente.</li>
 * </ul>
 */
public final class LeitorICS {

    /** Compromissos lidos e quantidade de componentes que tiveram de ser ignorados. */
    public record Resultado(List<Evento> eventos, int ignorados) {
    }

    private record Propriedade(String nome, Map<String, String> parametros, String valor) {
    }

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss");
    private static final int MINUTOS_PADRAO = 30;

    private LeitorICS() {
    }

    /** Lê o arquivo como UTF-8 (bytes inválidos viram o caractere de substituição em vez de derrubar a leitura). */
    public static Resultado ler(Path arquivo) throws IOException {
        return ler(new String(Files.readAllBytes(arquivo), StandardCharsets.UTF_8));
    }

    public static Resultado ler(String conteudo) {
        List<Evento> eventos = new ArrayList<>();
        int ignorados = 0;

        String componente = null; // "VEVENT" ou "VTODO" enquanto estamos dentro de um
        List<Propriedade> propriedades = null;
        int aninhamento = 0; // componentes internos (ex.: VALARM) que devem ser pulados

        for (String linha : desdobrar(conteudo)) {
            if (linha.isBlank()) {
                continue;
            }
            String maiuscula = linha.trim().toUpperCase(Locale.ROOT);

            if (componente == null) {
                if (maiuscula.equals("BEGIN:VEVENT") || maiuscula.equals("BEGIN:VTODO")) {
                    componente = maiuscula.substring("BEGIN:".length());
                    propriedades = new ArrayList<>();
                    aninhamento = 0;
                }
                continue;
            }

            if (maiuscula.startsWith("BEGIN:")) {
                aninhamento++;
            } else if (maiuscula.startsWith("END:")) {
                if (aninhamento > 0) {
                    aninhamento--;
                } else {
                    try {
                        eventos.add(converter(componente, propriedades));
                    } catch (RuntimeException ex) {
                        // Arquivo de terceiros: um item defeituoso não pode impedir a importação dos demais.
                        ignorados++;
                    }
                    componente = null;
                    propriedades = null;
                }
            } else if (aninhamento == 0) {
                Propriedade propriedade = lerPropriedade(linha);
                if (propriedade != null) {
                    propriedades.add(propriedade);
                }
            }
        }
        return new Resultado(List.copyOf(eventos), ignorados);
    }

    // ------------------------------------------------------------ conversão

    private static Evento converter(String componente, List<Propriedade> propriedades) {
        Propriedade dtstart = primeira(propriedades, "DTSTART");
        if (dtstart == null) {
            throw new IllegalArgumentException("Sem DTSTART.");
        }

        String id = valorDe(propriedades, "UID");
        String tituloBruto = valorDe(propriedades, "SUMMARY");
        String titulo = (tituloBruto == null || tituloBruto.isBlank())
                ? "(sem título)"
                : FormatoICS.desescapar(tituloBruto);
        Importancia importancia = lerImportancia(propriedades);

        String valorInicio = dtstart.valor().trim();
        boolean diaInteiro = "DATE".equalsIgnoreCase(dtstart.parametros().get("VALUE")) || valorInicio.length() == 8;
        if (diaInteiro) {
            LocalDate dia = LocalDate.parse(valorInicio, DateTimeFormatter.BASIC_ISO_DATE);
            return new Lembrete(id, titulo, dia.atStartOfDay(), importancia);
        }

        LocalDateTime inicio = lerDataHora(valorInicio);
        LocalDateTime fim = calcularFim(componente, propriedades, inicio);
        LocalDateTime limiteDoDia = inicio.toLocalDate().atTime(23, 59);
        if (fim.isAfter(limiteDoDia)) {
            fim = limiteDoDia;
        }

        TipoEvento tipo = lerTipo(propriedades, componente);
        if (!fim.isAfter(inicio)) {
            tipo = TipoEvento.LEMBRETE;
        }

        return switch (tipo) {
            case LEMBRETE -> new Lembrete(id, titulo, inicio, importancia);
            case TAREFA -> new Tarefa(id, titulo, inicio, fim, importancia, estaConcluida(propriedades));
            case REUNIAO -> new Reuniao(id, titulo, inicio, fim, importancia,
                    lerParticipantes(propriedades),
                    FormatoICS.desescapar(valorDe(propriedades, "LOCATION")),
                    valorOuVazio(propriedades, "URL").trim());
        };
    }

    private static LocalDateTime calcularFim(String componente, List<Propriedade> propriedades, LocalDateTime inicio) {
        String nomeDoFim = componente.equals("VTODO") ? "DUE" : "DTEND";
        String textoFim = valorDe(propriedades, nomeDoFim);
        if (textoFim != null && textoFim.trim().length() > 8) {
            return lerDataHora(textoFim);
        }
        String duracao = valorDe(propriedades, "DURATION");
        if (duracao != null) {
            try {
                return inicio.plus(Duration.parse(duracao.trim()));
            } catch (DateTimeParseException ignorado) {
                // formato que o Java não entende (ex.: P1W): cai na duração padrão
            }
        }
        return inicio.plusMinutes(MINUTOS_PADRAO);
    }

    private static LocalDateTime lerDataHora(String valor) {
        String texto = valor.trim();
        boolean utc = texto.endsWith("Z") || texto.endsWith("z");
        if (utc) {
            texto = texto.substring(0, texto.length() - 1);
        }
        LocalDateTime dataHora = LocalDateTime.parse(texto, DATA_HORA);
        if (utc) {
            dataHora = dataHora.atOffset(ZoneOffset.UTC).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        }
        return dataHora;
    }

    private static TipoEvento lerTipo(List<Propriedade> propriedades, String componente) {
        String declarado = valorDe(propriedades, "X-TABULA-TIPO");
        if (declarado != null) {
            try {
                return TipoEvento.valueOf(declarado.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignorado) {
                // valor desconhecido: usa o padrão do componente
            }
        }
        return componente.equals("VTODO") ? TipoEvento.TAREFA : TipoEvento.REUNIAO;
    }

    private static Importancia lerImportancia(List<Propriedade> propriedades) {
        String declarada = valorDe(propriedades, "X-TABULA-IMPORTANCIA");
        if (declarada != null) {
            try {
                return Importancia.valueOf(declarada.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ignorado) {
                // segue para PRIORITY
            }
        }
        String prioridade = valorDe(propriedades, "PRIORITY");
        if (prioridade != null) {
            try {
                return Importancia.deIcsPrioridade(Integer.parseInt(prioridade.trim()));
            } catch (NumberFormatException ignorado) {
                // segue para o campo da Microsoft
            }
        }
        String microsoft = valorDe(propriedades, "X-MICROSOFT-CDO-IMPORTANCE");
        if (microsoft != null) {
            switch (microsoft.trim()) {
                case "2" -> {
                    return Importancia.ALTA;
                }
                case "0" -> {
                    return Importancia.BAIXA;
                }
                default -> {
                    // 1 = normal
                }
            }
        }
        return Importancia.MEDIA;
    }

    private static List<String> lerParticipantes(List<Propriedade> propriedades) {
        String doTabula = valorDe(propriedades, "X-TABULA-PARTICIPANTES");
        if (doTabula != null) {
            return dividirLista(doTabula);
        }
        List<String> nomes = new ArrayList<>();
        for (Propriedade propriedade : propriedades) {
            if (!propriedade.nome().equals("ATTENDEE")) {
                continue;
            }
            String nome = propriedade.parametros().get("CN");
            if (nome == null || nome.isBlank()) {
                nome = propriedade.valor().trim();
                if (nome.regionMatches(true, 0, "mailto:", 0, 7)) {
                    nome = nome.substring(7);
                }
            }
            nomes.add(nome);
        }
        return nomes;
    }

    private static boolean estaConcluida(List<Propriedade> propriedades) {
        if ("COMPLETED".equalsIgnoreCase(valorOuVazio(propriedades, "STATUS").trim())) {
            return true;
        }
        try {
            return Integer.parseInt(valorOuVazio(propriedades, "PERCENT-COMPLETE").trim()) == 100;
        } catch (NumberFormatException ignorado) {
            return false;
        }
    }

    // ------------------------------------------------------- leitura de linhas

    /** Junta as linhas dobradas (continuações começam com espaço ou tab). */
    private static List<String> desdobrar(String conteudo) {
        String texto = conteudo.startsWith("﻿") ? conteudo.substring(1) : conteudo;
        List<String> linhas = new ArrayList<>();
        for (String bruta : texto.split("\r\n|\n|\r", -1)) {
            boolean continuacao = !bruta.isEmpty() && (bruta.charAt(0) == ' ' || bruta.charAt(0) == '\t');
            if (continuacao && !linhas.isEmpty()) {
                int ultimo = linhas.size() - 1;
                linhas.set(ultimo, linhas.get(ultimo) + bruta.substring(1));
            } else {
                linhas.add(bruta);
            }
        }
        return linhas;
    }

    /** NOME;PARAM=valor;PARAM="valor":conteúdo */
    private static Propriedade lerPropriedade(String linha) {
        int doisPontos = indiceForaDeAspas(linha, ':');
        if (doisPontos <= 0) {
            return null;
        }
        List<String> partes = dividirForaDeAspas(linha.substring(0, doisPontos), ';');
        String nome = partes.get(0).trim().toUpperCase(Locale.ROOT);
        Map<String, String> parametros = new HashMap<>();
        for (int i = 1; i < partes.size(); i++) {
            String parte = partes.get(i);
            int igual = parte.indexOf('=');
            if (igual > 0) {
                String chave = parte.substring(0, igual).trim().toUpperCase(Locale.ROOT);
                parametros.put(chave, removerAspas(parte.substring(igual + 1).trim()));
            }
        }
        return new Propriedade(nome, parametros, linha.substring(doisPontos + 1));
    }

    private static int indiceForaDeAspas(String texto, char alvo) {
        boolean dentroDeAspas = false;
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '"') {
                dentroDeAspas = !dentroDeAspas;
            } else if (c == alvo && !dentroDeAspas) {
                return i;
            }
        }
        return -1;
    }

    private static List<String> dividirForaDeAspas(String texto, char separador) {
        List<String> partes = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        boolean dentroDeAspas = false;
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '"') {
                dentroDeAspas = !dentroDeAspas;
                atual.append(c);
            } else if (c == separador && !dentroDeAspas) {
                partes.add(atual.toString());
                atual.setLength(0);
            } else {
                atual.append(c);
            }
        }
        partes.add(atual.toString());
        return partes;
    }

    /** Divide uma lista de textos separados por vírgula, respeitando vírgulas escapadas (\,). */
    private static List<String> dividirLista(String texto) {
        List<String> itens = new ArrayList<>();
        StringBuilder atual = new StringBuilder();
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '\\' && i + 1 < texto.length()) {
                atual.append(c).append(texto.charAt(++i));
            } else if (c == ',') {
                itens.add(FormatoICS.desescapar(atual.toString()));
                atual.setLength(0);
            } else {
                atual.append(c);
            }
        }
        itens.add(FormatoICS.desescapar(atual.toString()));
        return itens;
    }

    private static String removerAspas(String texto) {
        if (texto.length() >= 2 && texto.startsWith("\"") && texto.endsWith("\"")) {
            return texto.substring(1, texto.length() - 1);
        }
        return texto;
    }

    private static Propriedade primeira(List<Propriedade> propriedades, String nome) {
        for (Propriedade propriedade : propriedades) {
            if (propriedade.nome().equals(nome)) {
                return propriedade;
            }
        }
        return null;
    }

    private static String valorDe(List<Propriedade> propriedades, String nome) {
        Propriedade propriedade = primeira(propriedades, nome);
        return propriedade == null ? null : propriedade.valor();
    }

    private static String valorOuVazio(List<Propriedade> propriedades, String nome) {
        String valor = valorDe(propriedades, nome);
        return valor == null ? "" : valor;
    }
}
