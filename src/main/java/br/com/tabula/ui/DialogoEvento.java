package br.com.tabula.ui;

import br.com.tabula.dominio.Evento;
import br.com.tabula.dominio.Formatos;
import br.com.tabula.dominio.Importancia;
import br.com.tabula.dominio.Lembrete;
import br.com.tabula.dominio.Reuniao;
import br.com.tabula.dominio.Tarefa;
import br.com.tabula.dominio.TipoEvento;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.Window;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Janela para criar ou editar um compromisso. Os campos mostrados dependem do tipo.
 *
 * <p>A validação é do próprio domínio: o diálogo tenta construir o objeto e, se o construtor
 * recusar (título vazio, fim antes do início...), mostra a mensagem e continua aberto.
 * Ao editar, devolve um objeto novo com o mesmo id, que o quadro usa para substituir o antigo;
 * assim uma edição inválida nunca deixa o compromisso original pela metade.
 */
public final class DialogoEvento {

    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("H:mm");

    private DialogoEvento() {
    }

    /**
     * @param existente compromisso a editar, ou null para criar um novo
     * @param diaPadrao dia sugerido para um compromisso novo
     * @return o compromisso criado/editado, ou vazio se o usuário cancelou
     */
    public static Optional<Evento> mostrar(Window dono, TipoEvento tipo, Evento existente, LocalDate diaPadrao) {
        boolean edicao = existente != null;

        Dialog<Evento> dialogo = new Dialog<>();
        dialogo.initOwner(dono);
        dialogo.setTitle((edicao ? "Editar " : "Novo ") + tipo.getRotulo().toLowerCase(Locale.ROOT));
        dialogo.setHeaderText(null);

        ButtonType botaoSalvar = new ButtonType("Salvar", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(botaoSalvar, ButtonType.CANCEL);

        // ------------------------------------------------------------ campos
        TextField campoTitulo = new TextField();
        campoTitulo.setPromptText("Ex.: Planejamento da sprint");

        ComboBox<Importancia> campoImportancia = new ComboBox<>(FXCollections.observableArrayList(Importancia.values()));
        campoImportancia.setValue(Importancia.MEDIA);

        DatePicker campoData = new DatePicker(diaPadrao);

        TextField campoInicio = new TextField("09:00");
        campoInicio.setPrefColumnCount(5);
        TextField campoFim = new TextField("10:00");
        campoFim.setPrefColumnCount(5);

        TextField campoParticipantes = new TextField();
        campoParticipantes.setPromptText("Nomes separados por vírgula");
        TextField campoLocal = new TextField();
        TextField campoLink = new TextField();
        campoLink.setPromptText("https://...");

        CheckBox campoConcluida = new CheckBox("Tarefa concluída");

        Label rotuloErro = new Label();
        rotuloErro.setStyle("-fx-text-fill: #c92a2a;");
        rotuloErro.setWrapText(true);

        if (edicao) {
            campoTitulo.setText(existente.getTitulo());
            campoImportancia.setValue(existente.getImportancia());
            campoData.setValue(existente.getData());
            campoInicio.setText(Formatos.hora(existente.getInicio().toLocalTime()));
            campoFim.setText(Formatos.hora(existente.getFim().toLocalTime()));
            if (existente instanceof Reuniao reuniao) {
                campoParticipantes.setText(String.join(", ", reuniao.getParticipantes()));
                campoLocal.setText(reuniao.getLocal());
                campoLink.setText(reuniao.getLink());
            }
            if (existente instanceof Tarefa tarefa) {
                campoConcluida.setSelected(tarefa.isConcluida());
            }
        }

        // ------------------------------------------------------------ layout
        GridPane grade = new GridPane();
        grade.setHgap(10);
        grade.setVgap(10);
        grade.setPadding(new Insets(16));
        grade.setMinWidth(440);
        GridPane.setHgrow(campoTitulo, Priority.ALWAYS);

        int linha = 0;
        linha = adicionarLinha(grade, linha, "Título", campoTitulo);
        linha = adicionarLinha(grade, linha, "Importância", campoImportancia);
        linha = adicionarLinha(grade, linha, "Data", campoData);
        if (tipo == TipoEvento.LEMBRETE) {
            linha = adicionarLinha(grade, linha, "Horário", campoInicio);
        } else {
            HBox horas = new HBox(8, new Label("Início"), campoInicio, new Label("Fim"), campoFim);
            horas.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            linha = adicionarLinha(grade, linha, "Horário", horas);
        }
        if (tipo == TipoEvento.REUNIAO) {
            linha = adicionarLinha(grade, linha, "Participantes", campoParticipantes);
            linha = adicionarLinha(grade, linha, "Local", campoLocal);
            linha = adicionarLinha(grade, linha, "Link", campoLink);
        }
        if (tipo == TipoEvento.TAREFA) {
            linha = adicionarLinha(grade, linha, "Situação", campoConcluida);
        }
        grade.add(rotuloErro, 0, linha, 2, 1);

        dialogo.getDialogPane().setContent(grade);
        Platform.runLater(campoTitulo::requestFocus);

        // ------------------------------------------------------ validação
        Evento[] resultado = new Evento[1];
        Button botaoOk = (Button) dialogo.getDialogPane().lookupButton(botaoSalvar);
        botaoOk.addEventFilter(ActionEvent.ACTION, acao -> {
            try {
                LocalDate data = campoData.getValue();
                if (data == null) {
                    throw new IllegalArgumentException("Informe a data.");
                }
                String id = edicao ? existente.getId() : null;
                String titulo = campoTitulo.getText();
                Importancia importancia = campoImportancia.getValue();
                LocalDateTime inicio = data.atTime(lerHora(campoInicio));

                resultado[0] = switch (tipo) {
                    case LEMBRETE -> new Lembrete(id, titulo, inicio, importancia);
                    case TAREFA -> new Tarefa(id, titulo, inicio, data.atTime(lerHora(campoFim)), importancia,
                            campoConcluida.isSelected());
                    case REUNIAO -> new Reuniao(id, titulo, inicio, data.atTime(lerHora(campoFim)), importancia,
                            separarNomes(campoParticipantes.getText()), campoLocal.getText(), campoLink.getText());
                };
            } catch (DateTimeParseException ex) {
                rotuloErro.setText("Horário inválido. Use o formato HH:mm (ex.: 09:30).");
                acao.consume();
            } catch (IllegalArgumentException ex) {
                rotuloErro.setText(ex.getMessage());
                acao.consume();
            }
        });

        dialogo.setResultConverter(botao -> botao == botaoSalvar ? resultado[0] : null);
        return dialogo.showAndWait();
    }

    private static int adicionarLinha(GridPane grade, int linha, String rotulo, Node campo) {
        grade.add(new Label(rotulo), 0, linha);
        grade.add(campo, 1, linha);
        return linha + 1;
    }

    private static LocalTime lerHora(TextField campo) {
        return LocalTime.parse(campo.getText().trim(), FORMATO_HORA);
    }

    private static List<String> separarNomes(String texto) {
        return Arrays.stream(texto.split(","))
                .map(String::trim)
                .filter(nome -> !nome.isEmpty())
                .toList();
    }
}
