package br.com.tabula.ui;

import br.com.tabula.model.Importancia;
import br.com.tabula.model.TipoEvento;
import br.com.tabula.service.FiltroEventos;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Cabeçalho editorial do Tabula: logo, subtítulo, filtros dinâmicos e botão "+ novo evento".
 */
public class BarraFerramentas extends JPanel {

    private final JComboBox<ItemFiltro<TipoEvento>> comboTipo;
    private final JComboBox<ItemFiltro<Importancia>> comboImportancia;
    private final JButton botaoLimpar;
    private final Consumer<FiltroEventos> onFiltroAlterado;

    public BarraFerramentas(Runnable onNovoEvento, Consumer<FiltroEventos> onFiltroAlterado) {
        this.onFiltroAlterado = onFiltroAlterado;

        setLayout(new BorderLayout(16, 0));
        setBackground(Tema.FUNDO_PAPEL);
        setBorder(BorderFactory.createEmptyBorder(18, 24, 12, 24));

        // Esquerda: logo do caderninho + marca "tabula" + subtítulo
        JPanel painelMarca = new JPanel();
        painelMarca.setLayout(new BoxLayout(painelMarca, BoxLayout.Y_AXIS));
        painelMarca.setOpaque(false);

        JLabel logoTitulo = new JLabel("tabula", Tema.criarLogoIcon(30), JLabel.LEFT);
        logoTitulo.setIconTextGap(10);
        logoTitulo.setFont(Tema.fonteNegrito(24f));
        logoTitulo.setForeground(Tema.TEXTO_PRINCIPAL);
        painelMarca.add(logoTitulo);

        painelMarca.add(Box.createVerticalStrut(3));

        JLabel subtitulo = new JLabel("sua agenda como um quadro branco.");
        subtitulo.setFont(Tema.fonteBase(12.5f));
        subtitulo.setForeground(Tema.TEXTO_SECUNDARIO);
        painelMarca.add(subtitulo);

        add(painelMarca, BorderLayout.WEST);

        // Direita: filtros minimalistas + botão "+ novo evento"
        JPanel painelControles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        painelControles.setOpaque(false);

        JLabel labelTipo = new JLabel("tipo:");
        labelTipo.setFont(Tema.fonteBase(12f));
        labelTipo.setForeground(Tema.TEXTO_SECUNDARIO);
        painelControles.add(labelTipo);

        comboTipo = new JComboBox<>();
        comboTipo.setFont(Tema.fonteBase(12f));
        comboTipo.setBackground(Tema.FUNDO_QUADRO);
        comboTipo.setForeground(Tema.TEXTO_PRINCIPAL);
        comboTipo.addItem(new ItemFiltro<>(null, "todos"));
        for (TipoEvento tipo : TipoEvento.values()) {
            comboTipo.addItem(new ItemFiltro<>(tipo, tipo.getRotulo().toLowerCase()));
        }
        comboTipo.setPreferredSize(new Dimension(112, 32));
        comboTipo.addActionListener(e -> dispararFiltro());
        painelControles.add(comboTipo);

        painelControles.add(Box.createHorizontalStrut(4));

        JLabel labelImportancia = new JLabel("importância:");
        labelImportancia.setFont(Tema.fonteBase(12f));
        labelImportancia.setForeground(Tema.TEXTO_SECUNDARIO);
        painelControles.add(labelImportancia);

        comboImportancia = new JComboBox<>();
        comboImportancia.setFont(Tema.fonteBase(12f));
        comboImportancia.setBackground(Tema.FUNDO_QUADRO);
        comboImportancia.setForeground(Tema.TEXTO_PRINCIPAL);
        comboImportancia.addItem(new ItemFiltro<>(null, "todas"));
        for (Importancia imp : Importancia.values()) {
            comboImportancia.addItem(new ItemFiltro<>(imp, imp.getRotulo().toLowerCase()));
        }
        comboImportancia.setPreferredSize(new Dimension(112, 32));
        comboImportancia.addActionListener(e -> dispararFiltro());
        painelControles.add(comboImportancia);

        botaoLimpar = new JButton("limpar");
        botaoLimpar.setFont(Tema.fonteBase(12f));
        botaoLimpar.setBackground(Tema.FUNDO_BEGE);
        botaoLimpar.setForeground(Tema.TEXTO_PRINCIPAL);
        botaoLimpar.setFocusPainted(false);
        botaoLimpar.setEnabled(false);
        botaoLimpar.setPreferredSize(new Dimension(92, 32));
        botaoLimpar.addActionListener(e -> {
            comboTipo.setSelectedIndex(0);
            comboImportancia.setSelectedIndex(0);
        });
        painelControles.add(botaoLimpar);

        painelControles.add(Box.createHorizontalStrut(6));

        JButton botaoNovo = new JButton("+ novo evento");
        botaoNovo.setFont(Tema.fonteNegrito(12.5f));
        botaoNovo.setBackground(Tema.TEXTO_PRINCIPAL);
        botaoNovo.setForeground(Tema.FUNDO_PAPEL);
        botaoNovo.setFocusPainted(false);
        botaoNovo.putClientProperty("JButton.buttonType", "roundRect");
        botaoNovo.setPreferredSize(new Dimension(142, 34));
        botaoNovo.addActionListener(e -> {
            if (onNovoEvento != null) {
                onNovoEvento.run();
            }
        });
        painelControles.add(botaoNovo);

        add(painelControles, BorderLayout.EAST);
    }

    public FiltroEventos getFiltroAtual() {
        @SuppressWarnings("unchecked")
        ItemFiltro<TipoEvento> itemTipo = (ItemFiltro<TipoEvento>) comboTipo.getSelectedItem();
        @SuppressWarnings("unchecked")
        ItemFiltro<Importancia> itemImp = (ItemFiltro<Importancia>) comboImportancia.getSelectedItem();
        return new FiltroEventos(
                itemTipo != null ? itemTipo.valor : null,
                itemImp != null ? itemImp.valor : null
        );
    }

    private void dispararFiltro() {
        FiltroEventos filtro = getFiltroAtual();
        botaoLimpar.setEnabled(filtro.tipo() != null || filtro.importancia() != null);
        if (onFiltroAlterado != null) {
            onFiltroAlterado.accept(filtro);
        }
    }

    private record ItemFiltro<T>(T valor, String rotulo) {
        @Override
        public String toString() {
            return rotulo;
        }
    }
}
