package br.com.tabula.service;

import br.com.tabula.model.DiaSemana;
import br.com.tabula.model.Evento;
import br.com.tabula.model.Importancia;
import br.com.tabula.model.Lembrete;
import br.com.tabula.model.Reuniao;
import br.com.tabula.model.Tarefa;
import br.com.tabula.model.TipoEvento;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Implementação de {@link EventoRepository} com persistência local em arquivo JSON.
 * Salva automaticamente cada alteração (criação, edição e remoção) em disco,
 * preservando a agenda entre execuções do programa.
 */
public class EventoRepositoryArquivo implements EventoRepository {

    private static final DateTimeFormatter HORA_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final Path caminhoArquivo;
    private final Map<Integer, Evento> armazenamento = new LinkedHashMap<>();
    private final AtomicInteger sequenciaId = new AtomicInteger(1);
    private final boolean arquivoExistiaNoInicio;

    /**
     * Cria o repositório usando o arquivo padrão {@code ~/.tabula/eventos.json}.
     */
    public EventoRepositoryArquivo() {
        this(Path.of(System.getProperty("user.home"), ".tabula", "eventos.json"));
    }

    /**
     * Cria o repositório apontando para um caminho específico (útil para testes).
     */
    public EventoRepositoryArquivo(Path caminhoArquivo) {
        this.caminhoArquivo = Objects.requireNonNull(caminhoArquivo, "Caminho do arquivo é obrigatório.");
        this.arquivoExistiaNoInicio = Files.exists(caminhoArquivo);
        if (arquivoExistiaNoInicio) {
            carregarDoDisco();
        }
    }

    /**
     * Indica se já havia uma base salva em disco ao iniciar o programa.
     * Usado para carregar os dados iniciais de exemplo apenas na primeira execução.
     */
    public boolean isPrimeiraExecucao() {
        return !arquivoExistiaNoInicio;
    }

    public Path getCaminhoArquivo() {
        return caminhoArquivo;
    }

    @Override
    public Evento salvar(Evento evento) {
        Objects.requireNonNull(evento, "Evento não pode ser nulo.");
        int novoId = sequenciaId.getAndIncrement();
        evento.setId(novoId);
        armazenamento.put(novoId, evento);
        persistirEmDisco();
        return evento;
    }

    @Override
    public Evento atualizar(Evento evento) {
        Objects.requireNonNull(evento, "Evento não pode ser nulo.");
        if (!armazenamento.containsKey(evento.getId())) {
            throw new IllegalArgumentException("Evento não encontrado para atualização: id=" + evento.getId());
        }
        armazenamento.put(evento.getId(), evento);
        persistirEmDisco();
        return evento;
    }

    @Override
    public boolean remover(int id) {
        boolean removido = armazenamento.remove(id) != null;
        if (removido) {
            persistirEmDisco();
        }
        return removido;
    }

    @Override
    public Optional<Evento> buscarPorId(int id) {
        return Optional.ofNullable(armazenamento.get(id));
    }

    @Override
    public List<Evento> listarTodos() {
        return new ArrayList<>(armazenamento.values());
    }

    // --- Serialização e leitura JSON (sem dependências externas) ---

