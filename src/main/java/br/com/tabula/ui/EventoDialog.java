package br.com.tabula.ui;

import br.com.tabula.model.DiaSemana;
import br.com.tabula.model.Evento;
import br.com.tabula.model.Importancia;
import br.com.tabula.model.Lembrete;
import br.com.tabula.model.Reuniao;
import br.com.tabula.model.Tarefa;
import br.com.tabula.model.TipoEvento;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/**
 * Diálogo modal temático para criar, editar ou remover um evento.
 * Exibe dinamicamente o campo específico de cada subclasse (Reunião, Tarefa ou Lembrete).
 */
public class EventoDialog extends JDialog {

    public enum Acao {
        CANCELAR,
        SALVAR,
        REMOVER
    }

    private static final DateTimeFormatter HORA_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final Evento eventoOriginal;
    private Acao acao = Acao.CANCELAR;
    private Evento eventoResultante;

    private final JComboBox<TipoEvento> comboTipo;
    private final JTextField campoTitulo;
    private final JTextArea campoDescricao;
    private final JComboBox<DiaSemana> comboDia;
    private final JComboBox<LocalTime> comboHoraInicio;
    private final JSpinner spinnerDuracao;
    private final JComboBox<Importancia> comboImportancia;

    private final CardLayout cardLayoutEspecifico = new CardLayout();
    private final JPanel painelEspecifico = new JPanel(cardLayoutEspecifico);
    private final JTextField campoLinkOuLocal;
    private final JCheckBox checkConcluida;
    private final JSpinner spinnerNotificarAntes;

    private final JLabel labelErro;

