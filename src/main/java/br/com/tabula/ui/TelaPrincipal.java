package br.com.tabula.ui;

import br.com.tabula.agenda.FiltroEventos;
import br.com.tabula.agenda.FonteMock;
import br.com.tabula.agenda.Quadro;
import br.com.tabula.agenda.ResumoDoPeriodo;
import br.com.tabula.agenda.ServicoDeConflitos;
import br.com.tabula.dominio.Evento;
import br.com.tabula.dominio.Formatos;
import br.com.tabula.dominio.Importancia;
import br.com.tabula.dominio.Tarefa;
import br.com.tabula.dominio.TipoEvento;
import br.com.tabula.ics.FonteArquivoICS;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Janela principal: barra de navegação no topo, filtros e resumo na lateral e o quadro no centro,
 * com uma coluna por dia (um dia ou a semana inteira).
 *
 * <p>Esta classe só cuida da tela. As regras (filtros, conflitos, resumo, validação) estão nas classes
 * de {@code br.com.tabula.agenda} e {@code br.com.tabula.dominio}.
 */
public class TelaPrincipal extends BorderPane {

    private enum Modo { DIA, SEMANA }

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter FORMATO_DIA_DA_SEMANA = DateTimeFormatter.ofPattern("EEE", PT_BR);
    private static final DateTimeFormatter FORMATO_DIA_E_MES = DateTimeFormatter.ofPattern("dd/MM", PT_BR);
    private static final DateTimeFormatter FORMATO_DIA_COMPLETO =
            DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' uuuu", PT_BR);
    private static final DateTimeFormatter FORMATO_CURTO = DateTimeFormatter.ofPattern("d MMM", PT_BR);
    private static final DateTimeFormatter FORMATO_LONGO = DateTimeFormatter.ofPattern("d MMM uuuu", PT_BR);

    private static final PseudoClass ALVO_DE_SOLTAR = PseudoClass.getPseudoClass("alvo");
    private static final Duration JORNADA = Duration.ofHours(8);
    private static final String DICA_INICIAL =
            "Dica: arraste um cartão para outro dia para remarcar. Duplo clique abre a edição; "
                    + "duplo clique numa área vazia cria uma reunião.";

    private final Quadro quadro;
    private final Stage palco;
    private final ServicoDeConflitos servicoDeConflitos = new ServicoDeConflitos();
    private final CartaoEvento.Acoes acoes =
            new CartaoEvento.Acoes(this::editarEvento, this::removerEvento, this::alternarConclusao);

    private final HBox colunas = new HBox();
    private final VBox resumo = new VBox(8);
    private final Label rotuloPeriodo = new Label();
    private final Label status = new Label(DICA_INICIAL);
    private final DatePicker seletorData;
    private final TextField campoBusca = new TextField();
    private final Map<Importancia, CheckBox> filtrosDeImportancia = new EnumMap<>(Importancia.class);
    private final Map<TipoEvento, CheckBox> filtrosDeTipo = new EnumMap<>(TipoEvento.class);

    private LocalDate dataReferencia = LocalDate.now();
    private Modo modo = Modo.SEMANA;
    private boolean atualizandoSeletor;
    private boolean suspenso;

    public TelaPrincipal(Quadro quadro, Stage palco) {
        this.quadro = quadro;
        this.palco = palco;
        this.seletorData = new DatePicker(dataReferencia);

        setTop(criarBarraDoTopo());
        setLeft(criarBarraLateral());
        setCenter(criarAreaDoQuadro());
        setBottom(criarBarraDeStatus());

        atualizar();
    }

    // ================================================================ montagem

