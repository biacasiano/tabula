# tabula — sua agenda como um quadro branco

**Tabula** é uma aplicação desktop desenvolvida em **Java 17**, **Swing** e **FlatLaf** que transforma a sua semana em um **quadro branco visual**. Em vez de um calendário denso e cheio de linhas, você enxerga os 7 dias da semana de uma só vez: cada compromisso é um cartão cuja **altura mostra a duração**, a **cor mostra o tipo** e a **transparência mostra a importância**.

---

## Visão Geral e Identidade Visual

- **Visual editorial minimalista:** paleta quente em tons de papel (`#F6EFE1`, `#EFE6D5`, `#E8DDC8`, `#D3C7AE`, `#655F52`, `#1D1A15`) com tipografia monoespaçada (`Courier Prime`, com fallback automático para `Courier New` / `Monospaced`).
- **Quadro semanal (`seg` a `dom`):** os 7 dias da semana exibidos lado a lado com destaque sutil para o dia atual e cartões empilhados em ordem de horário.
- **Altura proporcional:** cada cartão tem altura proporcional à sua duração (`30m`, `45m`, `1h`, `1h30`, `2h`...).
- **Cor por tipo de evento:**
  - **Reunião** — Azul (`#6AA1EE`), exibe duração, horário e local/link.
  - **Tarefa** — Verde (`#72C887`), com checkbox vetorial e título riscado quando concluída.
  - **Lembrete** — Amarelo (`#F2C96B`), borda tracejada e indicação de aviso prévio (`15m antes`).
- **Transparência por importância:** quanto mais importante o evento, mais sólido/opaco é o cartão (`BAIXA`: 35%, `MEDIA`: 55%, `ALTA`: 78%, `URGENTE`: 100%).
- **Legenda integrada no quadro:** rodapé do quadro mostra as cores por tipo e os níveis de opacidade por importância.

---

## Funcionalidades

- **CRUD completo de eventos:**
  - **Criar:** clique no botão **+ novo evento** no topo direito ou dê um **duplo-clique** na coluna de qualquer dia.
  - **Editar:** clique diretamente sobre qualquer cartão para abrir o formulário preenchido.
  - **Remover:** na própria janela de edição do evento, clique em **remover** (com janela de confirmação).
- **Formulário dinâmico por subclasse:** ao escolher **Reunião**, **Tarefa** ou **Lembrete**, o campo específico muda automaticamente (`local / link`, checkbox `concluída` ou `notificar antes em minutos`).
- **Filtros em tempo real:** filtre instantaneamente por **Tipo** (`todos`, `reunião`, `tarefa`, `lembrete`) e por **Importância** (`todas`, `baixa`, `média`, `alta`, `urgente`), com botão **limpar** e contador dinâmico.
- **Persistência automática local:** todas as alterações (criação, edição e remoção) são salvas automaticamente em `~/.tabula/eventos.json` (no Windows, `C:\Users\<usuario>\.tabula\eventos.json`), mantendo sua agenda preservada ao fechar e reabrir o programa.
- **Tooltips e dados iniciais:** passar o mouse sobre um cartão destaca a borda e mostra todos os detalhes; na primeira abertura, **6 eventos variados de exemplo** são carregados automaticamente.

---

## Aspectos Técnicos de P.O.O. (Programação Orientada a Objetos)

O projeto foi organizado em pacotes limpos (`app`, `model`, `service`, `ui`) para aplicar de forma clara os principais conceitos de Orientação a Objetos em Java:

### 1. Classes e Objetos
Cada conceito do domínio e da interface é modelado como uma classe com responsabilidade única (`Evento`, `Reuniao`, `Tarefa`, `Lembrete`, `AgendaService`, `CartaoEvento`, `QuadroSemanalPanel`, `EventoDialog`). Em execução, cada compromisso vira um objeto concreto armazenado no repositório e renderizado por um objeto `CartaoEvento`.

### 2. Abstração
- **`Evento` (`br.com.tabula.model.Evento`):** classe abstrata que reúne os atributos comuns de qualquer compromisso (`id`, `titulo`, `descricao`, `diaSemana`, `horaInicio`, `duracaoMinutos`, `importancia`) e define o contrato obrigatório para as subclasses (`getCorBase()`, `getTipo()`, `getBadge()`, `getResumoEspecifico()` e `desenharCartao(...)`).
- **`EventoRepository` (`br.com.tabula.service.EventoRepository`):** interface que abstrai as operações CRUD (`salvar`, `atualizar`, `remover`, `buscarPorId`, `listarTodos`), desacoplando a lógica de negócio da implementação em memória (`EventoRepositoryMemoria`).

### 3. Encapsulamento
- Todos os atributos de `Evento` e suas subclasses são `private`, acessados via getters e setters com validação de regras de negócio (título não vazio, duração mínima de 15 minutos, horário dentro do limite de `24:00` e aviso prévio não negativo).
- Detalhes internos de renderização (bordas arredondadas, `AlphaComposite`, truncamento de texto e checkbox vetorial) permanecem protegidos (`protected` / `private`).

### 4. Herança
- **Hierarquia de domínio:** `Reuniao`, `Tarefa` e `Lembrete` herdam (`extends`) de `Evento`, reutilizando validações, formatação de horário/duração e desenho base, e adicionando atributos exclusivos:
  - `Reuniao` → `linkOuLocal` (`String`)
  - `Tarefa` → `concluida` (`boolean`)
  - `Lembrete` → `notificarAntes` (`int`)
- **Hierarquia de interface:** os componentes gráficos herdam de classes do Swing (`TabulaFrame extends JFrame`, `QuadroSemanalPanel extends JPanel`, `BarraFerramentas extends JPanel`, `CartaoEvento extends JComponent`, `EventoDialog extends JDialog`).

