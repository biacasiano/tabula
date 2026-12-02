package br.com.tabula.ics;

import br.com.tabula.agenda.FonteDeAgenda;
import br.com.tabula.dominio.Evento;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Fonte de agenda que lê um arquivo .ics (por exemplo, exportado do Outlook).
 * Veja em {@link LeitorICS} o que é e o que não é convertido.
 */
public class FonteArquivoICS implements FonteDeAgenda {

    private final Path arquivo;
    private int ignorados;

    public FonteArquivoICS(Path arquivo) {
        this.arquivo = Objects.requireNonNull(arquivo, "arquivo");
    }

    /**
     * @throws UncheckedIOException se o arquivo não puder ser lido
     */
    @Override
    public List<Evento> buscarEventos(LocalDate inicio, LocalDate fim) {
        if (fim.isBefore(inicio)) {
            throw new IllegalArgumentException("O fim do período não pode ser antes do início.");
        }
        try {
            LeitorICS.Resultado resultado = LeitorICS.ler(arquivo);
            ignorados = resultado.ignorados();
            return resultado.eventos().stream()
                    .filter(evento -> !evento.getData().isBefore(inicio) && !evento.getData().isAfter(fim))
                    .toList();
        } catch (IOException ex) {
            throw new UncheckedIOException("Não foi possível ler o arquivo " + arquivo + ".", ex);
        }
    }

    /** Quantos componentes do arquivo foram ignorados na última leitura. */
    public int getIgnorados() {
        return ignorados;
    }
}
