package br.com.tabula.dominio;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Funções de baixo nível do formato iCalendar (RFC 5545): escape de texto, datas e dobra de linhas.
 */
public final class FormatoICS {

    public static final String CRLF = "\r\n";

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss");

    private FormatoICS() {
    }

    /** Escapa barra invertida, ponto e vírgula, vírgula e quebras de linha. */
    public static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder saida = new StringBuilder(texto.length() + 8);
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '\\' -> saida.append("\\\\");
                case ';' -> saida.append("\\;");
                case ',' -> saida.append("\\,");
                case '\n' -> saida.append("\\n");
                case '\r' -> {
                    // ignorado: o \n já vira "\n"
                }
                default -> saida.append(c);
            }
        }
        return saida.toString();
    }

    /** Desfaz {@link #escapar(String)}. */
    public static String desescapar(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder saida = new StringBuilder(texto.length());
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '\\' && i + 1 < texto.length()) {
                char proximo = texto.charAt(++i);
                switch (proximo) {
                    case 'n', 'N' -> saida.append('\n');
                    default -> saida.append(proximo);
                }
            } else {
                saida.append(c);
            }
        }
        return saida.toString();
    }

    /** Data e hora "flutuante" (sem fuso), ex.: 20261202T093000. */
    public static String dataHora(LocalDateTime dataHora) {
        return DATA_HORA.format(dataHora);
    }

    /** Instante atual em UTC, ex.: 20261202T123000Z. Usado em DTSTAMP. */
    public static String agoraUtc() {
        return DATA_HORA.format(LocalDateTime.now(ZoneOffset.UTC)) + "Z";
    }

    /**
     * Dobra a linha para no máximo 75 bytes (UTF-8) por linha física, como manda a RFC.
     * As continuações começam com um espaço. O resultado termina com CRLF.
     */
    public static String dobrar(String linha) {
        StringBuilder saida = new StringBuilder(linha.length() + 16);
        int bytesNaLinha = 0;
        int i = 0;
        while (i < linha.length()) {
            int ponto = linha.codePointAt(i);
            int caracteres = Character.charCount(ponto);
            int bytes = new String(Character.toChars(ponto)).getBytes(StandardCharsets.UTF_8).length;
            if (bytesNaLinha + bytes > 75) {
                saida.append(CRLF).append(' ');
                bytesNaLinha = 1;
            }
            saida.appendCodePoint(ponto);
            bytesNaLinha += bytes;
            i += caracteres;
        }
        return saida.append(CRLF).toString();
    }
}