### 5. Polimorfismo
- **Polimorfismo de desenho:** `CartaoEvento` recebe apenas uma referência abstrata `Evento` e chama `evento.desenharCartao(g2, area, hover)`. Em tempo de execução (*dynamic dispatch*), o Java executa o desenho específico de `Reuniao`, `Tarefa` ou `Lembrete` sem precisar de `if/else` por tipo.
- **Polimorfismo em coleções e filtros:** `AgendaService`, `EventoRepository` e `QuadroSemanalPanel` manipulam `List<Evento>` de forma uniforme, e `FiltroEventos` implementa `Predicate<Evento>`.

### 6. Outros Conceitos e Padrões Pertinentes
- **Enums ricos:** `Importancia` guarda o rótulo e o `float alpha` de opacidade; `DiaSemana` mapeia os 7 dias e a conversão a partir de `DayOfWeek`; `TipoEvento` centraliza os tipos.
- **Imutabilidade com `record` (Java 17):** usado em `FiltroEventos` e auxiliares internos de UI.
- **Template Method:** `Evento` fornece o esqueleto visual em `desenharFundoPadrao(...)`, enquanto cada subclasse especializa o conteúdo em `desenharCartao(...)`.
- **Composição e Injeção de Dependência:** `TabulaFrame` recebe `AgendaService`, que recebe `EventoRepository` pelo construtor.
- **Observer / Listeners:** `AgendaService` notifica automaticamente a interface sempre que um evento é criado, editado ou removido.

---

## Estrutura do Projeto

```text
tabula/
├── pom.xml
├── README.md
└── src/main/java/br/com/tabula/
    ├── app/
    │   └── TabulaApp.java                 # Ponto de entrada (FlatLaf + tema creme)
    ├── model/
    │   ├── DiaSemana.java                 # Enum SEGUNDA..DOMINGO
    │   ├── Importancia.java               # Enum BAIXA/MEDIA/ALTA/URGENTE + alpha
    │   ├── TipoEvento.java                # Enum REUNIAO/TAREFA/LEMBRETE
    │   ├── Evento.java                    # Classe abstrata base + desenho polimórfico
    │   ├── Reuniao.java                   # Subclasse (+ linkOuLocal)
    │   ├── Tarefa.java                    # Subclasse (+ concluida)
    │   └── Lembrete.java                  # Subclasse (+ notificarAntes)
    ├── service/
    │   ├── EventoRepository.java          # Interface CRUD
    │   ├── EventoRepositoryArquivo.java   # Persistência local automática em ~/.tabula/eventos.json
    │   ├── EventoRepositoryMemoria.java   # Implementação em memória (útil para testes)
    │   ├── FiltroEventos.java             # Record Predicate<Evento>
    │   ├── AgendaService.java             # CRUD, filtros e notificação à UI
    │   └── DadosIniciais.java             # 6 eventos iniciais na primeira abertura
    └── ui/
        ├── Tema.java                      # Paleta, tipografia monoespaçada e logo vetorial
        ├── CartaoEvento.java              # Componente visual que delega ao Evento
        ├── QuadroSemanalPanel.java        # Quadro semanal (seg–dom) + legenda integrada
        ├── BarraFerramentas.java          # Cabeçalho, filtros e botão "+ novo evento"
        ├── EventoDialog.java              # Diálogo modal de criar, editar e remover
        └── TabulaFrame.java               # Janela principal
```

---

## Passo a Passo: Como Instalar e Rodar na sua Máquina

### Passo 1 — Instalar o Java 17 (ou superior)
1. Verifique se você já tem o Java instalado abrindo o **PowerShell / Terminal** e rodando:
   ```bash
   java -version
   ```
2. Se não tiver (ou for menor que 17), baixe em **https://adoptium.net/** (escolha **JDK 17** ou **JDK 21**) e siga o instalador padrão.

### Passo 2 — Instalar o Maven
1. Verifique se o Maven já está instalado:
   ```bash
   mvn -version
   ```
2. Se não estiver, instale de acordo com o seu sistema:
   - **Windows (mais rápido):** abra o PowerShell e rode:
     ```powershell
     winget install Apache.Maven
     ```
     Depois **feche e abra novamente** o PowerShell.
   - **Linux (Ubuntu / Debian):**
     ```bash
     sudo apt update && sudo apt install maven
     ```
   - **macOS (Homebrew):**
     ```bash
     brew install maven
     ```

### Passo 3 — Baixar o projeto
- **Com Git:**
  ```bash
  git clone https://github.com/biacasiano/tabula.git
  cd tabula
  ```
- **Ou sem Git:** clique no botão verde **Code → Download ZIP** nesta página, extraia o arquivo `.zip` em uma pasta do seu computador e entre na pasta `tabula` (onde está o arquivo `pom.xml`).

### Passo 4 — Executar o Tabula
1. Abra o terminal **dentro da pasta `tabula`** *(no Windows: abra a pasta `tabula` no Explorador de Arquivos, clique com o botão direito em um espaço vazio e escolha **Abrir no Terminal**)*.
2. Execute:
   ```bash
   mvn compile exec:java
   ```
Na primeira execução, o Maven baixa automaticamente o **FlatLaf** e abre a janela do **Tabula**.

#### Alternativas opcionais
- **Pelo IntelliJ IDEA / VS Code:** abra a pasta `tabula`, aguarde o Maven sincronizar, abra `TabulaApp.java` e clique em **Run (▶)**.
- **Gerar um `.jar` executável:**
  ```bash
  mvn package
  java -jar target/tabula-1.0.0-SNAPSHOT.jar
  ```
