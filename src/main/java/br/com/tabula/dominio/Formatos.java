package br.com.tabula.dominio;

import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Formatação de horas e durações para exibição.
 */
public final class Formatos {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private Formatos() {
    }

    /** Ex.: 09:30 */
    public static String hora(LocalTime hora) {
        return HORA.format(hora);
    }

    /** Ex.: "45 min", "1h", "1h30", "2h05". */
    public static String duracao(Duration duracao) {
        long minutos = duracao.toMinutes();
        if (minutos <= 0) {
            return "0 min";
        }
        long horas = minutos / 60;
        long resto = minutos % 60;
        if (horas == 0) {
            return resto + " min";
        }
        if (resto == 0) {
            return horas + "h";
        }
        return horas + "h" + String.format("%02d", resto);
    }
}
