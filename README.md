# Tabula — Agenda Semanal Visual

**Tabula** é uma aplicação desktop desenvolvida em **Java 17**, **Swing** e **FlatLaf** (tema claro moderno com fonte Inter) que simula um **quadro branco semanal**. Cada compromisso é exibido como um cartão visual posicionado no dia e horário correspondentes, com **altura proporcional à duração**, **cor definida pelo tipo do evento** e **opacidade (transparência) controlada pelo nível de importância**.

---

## Visão Geral e Conceito Visual

- **Quadro branco semanal:** grade limpa em tom off-white (`#FAFAF7`) dividida nos 7 dias da semana (**Segunda-feira a Domingo**) com cabeçalho fixo, destaque para o dia atual e eixo vertical de horários (**07:00 às 22:00**, na escala de 60 px por hora).
- **Altura proporcional:** a altura vertical de cada cartão corresponde diretamente à duração do evento em minutos.
- **Cor por tipo de evento:**
  - **Reunião** — Azul (`#3B82F6`), ícone vetorial de câmera, badge `REUNIÃO` e exibição do local ou link.
  - **Tarefa** — Verde (`#10B981`), checkbox vetorial, badge `TAREFA` / `CONCLUÍDA` e título riscado quando marcada como concluída.
  - **Lembrete** — Âmbar (`#F59E0B`), borda tracejada, ícone vetorial de sino, badge `LEMBRETE` e aviso de antecedência.
- **Transparência por importância:** quanto maior a importância, mais sólido/opaco é o cartão; quanto menor, mais translúcido (`BAIXA`: 35%, `MEDIA`: 55%, `ALTA`: 78%, `URGENTE`: 100%). A cor do texto é ajustada automaticamente com base na luminância composta para preservar a legibilidade em qualquer nível de transparência.

---

## Funcionalidades

- **CRUD completo de eventos:**
  - **Criar:** clique no botão **+ Novo Evento** na barra superior ou dê um **duplo-clique** em qualquer horário livre do quadro (o dia e o horário já vêm pré-preenchidos).
  - **Editar:** clique diretamente sobre qualquer cartão no quadro para abrir a janela de edição com todos os campos preenchidos.
  - **Remover:** na própria janela de edição do evento, clique em **Remover** (com confirmação antes de excluir).
- **Formulário dinâmico por tipo:** ao escolher **Reunião**, **Tarefa** ou **Lembrete**, o diálogo alterna automaticamente o campo específico da subclasse (`Local / Link`, checkbox `Concluída` ou `Notificar antes em minutos`).
- **Filtros em tempo real:** ComboBoxes na barra superior permitem filtrar simultaneamente por **Tipo** (`Todos`, `Reunião`, `Tarefa`, `Lembrete`) e por **Importância** (`Todas`, `Baixa`, `Média`, `Alta`, `Urgente`), além de um botão **Limpar** e contador dinâmico de eventos exibidos.
- **Tratamento de sobreposição:** eventos no mesmo dia e em horários conflitantes são organizados automaticamente lado a lado em subcolunas proporcionais.
- **Tooltips informativos e dados iniciais:** passar o mouse sobre um cartão destaca a borda e exibe detalhes completos; ao iniciar, o programa carrega **6 eventos variados de exemplo** para demonstrar cores, tamanhos e transparências.

---

## Aspectos Técnicos de P.O.O. (Programação Orientada a Objetos)

O projeto foi estruturado de forma modular para aplicar na prática os pilares e boas práticas de Orientação a Objetos em Java:

### 1. Classes e Objetos
Cada entidade do domínio e cada elemento da interface é modelado como uma classe com responsabilidade bem definida (`Evento`, `Reuniao`, `Tarefa`, `Lembrete`, `AgendaService`, `CartaoEvento`, `QuadroSemanalPanel`, `EventoDialog`). Em tempo de execução, cada compromisso cadastrado é instanciado como um objeto concreto armazenado no repositório em memória e associado a um objeto visual `CartaoEvento` no quadro.

### 2. Abstração
- **`Evento` (`br.com.tabula.model.Evento`):** classe abstrata que define o que todo compromisso tem em comum (`id`, `titulo`, `descricao`, `diaSemana`, `horaInicio`, `duracaoMinutos`, `importancia`) e impõe o contrato que toda subclasse deve implementar (`getCorBase()`, `getTipo()`, `getBadge()`, `getResumoEspecifico()` e `desenharCartao(...)`). Não é possível instanciar um `Evento` genérico diretamente.
- **`EventoRepository` (`br.com.tabula.service.EventoRepository`):** interface que abstrai a camada de persistência (`salvar`, `atualizar`, `remover`, `buscarPorId`, `listarTodos`), desacoplando a lógica de negócio da implementação em memória (`EventoRepositoryMemoria`) e permitindo trocar futuramente por arquivo JSON ou banco de dados sem alterar o restante do sistema.

### 3. Encapsulamento
- Todos os atributos de `Evento` e de suas subclasses são declarados como `private`, acessados apenas por getters e setters controlados.
- Os setters e construtores protegem as invariantes do domínio: impedem títulos vazios/nulos, garantem duração mínima de 15 minutos, validam que o evento não ultrapasse `24:00` e impedem tempos negativos de aviso em `Lembrete`.
- Detalhes internos de renderização (como cálculo de luminância para contraste, truncamento de texto e desenho de ícones vetoriais) ficam encapsulados como métodos `protected` ou `private`.

### 4. Herança
- **Hierarquia de domínio:** `Reuniao`, `Tarefa` e `Lembrete` estendem (`extends`) a classe abstrata `Evento`, reutilizando todo o estado comum, validações e utilitários de desenho (`desenharFundoPadrao`, `desenharBadge`, `truncarTexto`) e acrescentando seus atributos específicos:
  - `Reuniao` → `linkOuLocal` (`String`)
  - `Tarefa` → `concluida` (`boolean`)
  - `Lembrete` → `notificarAntes` (`int`)
