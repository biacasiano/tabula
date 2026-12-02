package br.com.tabula.agenda;

import br.com.tabula.dominio.Evento;
import br.com.tabula.dominio.Importancia;
import br.com.tabula.dominio.TipoEvento;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Critérios de filtragem. Imutável: cada {@code comXxx} devolve um filtro novo.
 *
 * <p>Critério vazio significa "não filtrar por isso": sem importâncias marcadas, todas passam;
 * sem tipos marcados, todos passam; texto vazio, qualquer texto passa.
 * Os critérios se combinam com "E".
 */
public final class FiltroEventos {

    private static final FiltroEventos NENHUM = new FiltroEventos(null, null, Set.of(), Set.of(), "");

    private final LocalDate de;
    private final LocalDate ate;
    private final Set<Importancia> importancias;
    private final Set<TipoEvento> tipos;
    private final String texto;

    private FiltroEventos(LocalDate de, LocalDate ate, Set<Importancia> importancias, Set<TipoEvento> tipos,
                          String texto) {
        this.de = de;
        this.ate = ate;
        this.importancias = importancias;
        this.tipos = tipos;
        this.texto = texto;
    }

    /** Filtro que aceita tudo. */
    public static FiltroEventos nenhum() {
        return NENHUM;
    }

    /** Atalho: só compromissos de um dia. */
    public static FiltroEventos doDia(LocalDate dia) {
        return NENHUM.noPeriodo(dia, dia);
    }

    /** Só compromissos entre as datas (inclusive). Qualquer ponta pode ser nula para deixar aberta. */
    public FiltroEventos noPeriodo(LocalDate de, LocalDate ate) {
        if (de != null && ate != null && ate.isBefore(de)) {
            throw new IllegalArgumentException("O fim do período não pode ser antes do início.");
        }
        return new FiltroEventos(de, ate, importancias, tipos, texto);
    }

    public FiltroEventos comImportancias(Collection<Importancia> valores) {
        Set<Importancia> copia = EnumSet.noneOf(Importancia.class);
        if (valores != null) {
            copia.addAll(valores);
        }
        return new FiltroEventos(de, ate, Collections.unmodifiableSet(copia), tipos, texto);
    }

    public FiltroEventos comTipos(Collection<TipoEvento> valores) {
        Set<TipoEvento> copia = EnumSet.noneOf(TipoEvento.class);
        if (valores != null) {
            copia.addAll(valores);
        }
        return new FiltroEventos(de, ate, importancias, Collections.unmodifiableSet(copia), texto);
    }

    /** Busca por parte do texto, ignorando maiúsculas e acentos ("cafe" encontra "Café"). */
    public FiltroEventos comTexto(String valor) {
        return new FiltroEventos(de, ate, importancias, tipos, valor == null ? "" : normalizar(valor));
    }

    public boolean aceita(Evento evento) {
        LocalDate dia = evento.getData();
        if (de != null && dia.isBefore(de)) {
            return false;
        }
        if (ate != null && dia.isAfter(ate)) {
            return false;
        }
        if (!importancias.isEmpty() && !importancias.contains(evento.getImportancia())) {
            return false;
        }
        if (!tipos.isEmpty() && !tipos.contains(evento.getTipo())) {
            return false;
        }
        return texto.isEmpty() || normalizar(evento.textoParaBusca()).contains(texto);
    }

    private static String normalizar(String valor) {
        String semAcento = Normalizer.normalize(valor, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return semAcento.toLowerCase(Locale.ROOT).trim();
    }
}
