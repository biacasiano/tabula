package br.com.tabula.dominio;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Compromisso com outras pessoas: participantes, local e/ou link de videochamada.
 */
public class Reuniao extends Evento {

    private List<String> participantes = List.of();
    private String local = "";
    private String link = "";

    public Reuniao(String id, String titulo, LocalDateTime inicio, LocalDateTime fim, Importancia importancia,
                   Collection<String> participantes, String local, String link) {
        super(id, titulo, inicio, fim, importancia);
        setParticipantes(participantes);
        setLocal(local);
        setLink(link);
    }

    public Reuniao(String titulo, LocalDateTime inicio, LocalDateTime fim, Importancia importancia) {
        this(null, titulo, inicio, fim, importancia, List.of(), "", "");
    }

    /** Lista imutável, sem nomes em branco nem repetidos. */
    public List<String> getParticipantes() {
        return participantes;
    }

    public void setParticipantes(Collection<String> novos) {
        if (novos == null) {
            this.participantes = List.of();
            return;
        }
        this.participantes = novos.stream()
                .filter(nome -> nome != null && !nome.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
    }

    public String getLocal() {
        return local;
    }

    public void setLocal(String novoLocal) {
        this.local = novoLocal == null ? "" : novoLocal.trim();
    }

    public String getLink() {
        return link;
    }

    public void setLink(String novoLink) {
        this.link = novoLink == null ? "" : novoLink.trim();
    }

    @Override
    public TipoEvento getTipo() {
        return TipoEvento.REUNIAO;
    }

    @Override
    public boolean ocupaTempo() {
        return true;
    }

    @Override
    public ConteudoCartao desenhar() {
        List<String> detalhes = new ArrayList<>();
        if (!participantes.isEmpty()) {
            detalhes.add("Com: " + resumirParticipantes());
        }
        if (!local.isEmpty()) {
            detalhes.add("Local: " + local);
        }
        if (!link.isEmpty()) {
            detalhes.add("Link: " + link);
        }
        return montarCartao(detalhes, false);
    }

    @Override
    public String textoParaBusca() {
        return super.textoParaBusca() + " " + String.join(" ", participantes) + " " + local;
    }

    @Override
    protected List<String> propriedadesICS() {
        List<String> linhas = new ArrayList<>();
        if (!local.isEmpty()) {
            linhas.add("LOCATION:" + FormatoICS.escapar(local));
        }
        if (!link.isEmpty()) {
            linhas.add("URL:" + link);
        }
        if (!participantes.isEmpty()) {
            linhas.add("X-TABULA-PARTICIPANTES:" + participantes.stream()
                    .map(FormatoICS::escapar)
                    .collect(Collectors.joining(",")));
        }
        return linhas;
    }

    private String resumirParticipantes() {
        if (participantes.size() <= 2) {
            return String.join(", ", participantes);
        }
        return String.join(", ", participantes.subList(0, 2)) + " +" + (participantes.size() - 2);
    }
}