- **Hierarquia de interface:** os componentes gráficos estendem classes do Swing (`TabulaFrame extends JFrame`, `QuadroSemanalPanel extends JPanel`, `BarraFerramentas extends JPanel`, `CartaoEvento extends JComponent`, `EventoDialog extends JDialog`).

### 5. Polimorfismo
- **Polimorfismo de renderização:** o componente `CartaoEvento` conhece apenas a referência abstrata `Evento` e, em seu `paintComponent`, chama `evento.desenharCartao(g2, area, hover)`. Em tempo de execução (ligação dinâmica / *dynamic dispatch*), o Java executa a implementação específica de `Reuniao`, `Tarefa` ou `Lembrete` — cada uma desenhando sua cor, ícone vetorial, borda (sólida ou tracejada), badge e informações extras sem necessidade de `if/else` por tipo no componente de desenho.
- **Polimorfismo em coleções e serviços:** `AgendaService`, `EventoRepository` e `QuadroSemanalPanel` manipulam `List<Evento>` de forma uniforme, independentemente da subclasse concreta de cada item.
- **Polimorfismo funcional:** `FiltroEventos` implementa `Predicate<Evento>`, integrando-se diretamente à API de Streams (`stream().filter(criterio)`).

### 6. Outros Conceitos e Padrões Pertinentes
- **Enums ricos (com atributos e comportamento):**
  - `Importancia` encapsula o rótulo amigável e o valor `float alpha` de opacidade de cada nível.
  - `DiaSemana` mapeia os dias exibidos no quadro com abreviação e conversão a partir de `java.time.DayOfWeek`.
  - `TipoEvento` centraliza os tipos suportados nos filtros e no formulário.
- **Imutabilidade com Java `record`:** `FiltroEventos` e auxiliares internos de layout (`PosicaoSubColuna`, `ItemFiltro`, `IconePonto`) utilizam `record` (Java 17) para representar objetos de valor concisos e imutáveis.
- **Template Method (Padrão de Projeto):** `Evento` fornece o esqueleto visual reutilizável (`desenharFundoPadrao`, `desenharBadge`, cálculo de contraste) enquanto cada subclasse especializa o conteúdo no método `desenharCartao`.
- **Composição e Injeção de Dependência:** `TabulaFrame` recebe `AgendaService`, que por sua vez recebe `EventoRepository` no construtor, favorecendo baixo acoplamento e facilidade de teste.
- **Observer / Listeners:** `AgendaService` mantém uma lista de listeners (`Runnable`) notificados sempre que um evento é adicionado, atualizado ou removido, mantendo o quadro e o contador sincronizados automaticamente.

---

## Arquitetura e Estrutura de Pacotes

```text
tabula/
├── pom.xml
├── README.md
└── src/main/java/br/com/tabula/
    ├── app/
    │   └── TabulaApp.java                 # Ponto de entrada: configura FlatLaf + Inter e abre a janela
    ├── model/
    │   ├── DiaSemana.java                 # Enum SEGUNDA..DOMINGO
    │   ├── Importancia.java               # Enum BAIXA/MEDIA/ALTA/URGENTE com nível de opacidade (alpha)
    │   ├── TipoEvento.java                # Enum REUNIAO/TAREFA/LEMBRETE
    │   ├── Evento.java                    # Classe abstrata base + contrato polimórfico de desenho
    │   ├── Reuniao.java                   # Subclasse de Evento (+ linkOuLocal)
    │   ├── Tarefa.java                    # Subclasse de Evento (+ concluida)
    │   └── Lembrete.java                  # Subclasse de Evento (+ notificarAntes)
    ├── service/
    │   ├── EventoRepository.java          # Interface CRUD
    │   ├── EventoRepositoryMemoria.java   # Implementação em memória com IDs auto-incrementais
    │   ├── FiltroEventos.java             # Record Predicate<Evento> para filtros dinâmicos
    │   ├── AgendaService.java             # Regras de CRUD, ordenação, filtros e notificação à UI
    │   └── DadosIniciais.java             # Carga inicial de 6 eventos de demonstração
    └── ui/
        ├── Tema.java                      # Paleta de cores, fontes e constantes da grade
        ├── CartaoEvento.java              # JComponent que delega o desenho ao Evento (polimorfismo)
        ├── QuadroSemanalPanel.java        # Grade 7 dias × 07:00–22:00 com cabeçalho fixo e subcolunas
        ├── BarraFerramentas.java          # Toolbar com "+ Novo Evento", filtros e legenda
        ├── EventoDialog.java              # Diálogo modal de criação, edição e remoção
        └── TabulaFrame.java               # Janela principal da aplicação
```

---

## Tecnologias Utilizadas

- **Java 17+** (`java.time`, `record`, `switch` expressions, pattern matching para `instanceof`)
- **Apache Maven** (gerenciamento de dependências e build)
- **Java Swing / Java2D** (`Graphics2D`, `AlphaComposite`, formas vetoriais e anti-aliasing)
- **FlatLaf 3.5.4** + **FlatLaf Inter Font 4.0** (tema claro moderno)

---

## Como Executar

### Pré-requisitos
- **JDK 17** ou superior
- **Apache Maven 3.8+**

### Rodando direto com Maven

```bash
git clone https://github.com/biacasiano/tabula.git
cd tabula
mvn exec:java
```

### Gerando o JAR executável (Fat JAR)

```bash
mvn package
java -jar target/tabula-1.0.0-SNAPSHOT.jar
```
