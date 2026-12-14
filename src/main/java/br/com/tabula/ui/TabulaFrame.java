package br.com.tabula.ui;

import br.com.tabula.model.DiaSemana;
import br.com.tabula.model.Evento;
import br.com.tabula.service.AgendaService;
import br.com.tabula.service.FiltroEventos;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JScrollPane;

/**
 * Janela principal do Tabula: reúne o cabeçalho editorial e o quadro semanal rolável.
 */
public class TabulaFrame extends JFrame {

    private final AgendaService service;
    private final QuadroSemanalPanel quadroPanel;

    private FiltroEventos filtroAtual = FiltroEventos.TODOS;

    public TabulaFrame(AgendaService service) {
        super("tabula — sua agenda como um quadro branco");
        this.service = Objects.requireNonNull(service, "AgendaService é obrigatório.");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Tema.FUNDO_PAPEL);
        setMinimumSize(new Dimension(960, 600));
        setSize(1240, 780);

        BarraFerramentas barraFerramentas = new BarraFerramentas(
                () -> abrirDialogoNovoEvento(null, null),
                this::aplicarFiltro
        );
        add(barraFerramentas, BorderLayout.NORTH);

        quadroPanel = new QuadroSemanalPanel(
                this::abrirDialogoEditarEvento,
                this::abrirDialogoNovoEvento
        );

        JScrollPane scrollPane = new JScrollPane(quadroPanel);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.getVerticalScrollBar().setUnitIncrement(24);
        scrollPane.getViewport().setBackground(Tema.FUNDO_PAPEL);
        scrollPane.setBackground(Tema.FUNDO_PAPEL);
        add(scrollPane, BorderLayout.CENTER);

        service.adicionarListener(this::atualizarQuadro);
        atualizarQuadro();

        setLocationRelativeTo(null);
    }

    private void aplicarFiltro(FiltroEventos novoFiltro) {
        this.filtroAtual = novoFiltro != null ? novoFiltro : FiltroEventos.TODOS;
        atualizarQuadro();
    }

    private void atualizarQuadro() {
        List<Evento> filtrados = service.listar(filtroAtual);
        quadroPanel.setEventos(filtrados, service.contarTotal());
    }

    private void abrirDialogoNovoEvento(DiaSemana diaPadrao, LocalTime horaPadrao) {
        EventoDialog dialog = new EventoDialog(this, null, diaPadrao, horaPadrao);
        dialog.setVisible(true);
        if (dialog.getAcao() == EventoDialog.Acao.SALVAR && dialog.getEventoResultante() != null) {
            service.adicionar(dialog.getEventoResultante());
        }
    }

    private void abrirDialogoEditarEvento(Evento evento) {
        EventoDialog dialog = new EventoDialog(this, evento, null, null);
        dialog.setVisible(true);
        switch (dialog.getAcao()) {
            case SALVAR -> {
                if (dialog.getEventoResultante() != null) {
                    service.atualizar(dialog.getEventoResultante());
                }
            }
            case REMOVER -> service.remover(evento.getId());
            case CANCELAR -> {
                // Nenhuma ação
            }
        }
    }
}