    private void persistirEmDisco() {
        try {
            Path diretorio = caminhoArquivo.getParent();
            if (diretorio != null) {
                Files.createDirectories(diretorio);
            }
            String json = serializarTodos();
            Path arquivoTemp = caminhoArquivo.resolveSibling(caminhoArquivo.getFileName() + ".tmp");
            Files.writeString(arquivoTemp, json, StandardCharsets.UTF_8);
            Files.move(arquivoTemp, caminhoArquivo,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            // Fallback caso o sistema de arquivos não suporte ATOMIC_MOVE
            try {
                Files.writeString(caminhoArquivo, serializarTodos(), StandardCharsets.UTF_8);
            } catch (IOException fallbackEx) {
                System.err.println("Erro ao salvar eventos em " + caminhoArquivo + ": " + fallbackEx.getMessage());
            }
        }
    }

    private void carregarDoDisco() {
        try {
            String conteudo = Files.readString(caminhoArquivo, StandardCharsets.UTF_8);
            if (conteudo == null || conteudo.isBlank()) {
                return;
            }
            List<Map<String, String>> objetos = JsonSimples.lerArrayObjetos(conteudo);
            int maiorId = 0;
            for (Map<String, String> campos : objetos) {
                Evento evento = reconstruirEvento(campos);
                if (evento != null) {
                    armazenamento.put(evento.getId(), evento);
                    if (evento.getId() > maiorId) {
                        maiorId = evento.getId();
                    }
                }
            }
            sequenciaId.set(maiorId + 1);
        } catch (Exception ex) {
            System.err.println("Aviso: não foi possível ler " + caminhoArquivo + ": " + ex.getMessage());
        }
    }

    private String serializarTodos() {
        StringBuilder sb = new StringBuilder();
        sb.append("[\n");
        int i = 0;
        int total = armazenamento.size();
        for (Evento e : armazenamento.values()) {
            sb.append("  {\n");
            campo(sb, "id", String.valueOf(e.getId()), false, true);
            campo(sb, "tipo", e.getTipo().name(), true, true);
            campo(sb, "titulo", e.getTitulo(), true, true);
            campo(sb, "descricao", e.getDescricao(), true, true);
            campo(sb, "diaSemana", e.getDiaSemana().name(), true, true);
            campo(sb, "horaInicio", e.getHoraInicio().format(HORA_FMT), true, true);
            campo(sb, "duracaoMinutos", String.valueOf(e.getDuracaoMinutos()), false, true);
            campo(sb, "importancia", e.getImportancia().name(), true, true);

            if (e instanceof Reuniao r) {
                campo(sb, "linkOuLocal", r.getLinkOuLocal(), true, false);
            } else if (e instanceof Tarefa t) {
                campo(sb, "concluida", String.valueOf(t.isConcluida()), false, false);
            } else if (e instanceof Lembrete l) {
                campo(sb, "notificarAntes", String.valueOf(l.getNotificarAntes()), false, false);
            }

            sb.append("  }");
            if (++i < total) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("]\n");
        return sb.toString();
    }

    private static void campo(StringBuilder sb, String chave, String valor, boolean comoString, boolean virgula) {
        sb.append("    \"").append(chave).append("\": ");
        if (comoString) {
            sb.append('"').append(JsonSimples.escapar(valor)).append('"');
        } else {
            sb.append(valor);
        }
        if (virgula) {
            sb.append(',');
        }
        sb.append('\n');
    }

    private Evento reconstruirEvento(Map<String, String> c) {
        try {
            int id = Integer.parseInt(c.getOrDefault("id", "0"));
            TipoEvento tipo = TipoEvento.valueOf(c.get("tipo"));
            String titulo = c.getOrDefault("titulo", "Sem título");
            String descricao = c.getOrDefault("descricao", "");
            DiaSemana dia = DiaSemana.valueOf(c.get("diaSemana"));
            LocalTime hora = LocalTime.parse(c.get("horaInicio"), HORA_FMT);
            int duracao = Integer.parseInt(c.get("duracaoMinutos"));
            Importancia importancia = Importancia.valueOf(c.get("importancia"));

            return switch (tipo) {
                case REUNIAO -> new Reuniao(id, titulo, descricao, dia, hora, duracao, importancia,
                        c.getOrDefault("linkOuLocal", ""));
                case TAREFA -> new Tarefa(id, titulo, descricao, dia, hora, duracao, importancia,
                        Boolean.parseBoolean(c.getOrDefault("concluida", "false")));
                case LEMBRETE -> new Lembrete(id, titulo, descricao, dia, hora, duracao, importancia,
                        Integer.parseInt(c.getOrDefault("notificarAntes", "15")));
            };
        } catch (Exception ex) {
            System.err.println("Aviso: evento ignorado ao ler arquivo JSON: " + ex.getMessage());
            return null;
        }
    }

    /**
     * Parser/serializer JSON minimalista e seguro para arrays de objetos planos.
     */
    private static final class JsonSimples {

        static String escapar(String texto) {
            if (texto == null) {
                return "";
            }
            StringBuilder sb = new StringBuilder(texto.length() + 8);
            for (int i = 0; i < texto.length(); i++) {
                char ch = texto.charAt(i);
                switch (ch) {
                    case '"' -> sb.append("\\\"");
                    case '\\' -> sb.append("\\\\");
                    case '\n' -> sb.append("\\n");
                    case '\r' -> sb.append("\\r");
                    case '\t' -> sb.append("\\t");
                    default -> {
                        if (ch < 0x20) {
                            sb.append(String.format("\\u%04x", (int) ch));
                        } else {
                            sb.append(ch);
                        }
                    }
                }
            }
            return sb.toString();
        }

        static List<Map<String, String>> lerArrayObjetos(String json) {
            List<Map<String, String>> lista = new ArrayList<>();
            int[] pos = {0};
            pularEspacos(json, pos);
            if (pos[0] >= json.length() || json.charAt(pos[0]) != '[') {
                return lista;
            }
            pos[0]++; // '['
            while (pos[0] < json.length()) {
                pularEspacos(json, pos);
                if (pos[0] >= json.length() || json.charAt(pos[0]) == ']') {
                    break;
                }
                if (json.charAt(pos[0]) == ',') {
                    pos[0]++;
                    continue;
                }
                if (json.charAt(pos[0]) == '{') {
                    lista.add(lerObjeto(json, pos));
                } else {
                    pos[0]++;
                }
            }
            return lista;
        }

        private static Map<String, String> lerObjeto(String json, int[] pos) {
            Map<String, String> mapa = new LinkedHashMap<>();
            pos[0]++; // '{'
            while (pos[0] < json.length()) {
                pularEspacos(json, pos);
                if (pos[0] >= json.length()) {
                    break;
                }
                char ch = json.charAt(pos[0]);
                if (ch == '}') {
                    pos[0]++;
                    break;
                }
                if (ch == ',') {
                    pos[0]++;
                    continue;
                }
                String chave = lerString(json, pos);
                pularEspacos(json, pos);
                if (pos[0] < json.length() && json.charAt(pos[0]) == ':') {
                    pos[0]++;
                }
                pularEspacos(json, pos);
                String valor = lerValorPrimitivo(json, pos);
                mapa.put(chave, valor);
            }
            return mapa;
        }

        private static String lerString(String json, int[] pos) {
            if (pos[0] >= json.length() || json.charAt(pos[0]) != '"') {
                return "";
            }
            pos[0]++; // abertura '"'
            StringBuilder sb = new StringBuilder();
            while (pos[0] < json.length()) {
                char ch = json.charAt(pos[0]++);
                if (ch == '"') {
                    break;
                }
                if (ch == '\\' && pos[0] < json.length()) {
                    char esc = json.charAt(pos[0]++);
                    switch (esc) {
                        case '"' -> sb.append('"');
                        case '\\' -> sb.append('\\');
                        case '/' -> sb.append('/');
                        case 'n' -> sb.append('\n');
                        case 'r' -> sb.append('\r');
                        case 't' -> sb.append('\t');
                        case 'u' -> {
                            if (pos[0] + 4 <= json.length()) {
                                String hex = json.substring(pos[0], pos[0] + 4);
                                sb.append((char) Integer.parseInt(hex, 16));
                                pos[0] += 4;
                            }
                        }
                        default -> sb.append(esc);
                    }
                } else {
                    sb.append(ch);
                }
            }
            return sb.toString();
        }

        private static String lerValorPrimitivo(String json, int[] pos) {
            if (pos[0] >= json.length()) {
                return "";
            }
            if (json.charAt(pos[0]) == '"') {
                return lerString(json, pos);
            }
            int inicio = pos[0];
            while (pos[0] < json.length()) {
                char ch = json.charAt(pos[0]);
                if (ch == ',' || ch == '}' || Character.isWhitespace(ch)) {
                    break;
                }
                pos[0]++;
            }
            return json.substring(inicio, pos[0]).trim();
        }

        private static void pularEspacos(String json, int[] pos) {
            while (pos[0] < json.length() && Character.isWhitespace(json.charAt(pos[0]))) {
                pos[0]++;
            }
        }
    }
}