    public EventoDialog(Frame owner, Evento eventoExistente, DiaSemana diaPadrao, LocalTime horaPadrao) {
        super(owner, eventoExistente == null ? "novo evento" : "editar evento", true);
        this.eventoOriginal = eventoExistente;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Tema.FUNDO_PAPEL);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(18, 22, 10, 22));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 0, 6, 12);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int linha = 0;

        // Tipo do evento
        comboTipo = new JComboBox<>(TipoEvento.values());
        comboTipo.setFont(Tema.fonteBase(12.5f));
        comboTipo.setBackground(Tema.FUNDO_QUADRO);
        adicionarLinha(form, gbc, linha++, "tipo:", comboTipo);

        // Título
        campoTitulo = new JTextField(26);
        campoTitulo.setFont(Tema.fonteBase(12.5f));
        campoTitulo.setBackground(Tema.FUNDO_QUADRO);
        campoTitulo.putClientProperty("JTextField.placeholderText", "ex: alinhamento da equipe");
        adicionarLinha(form, gbc, linha++, "título:", campoTitulo);

        // Descrição
        campoDescricao = new JTextArea(3, 26);
        campoDescricao.setFont(Tema.fonteBase(12f));
        campoDescricao.setBackground(Tema.FUNDO_QUADRO);
        campoDescricao.setLineWrap(true);
        campoDescricao.setWrapStyleWord(true);
        JScrollPane scrollDesc = new JScrollPane(campoDescricao);
        scrollDesc.setPreferredSize(new Dimension(320, 72));
        adicionarLinha(form, gbc, linha++, "descrição:", scrollDesc);

        // Dia da semana
        comboDia = new JComboBox<>(DiaSemana.values());
        comboDia.setFont(Tema.fonteBase(12.5f));
        comboDia.setBackground(Tema.FUNDO_QUADRO);
        adicionarLinha(form, gbc, linha++, "dia:", comboDia);

        // Horário de início
        comboHoraInicio = new JComboBox<>();
        comboHoraInicio.setFont(Tema.fonteBase(12.5f));
        comboHoraInicio.setBackground(Tema.FUNDO_QUADRO);
        for (int min = Tema.HORA_INICIO * 60; min <= Tema.HORA_FIM * 60 - 15; min += 15) {
            comboHoraInicio.addItem(LocalTime.of(min / 60, min % 60));
        }
        comboHoraInicio.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof LocalTime t) {
                    setText(t.format(HORA_FMT));
                }
                return this;
            }
        });
        adicionarLinha(form, gbc, linha++, "início:", comboHoraInicio);

        // Duração em minutos
        spinnerDuracao = new JSpinner(new SpinnerNumberModel(60, Evento.DURACAO_MINIMA_MINUTOS, 720, 15));
        spinnerDuracao.setFont(Tema.fonteBase(12.5f));
        adicionarLinha(form, gbc, linha++, "duração (min):", spinnerDuracao);

        // Importância
        comboImportancia = new JComboBox<>(Importancia.values());
        comboImportancia.setFont(Tema.fonteBase(12.5f));
        comboImportancia.setBackground(Tema.FUNDO_QUADRO);
        comboImportancia.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Importancia imp) {
                    int pct = Math.round(imp.getAlpha() * 100);
                    setText(imp.getRotulo().toLowerCase() + " (" + pct + "% opacidade)");
                }
                return this;
            }
        });
        adicionarLinha(form, gbc, linha++, "importância:", comboImportancia);

        // Campos específicos de cada subclasse
        painelEspecifico.setOpaque(false);

        JPanel cardReuniao = new JPanel(new BorderLayout(8, 0));
        cardReuniao.setOpaque(false);
        campoLinkOuLocal = new JTextField();
        campoLinkOuLocal.setFont(Tema.fonteBase(12.5f));
        campoLinkOuLocal.setBackground(Tema.FUNDO_QUADRO);
        campoLinkOuLocal.putClientProperty("JTextField.placeholderText", "ex: sala 3b ou meet.google.com/...");
        cardReuniao.add(campoLinkOuLocal, BorderLayout.CENTER);
        painelEspecifico.add(cardReuniao, TipoEvento.REUNIAO.name());

        JPanel cardTarefa = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        cardTarefa.setOpaque(false);
        checkConcluida = new JCheckBox("marcar tarefa como concluída");
        checkConcluida.setFont(Tema.fonteBase(12.5f));
        checkConcluida.setForeground(Tema.TEXTO_PRINCIPAL);
        checkConcluida.setOpaque(false);
        cardTarefa.add(checkConcluida);
        painelEspecifico.add(cardTarefa, TipoEvento.TAREFA.name());

        JPanel cardLembrete = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        cardLembrete.setOpaque(false);
        spinnerNotificarAntes = new JSpinner(new SpinnerNumberModel(15, 0, 1440, 5));
        spinnerNotificarAntes.setFont(Tema.fonteBase(12.5f));
        spinnerNotificarAntes.setPreferredSize(new Dimension(90, 30));
        JLabel sufixoMin = new JLabel(" minutos antes");
        sufixoMin.setFont(Tema.fonteBase(12f));
        sufixoMin.setForeground(Tema.TEXTO_SECUNDARIO);
        cardLembrete.add(spinnerNotificarAntes);
        cardLembrete.add(sufixoMin);
        painelEspecifico.add(cardLembrete, TipoEvento.LEMBRETE.name());

        JLabel labelEspecifico = new JLabel("local / link:");
        labelEspecifico.setFont(Tema.fonteBase(12.5f));
        labelEspecifico.setForeground(Tema.TEXTO_PRINCIPAL);

        gbc.gridx = 0;
        gbc.gridy = linha;
        gbc.weightx = 0;
        form.add(labelEspecifico, gbc);
        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.insets = new Insets(6, 0, 6, 0);
        form.add(painelEspecifico, gbc);
        gbc.insets = new Insets(6, 0, 6, 12);
        linha++;

        comboTipo.addActionListener(e -> atualizarCampoEspecifico(labelEspecifico));

        // Erro inline
        labelErro = new JLabel(" ");
        labelErro.setFont(Tema.fonteBase(11.5f));
        labelErro.setForeground(Tema.PERIGO);
        gbc.gridx = 0;
        gbc.gridy = linha;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(8, 0, 0, 0);
        form.add(labelErro, gbc);

        add(form, BorderLayout.CENTER);

        // Rodapé temático
        JPanel rodape = new JPanel(new BorderLayout());
        rodape.setBackground(Tema.FUNDO_BEGE);
        rodape.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Tema.BORDA),
                BorderFactory.createEmptyBorder(10, 20, 10, 20)
        ));

        if (eventoExistente != null) {
            JButton botaoRemover = new JButton("remover");
            botaoRemover.setFont(Tema.fonteNegrito(12f));
            botaoRemover.setBackground(Tema.FUNDO_PAPEL);
            botaoRemover.setForeground(Tema.PERIGO);
            botaoRemover.setFocusPainted(false);
            botaoRemover.putClientProperty("JButton.buttonType", "roundRect");
            botaoRemover.addActionListener(e -> confirmarRemocao());
            rodape.add(botaoRemover, BorderLayout.WEST);
        }

        JPanel botoesDireita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botoesDireita.setOpaque(false);

        JButton botaoCancelar = new JButton("cancelar");
        botaoCancelar.setFont(Tema.fonteBase(12f));
        botaoCancelar.setBackground(Tema.FUNDO_PAPEL);
        botaoCancelar.setForeground(Tema.TEXTO_PRINCIPAL);
        botaoCancelar.setFocusPainted(false);
        botaoCancelar.addActionListener(e -> {
            acao = Acao.CANCELAR;
            dispose();
        });
        botoesDireita.add(botaoCancelar);

        JButton botaoSalvar = new JButton(eventoExistente == null ? "criar evento" : "salvar alterações");
        botaoSalvar.setFont(Tema.fonteNegrito(12f));
        botaoSalvar.setBackground(Tema.TEXTO_PRINCIPAL);
        botaoSalvar.setForeground(Tema.FUNDO_PAPEL);
        botaoSalvar.setFocusPainted(false);
        botaoSalvar.putClientProperty("JButton.buttonType", "roundRect");
        botaoSalvar.addActionListener(e -> salvar());
        botoesDireita.add(botaoSalvar);

        rodape.add(botoesDireita, BorderLayout.EAST);
        add(rodape, BorderLayout.SOUTH);

        getRootPane().setDefaultButton(botaoSalvar);

        preencherCampos(eventoExistente, diaPadrao, horaPadrao, labelEspecifico);

        pack();
        setMinimumSize(new Dimension(500, getHeight()));
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private void adicionarLinha(JPanel form, GridBagConstraints gbc, int linha, String rotulo, Component campo) {
        JLabel label = new JLabel(rotulo);
        label.setFont(Tema.fonteBase(12.5f));
        label.setForeground(Tema.TEXTO_PRINCIPAL);

        gbc.gridx = 0;
        gbc.gridy = linha;
        gbc.weightx = 0;
        gbc.insets = new Insets(6, 0, 6, 12);
        form.add(label, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.insets = new Insets(6, 0, 6, 0);
        form.add(campo, gbc);
    }

    private void preencherCampos(Evento existente, DiaSemana diaPadrao, LocalTime horaPadrao, JLabel labelEspecifico) {
        if (existente != null) {
            comboTipo.setSelectedItem(existente.getTipo());
            comboTipo.setEnabled(false);
            campoTitulo.setText(existente.getTitulo());
            campoDescricao.setText(existente.getDescricao());
            comboDia.setSelectedItem(existente.getDiaSemana());
            selecionarHora(existente.getHoraInicio());
            spinnerDuracao.setValue(existente.getDuracaoMinutos());
            comboImportancia.setSelectedItem(existente.getImportancia());

            if (existente instanceof Reuniao r) {
                campoLinkOuLocal.setText(r.getLinkOuLocal());
            } else if (existente instanceof Tarefa t) {
                checkConcluida.setSelected(t.isConcluida());
            } else if (existente instanceof Lembrete l) {
                spinnerNotificarAntes.setValue(l.getNotificarAntes());
            }
        } else {
            comboTipo.setSelectedItem(TipoEvento.REUNIAO);
            comboDia.setSelectedItem(diaPadrao != null ? diaPadrao : DiaSemana.SEGUNDA);
            selecionarHora(horaPadrao != null ? horaPadrao : LocalTime.of(9, 0));
            spinnerDuracao.setValue(60);
            comboImportancia.setSelectedItem(Importancia.MEDIA);
        }
        atualizarCampoEspecifico(labelEspecifico);
    }

    private void selecionarHora(LocalTime hora) {
        for (int i = 0; i < comboHoraInicio.getItemCount(); i++) {
            if (comboHoraInicio.getItemAt(i).equals(hora)) {
                comboHoraInicio.setSelectedIndex(i);
                return;
            }
        }
        comboHoraInicio.addItem(hora);
        comboHoraInicio.setSelectedItem(hora);
    }

    private void atualizarCampoEspecifico(JLabel labelEspecifico) {
        TipoEvento tipo = (TipoEvento) comboTipo.getSelectedItem();
        if (tipo == null) {
            return;
        }
        switch (tipo) {
            case REUNIAO -> labelEspecifico.setText("local / link:");
            case TAREFA -> labelEspecifico.setText("status:");
            case LEMBRETE -> labelEspecifico.setText("notificar:");
        }
        cardLayoutEspecifico.show(painelEspecifico, tipo.name());
    }

    private void salvar() {
        try {
            String titulo = campoTitulo.getText();
            String descricao = campoDescricao.getText();
            DiaSemana dia = (DiaSemana) comboDia.getSelectedItem();
            LocalTime horaInicio = (LocalTime) comboHoraInicio.getSelectedItem();
            int duracao = (Integer) spinnerDuracao.getValue();
            Importancia importancia = (Importancia) comboImportancia.getSelectedItem();
            TipoEvento tipo = (TipoEvento) comboTipo.getSelectedItem();

            int id = eventoOriginal != null ? eventoOriginal.getId() : 0;

            eventoResultante = switch (tipo) {
                case REUNIAO -> new Reuniao(id, titulo, descricao, dia, horaInicio, duracao,
                        importancia, campoLinkOuLocal.getText());
                case TAREFA -> new Tarefa(id, titulo, descricao, dia, horaInicio, duracao,
                        importancia, checkConcluida.isSelected());
                case LEMBRETE -> new Lembrete(id, titulo, descricao, dia, horaInicio, duracao,
                        importancia, (Integer) spinnerNotificarAntes.getValue());
            };

            acao = Acao.SALVAR;
            dispose();
        } catch (IllegalArgumentException ex) {
            labelErro.setText(ex.getMessage());
        }
    }

    private void confirmarRemocao() {
        int resposta = JOptionPane.showConfirmDialog(
                this,
                "Deseja realmente remover o evento \"" + eventoOriginal.getTitulo() + "\"?",
                "Confirmar Remoção",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (resposta == JOptionPane.YES_OPTION) {
            acao = Acao.REMOVER;
            eventoResultante = eventoOriginal;
            dispose();
        }
    }

    public Acao getAcao() {
        return acao;
    }

    public Evento getEventoResultante() {
        return eventoResultante;
    }
}