    private Node criarBarraDoTopo() {
        Label titulo = new Label("tabula");
        titulo.getStyleClass().add("titulo-app");

        ToggleGroup grupo = new ToggleGroup();
        ToggleButton botaoDia = new ToggleButton("Dia");
        ToggleButton botaoSemana = new ToggleButton("Semana");
        botaoDia.setToggleGroup(grupo);
        botaoSemana.setToggleGroup(grupo);
        botaoSemana.setSelected(true);
        grupo.selectedToggleProperty().addListener((observado, antigo, novo) -> {
            if (novo == null) {
                antigo.setSelected(true); // sempre um dos dois fica marcado
                return;
            }
            modo = (novo == botaoDia) ? Modo.DIA : Modo.SEMANA;
            atualizar();
        });
        HBox alternador = new HBox(botaoDia, botaoSemana);

        Button anterior = new Button("‹");
        anterior.setOnAction(acao -> irPara(dataReferencia.minusDays(passo())));
        Button hoje = new Button("Hoje");
        hoje.setOnAction(acao -> irPara(LocalDate.now()));
        Button proximo = new Button("›");
        proximo.setOnAction(acao -> irPara(dataReferencia.plusDays(passo())));

        seletorData.valueProperty().addListener((observado, antigo, novo) -> {
            if (!atualizandoSeletor && novo != null) {
                dataReferencia = novo;
                atualizar();
            }
        });
        rotuloPeriodo.getStyleClass().add("rotulo-periodo");

        MenuButton menuArquivo = new MenuButton("Arquivo");
        MenuItem importar = new MenuItem("Importar .ics…");
        importar.setOnAction(acao -> importarIcs());
        MenuItem exportar = new MenuItem("Exportar .ics…");
        exportar.setOnAction(acao -> exportarIcs());
        MenuItem exemplo = new MenuItem("Carregar dados de exemplo");
        exemplo.setOnAction(acao -> carregarExemplo());
        menuArquivo.getItems().addAll(importar, exportar, exemplo);

        MenuButton menuNovo = new MenuButton("+ Novo");
        menuNovo.getStyleClass().add("botao-primario");
        for (TipoEvento tipo : TipoEvento.values()) {
            MenuItem item = new MenuItem(tipo.getRotulo());
            item.setOnAction(acao -> criarEvento(tipo, dataReferencia));
            menuNovo.getItems().add(item);
        }

        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);

