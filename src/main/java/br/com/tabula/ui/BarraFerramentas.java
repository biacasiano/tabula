package br.com.tabula.ui;

import br.com.tabula.model.Importancia;
import br.com.tabula.model.Lembrete;
import br.com.tabula.model.Reuniao;
import br.com.tabula.model.Tarefa;
import br.com.tabula.model.TipoEvento;
import br.com.tabula.service.FiltroEventos;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Barra superior com o botão "+ Novo Evento", filtros dinâmicos por Tipo e Importância
 * e legenda visual das cores.
 */
public class BarraFerramentas extends JPanel {

    private final JComboBox<ItemFiltro<TipoEvento>> comboTipo;
    private final JComboBox<ItemFiltro<Importancia>> comboImportancia;
    private final JButton botaoLimpar;
    private final JLabel labelContador;
    private final Consumer<FiltroEventos> onFiltroAlterado;

    public BarraFerramentas(Runnable onNovoEvento, Consumer<FiltroEventos> onFiltroAlterado) {
        this.onFiltroAlterado = onFiltroAlterado;

        setLayout(new BorderLayout(16, 0));
        setBackground(Tema.FUNDO_TOOLBAR);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Tema.BORDA_SUTIL),
                BorderFactory.createEmptyBorder(10, 16, 10, 16)
        ));

        // Esquerda: marca + botão principal + filtros
        JPanel painelEsquerda = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        painelEsquerda.setOpaque(false);

        JLabel titulo = new JLabel("Tabula");
        titulo.setFont(Tema.fonteNegrito(18f));
        titulo.setForeground(Tema.TEXTO_PRINCIPAL);
        painelEsquerda.add(titulo);

        painelEsquerda.add(Box.createHorizontalStrut(6));

        JButton botaoNovo = new JButton("+ Novo Evento");
        botaoNovo.setFont(Tema.fonteNegrito(12.5f));
        botaoNovo.setBackground(Tema.DESTAQUE_PRIMARIO);
        botaoNovo.setForeground(Color.WHITE);
        botaoNovo.setFocusPainted(false);
        botaoNovo.putClientProperty("JButton.buttonType", "roundRect");
        botaoNovo.setPreferredSize(new Dimension(136, 34));
        botaoNovo.addActionListener(e -> {
            if (onNovoEvento != null) {
                onNovoEvento.run();
            }
        });
        painelEsquerda.add(botaoNovo);

        painelEsquerda.add(Box.createHorizontalStrut(10));

        // Filtro por Tipo
        JLabel labelTipo = new JLabel("Tipo:");
        labelTipo.setFont(Tema.fonteBase(12.5f));
        labelTipo.setForeground(Tema.TEXTO_SECUNDARIO);
        painelEsquerda.add(labelTipo);

        comboTipo = new JComboBox<>();
        comboTipo.setFont(Tema.fonteBase(12.5f));
        comboTipo.addItem(new ItemFiltro<>(null, "Todos"));
        for (TipoEvento tipo : TipoEvento.values()) {
            comboTipo.addItem(new ItemFiltro<>(tipo, tipo.getRotulo()));
        }
        comboTipo.setPreferredSize(new Dimension(122, 32));
        comboTipo.addActionListener(e -> dispararFiltro());
        painelEsquerda.add(comboTipo);

        // Filtro por Importância
        JLabel labelImportancia = new JLabel("Importância:");
        labelImportancia.setFont(Tema.fonteBase(12.5f));
        labelImportancia.setForeground(Tema.TEXTO_SECUNDARIO);
        painelEsquerda.add(labelImportancia);

        comboImportancia = new JComboBox<>();
        comboImportancia.setFont(Tema.fonteBase(12.5f));
        comboImportancia.addItem(new ItemFiltro<>(null, "Todas"));
        for (Importancia imp : Importancia.values()) {
            comboImportancia.addItem(new ItemFiltro<>(imp, imp.getRotulo()));
        }
        comboImportancia.setPreferredSize(new Dimension(122, 32));
        comboImportancia.addActionListener(e -> dispararFiltro());
        painelEsquerda.add(comboImportancia);

        botaoLimpar = new JButton("Limpar");
        botaoLimpar.setFont(Tema.fonteBase(12f));
        botaoLimpar.setEnabled(false);
        botaoLimpar.setPreferredSize(new Dimension(76, 32));
        botaoLimpar.addActionListener(e -> {
            comboTipo.setSelectedIndex(0);
            comboImportancia.setSelectedIndex(0);
        });
        painelEsquerda.add(botaoLimpar);

        add(painelEsquerda, BorderLayout.WEST);

        // Direita: legenda visual e contador
        JPanel painelDireita = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 6));
        painelDireita.setOpaque(false);

        painelDireita.add(criarItemLegenda("Reunião", Reuniao.COR_BASE));
        painelDireita.add(criarItemLegenda("Tarefa", Tarefa.COR_BASE));
        painelDireita.add(criarItemLegenda("Lembrete", Lembrete.COR_BASE));

        labelContador = new JLabel("0 eventos");
        labelContador.setFont(Tema.fonteBase(12f));
        labelContador.setForeground(Tema.TEXTO_SECUNDARIO);
        labelContador.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        painelDireita.add(labelContador);

        add(painelDireita, BorderLayout.EAST);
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

    public void atualizarContador(int exibidos, int total) {
        if (exibidos == total) {
            labelContador.setText(total == 1 ? "1 evento" : total + " eventos");
        } else {
            labelContador.setText(exibidos + " de " + total + " eventos");
        }
    }

    private void dispararFiltro() {
        FiltroEventos filtro = getFiltroAtual();
        botaoLimpar.setEnabled(filtro.tipo() != null || filtro.importancia() != null);
        if (onFiltroAlterado != null) {
            onFiltroAlterado.accept(filtro);
        }
    }

    private JLabel criarItemLegenda(String texto, Color cor) {
        JLabel label = new JLabel(texto, new IconePonto(cor, 10), JLabel.LEFT);
        label.setFont(Tema.fonteBase(12f));
        label.setForeground(Tema.TEXTO_SECUNDARIO);
        label.setIconTextGap(6);
        return label;
    }

    private record ItemFiltro<T>(T valor, String rotulo) {
        @Override
        public String toString() {
            return rotulo;
        }
    }

    private record IconePonto(Color cor, int diametro) implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(cor);
                g2.fillOval(x, y, diametro, diametro);
            } finally {
                g2.dispose();
            }
        }

        @Override
        public int getIconWidth() {
            return diametro;
        }

        @Override
        public int getIconHeight() {
            return diametro;
        }
    }
}
