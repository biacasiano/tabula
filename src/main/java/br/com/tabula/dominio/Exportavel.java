package br.com.tabula.dominio;

/**
 * Algo que sabe se exportar como texto no formato iCalendar (.ics).
 * Implementada por {@link Evento} (um componente VEVENT/VTODO) e pelo Quadro (o calendário inteiro).
 */
public interface Exportavel {

    /** Texto iCalendar, com linhas terminadas em CRLF. */
    String exportar();
}
