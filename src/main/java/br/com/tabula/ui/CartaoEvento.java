package br.com.tabula.ui;

import br.com.tabula.dominio.ConteudoCartao;
import br.com.tabula.dominio.Evento;
import br.com.tabula.dominio.TipoEvento;
import javafx.geometry.Pos;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Cartão de um compromisso no quadro.
 *
 * <ul>
 *   <li>a <b>cor</b> vem da importância (classes CSS cartao-alta/media/baixa);</li>
 *   <li>a <b>altura</b> cresce com a duração;</li>
 *   <li>borda tracejada e "!" indicam conflito de horário;</li>
 *   <li>o conteúdo vem de {@link Evento#desenhar()}: cada tipo de compromisso decide o que mostrar.</li>
 * </ul>
 * Duplo clique edita, botão direito abre o menu, arrastar para outra coluna remarca o dia.
 */
public class CartaoEvento extends VBox {

    /** O que o cartão pode pedir à tela principal. */
    public record Acoes(Consumer<Evento> editar, Consumer<Evento> remover, Consumer<Evento> alternarConclusao) {
    }

    private static final double ALTURA_MINIMA = 58;
    private static final double ALTURA_MAXIMA = 320;
    private static final double PIXELS_POR_MINUTO = 1.1;

    // Medidas aproximadas usadas para decidir quantas linhas de detalhe cabem.
    private static final double PREENCHIMENTO_VERTICAL = 16;
    private static final double ALTURA_LINHA_TOPO = 18;
    private static final double ALTURA_LINHA_TITULO = 18;
    private static final double ALTURA_LINHA_DETALHE = 16;
    private static final double ESPACAMENTO = 3;

    private final Evento evento;

    public CartaoEvento(Evento evento, boolean emConflito, Acoes acoes) {
        super(ESPACAMENTO);
        this.evento = evento;
        ConteudoCartao conteudo = evento.desenhar();

        getStyleClass().addAll("cartao", "cartao-" + evento.getImportancia().name().toLowerCase(Locale.ROOT));
        if (emConflito) {
            getStyleClass().add("cartao-conflito");
        }
        if (conteudo.concluido()) {
            getStyleClass().add("cartao-concluido");
        }

        double altura = alturaPara(evento);
        setMinHeight(altura);
        setPrefHeight(altura);
        setMaxHeight(altura);
        setMaxWidth(560);

        // Corta o que não cabe na altura do cartão (o texto completo fica na dica ao passar o mouse).
        Rectangle recorte = new Rectangle();
        recorte.setArcWidth(16);
        recorte.setArcHeight(16);
        recorte.widthProperty().bind(widthProperty());
        recorte.heightProperty().bind(heightProperty());
        setClip(recorte);

        getChildren().addAll(criarLinhaDoTopo(conteudo, emConflito), criarTitulo(conteudo));
        adicionarDetalhes(conteudo, altura);

        Tooltip dica = new Tooltip(montarDica(conteudo, emConflito));
        dica.setWrapText(true);
        dica.setMaxWidth(340);
        Tooltip.install(this, dica);

        configurarMouse(conteudo, acoes);
        configurarArrasto();
    }

    public Evento getEvento() {
        return evento;
    }

    /** Altura proporcional à duração, com mínimo para caber o título e máximo para não dominar a tela. */
    static double alturaPara(Evento evento) {
        double minutos = evento.getDuracao().toMinutes();
        return Math.min(ALTURA_MAXIMA, Math.max(ALTURA_MINIMA, ALTURA_MINIMA + PIXELS_POR_MINUTO * minutos));
    }

    private HBox criarLinhaDoTopo(ConteudoCartao conteudo, boolean emConflito) {
        Label horario = new Label(conteudo.horario());
        horario.getStyleClass().add("cartao-horario");

        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);

        HBox linha = new HBox(6, horario, espaco);
        linha.setAlignment(Pos.CENTER_LEFT);
        if (emConflito) {
            Label alerta = new Label("!");
            alerta.getStyleClass().add("badge-conflito");
            linha.getChildren().add(alerta);
        }
        if (!conteudo.duracao().isEmpty()) {
            Label duracao = new Label(conteudo.duracao());
            duracao.getStyleClass().add("cartao-duracao");
            linha.getChildren().add(duracao);
        }
        return linha;
    }

    private Label criarTitulo(ConteudoCartao conteudo) {
        Label titulo = new Label(conteudo.titulo());
        titulo.setWrapText(true);
        titulo.getStyleClass().add("cartao-titulo");
        return titulo;
    }

    /** Mostra o tipo e os detalhes que couberem na altura do cartão. */
    private void adicionarDetalhes(ConteudoCartao conteudo, double altura) {
        int linhasDoTitulo = conteudo.titulo().length() > 26 ? 2 : 1;
        double livre = altura - PREENCHIMENTO_VERTICAL - ALTURA_LINHA_TOPO - linhasDoTitulo * ALTURA_LINHA_TITULO
                - 2 * ESPACAMENTO;
        int linhas = (int) Math.floor(livre / ALTURA_LINHA_DETALHE);
        if (linhas < 1) {
            return;
        }

        Label tipo = new Label(conteudo.tipo().getRotulo().toUpperCase(Locale.ROOT));
        tipo.getStyleClass().add("chip-tipo");
        tipo.setMaxWidth(Region.USE_PREF_SIZE);
        getChildren().add(tipo);

        List<String> detalhes = conteudo.detalhes();
        for (int i = 0; i < detalhes.size() && i < linhas - 1; i++) {
            Label detalhe = new Label(detalhes.get(i));
            detalhe.getStyleClass().add("cartao-detalhe");
            getChildren().add(detalhe);
        }
    }

    private String montarDica(ConteudoCartao conteudo, boolean emConflito) {
        StringBuilder texto = new StringBuilder(conteudo.titulo()).append('\n').append(conteudo.horario());
        if (!conteudo.duracao().isEmpty()) {
            texto.append(" (").append(conteudo.duracao()).append(')');
        }
        texto.append('\n').append(conteudo.tipo().getRotulo())
                .append(" · importância ").append(evento.getImportancia().getRotulo().toLowerCase(Locale.ROOT));
        for (String detalhe : conteudo.detalhes()) {
            texto.append('\n').append(detalhe);
        }
        if (emConflito) {
            texto.append("\nConflito de horário com outro compromisso.");
        }
        return texto.toString();
    }

    private void configurarMouse(ConteudoCartao conteudo, Acoes acoes) {
        ContextMenu menu = new ContextMenu();

        MenuItem editar = new MenuItem("Editar…");
        editar.setOnAction(acao -> acoes.editar().accept(evento));
        menu.getItems().add(editar);

        if (evento.getTipo() == TipoEvento.TAREFA) {
            MenuItem alternar = new MenuItem(conteudo.concluido() ? "Reabrir tarefa" : "Marcar como concluída");
            alternar.setOnAction(acao -> acoes.alternarConclusao().accept(evento));
            menu.getItems().add(alternar);
        }

        MenuItem remover = new MenuItem("Remover…");
        remover.setOnAction(acao -> acoes.remover().accept(evento));
        menu.getItems().addAll(new SeparatorMenuItem(), remover);

        setOnContextMenuRequested(pedido -> {
            menu.show(this, pedido.getScreenX(), pedido.getScreenY());
            pedido.consume();
        });

        // Consome o clique para que a coluna não o trate como "duplo clique no vazio".
        setOnMouseClicked(clique -> {
            if (clique.getButton() == MouseButton.PRIMARY && clique.getClickCount() == 2) {
                acoes.editar().accept(evento);
            }
            clique.consume();
        });
    }

    private void configurarArrasto() {
        setOnDragDetected(arrasto -> {
            Dragboard areaDeArrasto = startDragAndDrop(TransferMode.MOVE);
            ClipboardContent carga = new ClipboardContent();
            carga.putString(evento.getId());
            areaDeArrasto.setContent(carga);
            areaDeArrasto.setDragView(snapshot(null, null));
            arrasto.consume();
        });
    }
}