        HBox barra = new HBox(12, titulo, alternador, anterior, hoje, proximo, seletorData, rotuloPeriodo,
                espaco, menuArquivo, menuNovo);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.getStyleClass().add("barra-topo");
        return barra;
    }

    private Node criarBarraLateral() {
        VBox lateral = new VBox(20, criarSecaoDeFiltros(), resumo);
        lateral.getStyleClass().add("barra-lateral");

        ScrollPane rolagem = new ScrollPane(lateral);
        rolagem.setFitToWidth(true);
        rolagem.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        rolagem.setPrefWidth(270);
        rolagem.setMinWidth(270);
        rolagem.getStyleClass().add("rolagem-lateral");
        return rolagem;
    }

    private Node criarSecaoDeFiltros() {
        VBox secao = new VBox(8);
        secao.getChildren().add(criarRotuloDeSecao("FILTROS"));

        campoBusca.setPromptText("Buscar título, pessoa ou local");
        campoBusca.textProperty().addListener((observado, antigo, novo) -> atualizar());
        secao.getChildren().add(campoBusca);

        secao.getChildren().add(criarSubtitulo("Importância"));
        for (Importancia importancia : Importancia.values()) {
            CheckBox caixa = new CheckBox(importancia.getRotulo());
            caixa.setGraphic(criarPonto(importancia));
            caixa.selectedProperty().addListener((observado, antigo, novo) -> atualizar());
            filtrosDeImportancia.put(importancia, caixa);
            secao.getChildren().add(caixa);
        }

        secao.getChildren().add(criarSubtitulo("Tipo"));
        for (TipoEvento tipo : TipoEvento.values()) {
            CheckBox caixa = new CheckBox(tipo.getRotulo());
            caixa.selectedProperty().addListener((observado, antigo, novo) -> atualizar());
            filtrosDeTipo.put(tipo, caixa);
            secao.getChildren().add(caixa);
        }

        Label dica = new Label("Sem nada marcado, mostra tudo.");
        dica.getStyleClass().add("dica");
        Button limpar = new Button("Limpar filtros");
        limpar.setOnAction(acao -> limparFiltros());
        secao.getChildren().addAll(dica, limpar);
        return secao;
    }

    private Node criarAreaDoQuadro() {
        colunas.getStyleClass().add("colunas");
        ScrollPane rolagem = new ScrollPane(colunas);
        rolagem.setFitToWidth(true);
        rolagem.setFitToHeight(true);
        rolagem.getStyleClass().add("area-quadro");
        return rolagem;
    }

    private Node criarBarraDeStatus() {
        status.getStyleClass().add("status-texto");
        HBox barra = new HBox(status);
        barra.getStyleClass().add("barra-status");
        return barra;
    }

    private Label criarRotuloDeSecao(String texto) {
        Label rotulo = new Label(texto);
        rotulo.getStyleClass().add("secao-titulo");
        return rotulo;
    }

    private Label criarSubtitulo(String texto) {
        Label rotulo = new Label(texto);
        rotulo.getStyleClass().add("subtitulo");
        return rotulo;
    }

    private Node criarPonto(Importancia importancia) {
        Region ponto = new Region();
        ponto.getStyleClass().addAll("ponto", "ponto-" + importancia.name().toLowerCase(Locale.ROOT));
        ponto.setMinSize(10, 10);
        ponto.setPrefSize(10, 10);
        ponto.setMaxSize(10, 10);
        return ponto;
    }

    // ============================================================== atualização

    /** Redesenha colunas, resumo e título do período a partir do estado atual. */
    private void atualizar() {
        if (suspenso) {
            return;
        }
        LocalDate inicio = inicioDoPeriodo();
        LocalDate fim = fimDoPeriodo();

        // Conflitos e resumo olham o período inteiro, sem os filtros: esconder um cartão não desfaz o conflito.
        List<Evento> doPeriodo = quadro.filtrar(FiltroEventos.nenhum().noPeriodo(inicio, fim));
        Set<String> emConflito = servicoDeConflitos.idsEmConflito(doPeriodo);
        List<Evento> visiveis = quadro.filtrar(construirFiltro(inicio, fim));

        rotuloPeriodo.setText(descreverPeriodo(inicio, fim));

        colunas.getChildren().clear();
        for (LocalDate dia = inicio; !dia.isAfter(fim); dia = dia.plusDays(1)) {
            colunas.getChildren().add(criarColuna(dia, visiveis, emConflito));
        }
        atualizarResumo(doPeriodo);
    }

    private FiltroEventos construirFiltro(LocalDate inicio, LocalDate fim) {
        List<Importancia> importancias = filtrosDeImportancia.entrySet().stream()
                .filter(entrada -> entrada.getValue().isSelected())
                .map(Map.Entry::getKey)
                .toList();
        List<TipoEvento> tipos = filtrosDeTipo.entrySet().stream()
                .filter(entrada -> entrada.getValue().isSelected())
                .map(Map.Entry::getKey)
                .toList();
        return FiltroEventos.nenhum()
                .noPeriodo(inicio, fim)
                .comImportancias(importancias)
                .comTipos(tipos)
                .comTexto(campoBusca.getText());
    }

    private VBox criarColuna(LocalDate dia, List<Evento> visiveis, Set<String> emConflito) {
        boolean semana = modo == Modo.SEMANA;

        VBox coluna = new VBox(8);
        coluna.getStyleClass().add("coluna-dia");
        if (dia.equals(LocalDate.now())) {
            coluna.getStyleClass().add("hoje");
        }
        coluna.setAlignment(semana ? Pos.TOP_LEFT : Pos.TOP_CENTER);
        coluna.setMinWidth(semana ? 140 : 320);
        coluna.setPrefWidth(semana ? 180 : 600);
        coluna.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(coluna, Priority.ALWAYS);

        List<Evento> doDia = visiveis.stream().filter(item -> item.getData().equals(dia)).toList();
        coluna.getChildren().add(criarCabecalho(dia, doDia));

        if (doDia.isEmpty()) {
            Label vazio = new Label("Sem compromissos");
            vazio.getStyleClass().add("vazio");
            coluna.getChildren().add(vazio);
        }
        for (Evento evento : doDia) {
            coluna.getChildren().add(new CartaoEvento(evento, emConflito.contains(evento.getId()), acoes));
        }

        configurarAlvoDeSoltar(coluna, dia);
        coluna.setOnMouseClicked(clique -> {
            if (clique.getButton() == MouseButton.PRIMARY && clique.getClickCount() == 2) {
                criarEvento(TipoEvento.REUNIAO, dia);
            }
        });
        return coluna;
    }

    private Node criarCabecalho(LocalDate dia, List<Evento> doDia) {
        String nomeDoDia = FORMATO_DIA_DA_SEMANA.format(dia).replace(".", "").toUpperCase(PT_BR);
        Label nome = new Label(nomeDoDia);
        nome.getStyleClass().add("dia-nome");
        Label data = new Label(FORMATO_DIA_E_MES.format(dia));
        data.getStyleClass().add("dia-data");
        HBox titulo = new HBox(6, nome, data);
        titulo.setAlignment(Pos.BASELINE_LEFT);

        Duration ocupado = doDia.stream()
                .filter(Evento::ocupaTempo)
                .map(Evento::getDuracao)
                .reduce(Duration.ZERO, Duration::plus);
        String quantidade = doDia.size() + (doDia.size() == 1 ? " item" : " itens");
        Label carga = new Label(quantidade + " · " + Formatos.duracao(ocupado) + " ocupado");
        carga.getStyleClass().add("dia-resumo");

        VBox cabecalho = new VBox(4, titulo, carga, criarBarraDeCarga(ocupado));
        cabecalho.setFillWidth(true);
        return cabecalho;
    }

    /** Barra que enche conforme o dia se aproxima de uma jornada de 8 horas ocupadas. */
    private Node criarBarraDeCarga(Duration ocupado) {
        double fracao = Math.min(1.0, ocupado.toMinutes() / (double) JORNADA.toMinutes());

        Region trilho = new Region();
        trilho.getStyleClass().add("carga-trilho");
        Region preenchimento = new Region();
        preenchimento.getStyleClass().add("carga-preenchimento");
        if (fracao >= 0.75) {
            preenchimento.getStyleClass().add("carga-alta");
        }
        preenchimento.setMaxWidth(Region.USE_PREF_SIZE);

        StackPane pilha = new StackPane(trilho, preenchimento);
        StackPane.setAlignment(preenchimento, Pos.CENTER_LEFT);
        pilha.setMinHeight(6);
        pilha.setPrefHeight(6);
        pilha.setMaxHeight(6);
        preenchimento.prefWidthProperty().bind(pilha.widthProperty().multiply(fracao));
        return pilha;
    }

    private void atualizarResumo(List<Evento> doPeriodo) {
        ResumoDoPeriodo dados = ResumoDoPeriodo.de(doPeriodo, servicoDeConflitos);

        resumo.getChildren().clear();
        resumo.getChildren().add(criarRotuloDeSecao(modo == Modo.SEMANA ? "RESUMO DA SEMANA" : "RESUMO DO DIA"));
        resumo.getChildren().add(criarLinhaDeResumo(null, "Compromissos", String.valueOf(dados.total())));
        resumo.getChildren().add(criarLinhaDeResumo(null, "Em reuniões", Formatos.duracao(dados.tempoEmReunioes())));
        resumo.getChildren().add(criarLinhaDeResumo(null, "Tempo ocupado", Formatos.duracao(dados.tempoOcupado())));
        resumo.getChildren().add(criarSubtitulo("Por importância"));
        for (Importancia importancia : Importancia.values()) {
            resumo.getChildren().add(criarLinhaDeResumo(criarPonto(importancia), importancia.getRotulo(),
                    String.valueOf(dados.porImportancia().get(importancia))));
        }
        resumo.getChildren().add(criarSubtitulo("Atenção"));
        resumo.getChildren().add(criarLinhaDeResumo(null, "Conflitos de horário", String.valueOf(dados.conflitos())));
    }

    private HBox criarLinhaDeResumo(Node marcador, String nome, String valor) {
        Label rotuloDoNome = new Label(nome);
        Label rotuloDoValor = new Label(valor);
        rotuloDoValor.getStyleClass().add("resumo-valor");
        Region espaco = new Region();
        HBox.setHgrow(espaco, Priority.ALWAYS);

        HBox linha = new HBox(6);
        linha.setAlignment(Pos.CENTER_LEFT);
        if (marcador != null) {
            linha.getChildren().add(marcador);
        }
        linha.getChildren().addAll(rotuloDoNome, espaco, rotuloDoValor);
        return linha;
    }

    // ============================================================== navegação

    private long passo() {
        return modo == Modo.DIA ? 1 : 7;
    }

    private LocalDate inicioDoPeriodo() {
        return modo == Modo.DIA ? dataReferencia : Quadro.inicioDaSemana(dataReferencia);
    }

    private LocalDate fimDoPeriodo() {
        return modo == Modo.DIA ? dataReferencia : Quadro.inicioDaSemana(dataReferencia).plusDays(6);
    }

    private String descreverPeriodo(LocalDate inicio, LocalDate fim) {
        if (modo == Modo.DIA) {
            return capitalizar(FORMATO_DIA_COMPLETO.format(inicio));
        }
        return FORMATO_CURTO.format(inicio) + " – " + FORMATO_LONGO.format(fim);
    }

    private void irPara(LocalDate data) {
        dataReferencia = data;
        atualizandoSeletor = true;
        seletorData.setValue(data);
        atualizandoSeletor = false;
        atualizar();
    }

    private void limparFiltros() {
        suspenso = true;
        campoBusca.clear();
        filtrosDeImportancia.values().forEach(caixa -> caixa.setSelected(false));
        filtrosDeTipo.values().forEach(caixa -> caixa.setSelected(false));
        suspenso = false;
        atualizar();
    }

    // =============================================================== arrastar

    private void configurarAlvoDeSoltar(VBox coluna, LocalDate dia) {
        coluna.setOnDragOver(arrasto -> {
            if (arrasto.getGestureSource() instanceof CartaoEvento && arrasto.getDragboard().hasString()) {
                arrasto.acceptTransferModes(TransferMode.MOVE);
            }
            arrasto.consume();
        });
        coluna.setOnDragEntered(arrasto -> {
            if (arrasto.getGestureSource() instanceof CartaoEvento) {
                coluna.pseudoClassStateChanged(ALVO_DE_SOLTAR, true);
            }
        });
        coluna.setOnDragExited(arrasto -> coluna.pseudoClassStateChanged(ALVO_DE_SOLTAR, false));
        coluna.setOnDragDropped(arrasto -> {
            boolean concluido = false;
            if (arrasto.getDragboard().hasString()) {
                Optional<Evento> alvo = quadro.buscar(arrasto.getDragboard().getString());
                if (alvo.isPresent() && !alvo.get().getData().equals(dia)) {
                    try {
                        alvo.get().moverParaDia(dia);
                        concluido = true;
                        mostrarStatus("Remarcado para " + FORMATO_DIA_E_MES.format(dia) + ": "
                                + alvo.get().getTitulo() + descreverConflitos(alvo.get()));
                    } catch (IllegalArgumentException ex) {
                        mostrarErro(ex.getMessage());
                    }
                }
            }
            arrasto.setDropCompleted(concluido);
            arrasto.consume();
            if (concluido) {
                // Adia a reconstrução para depois do fim do gesto de arrastar.
                Platform.runLater(this::atualizar);
            }
        });
    }

    // ============================================================ CRUD (ações)

    private void criarEvento(TipoEvento tipo, LocalDate dia) {
        DialogoEvento.mostrar(palco, tipo, null, dia).ifPresent(novo -> {
            quadro.adicionar(novo);
            mostrarStatus("Criado: " + novo.getTitulo() + descreverConflitos(novo));
            irPara(novo.getData());
        });
    }

    private void editarEvento(Evento existente) {
        DialogoEvento.mostrar(palco, existente.getTipo(), existente, existente.getData()).ifPresent(editado -> {
            quadro.substituir(editado);
            mostrarStatus("Atualizado: " + editado.getTitulo() + descreverConflitos(editado));
            irPara(editado.getData());
        });
    }

    private void removerEvento(Evento evento) {
        if (confirmar("Remover \"" + evento.getTitulo() + "\"?\nEsta ação não pode ser desfeita.")) {
            quadro.remover(evento.getId());
            mostrarStatus("Removido: " + evento.getTitulo());
            atualizar();
        }
    }

    private void alternarConclusao(Evento evento) {
        if (evento instanceof Tarefa tarefa) {
            tarefa.setConcluida(!tarefa.isConcluida());
            mostrarStatus((tarefa.isConcluida() ? "Concluída: " : "Reaberta: ") + tarefa.getTitulo());
            atualizar();
        }
    }

    /** Texto para o status quando o compromisso cruza com outros do mesmo dia. */
    private String descreverConflitos(Evento evento) {
        List<Evento> cruzados = servicoDeConflitos.conflitosCom(evento, quadro.doDia(evento.getData()));
        if (cruzados.isEmpty()) {
            return "";
        }
        return " (conflita com "
                + cruzados.stream().map(Evento::getTitulo).collect(Collectors.joining(", ")) + ")";
    }

    // ============================================================ arquivos .ics

    private void importarIcs() {
        FileChooser escolha = new FileChooser();
        escolha.setTitle("Importar calendário (.ics)");
        escolha.getExtensionFilters().add(new FileChooser.ExtensionFilter("Calendário iCalendar (*.ics)", "*.ics"));
        File arquivo = escolha.showOpenDialog(palco);
        if (arquivo == null) {
            return;
        }
        try {
            // Mesma chamada usada com FonteMock: o quadro só conhece a interface FonteDeAgenda.
            FonteArquivoICS fonte = new FonteArquivoICS(arquivo.toPath());
            List<Evento> novos = quadro.importarDe(fonte, LocalDate.MIN, LocalDate.MAX);

            String mensagem = novos.size() + " compromissos importados de " + arquivo.getName();
            if (fonte.getIgnorados() > 0) {
                mensagem += " (" + fonte.getIgnorados() + " itens ignorados por falta de dados)";
            }
            mostrarStatus(mensagem);

            LocalDate hoje = LocalDate.now();
            novos.stream()
                    .map(Evento::getData)
                    .min(Comparator.<LocalDate>comparingLong(data -> Math.abs(ChronoUnit.DAYS.between(hoje, data))))
                    .ifPresentOrElse(this::irPara, this::atualizar);
        } catch (UncheckedIOException ex) {
            mostrarErro("Não foi possível ler o arquivo:\n" + ex.getMessage());
        }
    }

    private void exportarIcs() {
        FileChooser escolha = new FileChooser();
        escolha.setTitle("Exportar calendário (.ics)");
        escolha.setInitialFileName("tabula.ics");
        escolha.getExtensionFilters().add(new FileChooser.ExtensionFilter("Calendário iCalendar (*.ics)", "*.ics"));
        File escolhido = escolha.showSaveDialog(palco);
        if (escolhido == null) {
            return;
        }
        File destino = escolhido.getName().toLowerCase(Locale.ROOT).endsWith(".ics")
                ? escolhido
                : new File(escolhido.getParentFile(), escolhido.getName() + ".ics");
        try {
            Files.writeString(destino.toPath(), quadro.exportar(), StandardCharsets.UTF_8);
            mostrarStatus(quadro.tamanho() + " compromissos exportados para " + destino.getName());
        } catch (IOException ex) {
            mostrarErro("Não foi possível salvar o arquivo:\n" + ex.getMessage());
        }
    }

    private void carregarExemplo() {
        List<Evento> novos = quadro.importarDe(new FonteMock(), LocalDate.MIN, LocalDate.MAX);
        mostrarStatus(novos.isEmpty()
                ? "Os dados de exemplo já estão no quadro."
                : novos.size() + " compromissos de exemplo adicionados.");
        irPara(LocalDate.now());
    }

    // ================================================================= diálogos

    private void mostrarStatus(String mensagem) {
        status.setText(mensagem);
    }

    private boolean confirmar(String mensagem) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, mensagem, ButtonType.OK, ButtonType.CANCEL);
        alerta.initOwner(palco);
        alerta.setHeaderText(null);
        return alerta.showAndWait().filter(botao -> botao == ButtonType.OK).isPresent();
    }

    private void mostrarErro(String mensagem) {
        Alert alerta = new Alert(Alert.AlertType.ERROR, mensagem, ButtonType.OK);
        alerta.initOwner(palco);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    private static String capitalizar(String texto) {
        return texto.isEmpty() ? texto : texto.substring(0, 1).toUpperCase(PT_BR) + texto.substring(1);
    }
}
