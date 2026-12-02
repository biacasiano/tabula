# tabula

Quadro visual de agenda. Calendários tradicionais mostram uma lista de horários; o tabula transforma a semana
num quadro branco em que **cada compromisso é um cartão**:

- a **cor** do cartão é a **importância** (vermelho = alta, amarelo = média, azul = baixa);
- a **altura** do cartão é a **duração**;
- borda tracejada e um **"!"** avisam que o horário **conflita** com outro compromisso;
- cada coluna mostra quanto do dia já está ocupado (barra de carga) e a lateral resume a semana.

## Como rodar

Requisitos: **JDK 17 ou mais novo** e **Maven 3.9+** (ou abra a pasta no IntelliJ, que já traz os dois).
Na primeira execução o Maven baixa JavaFX e JUnit.

Testes:

```bash
mvn test
```

Interface gráfica (abre com dados de exemplo):

```bash
mvn javafx:run
```

Versão de console, com os dados de exemplo (roteiro, passo 2):

```bash
mvn compile exec:java
```

Versão de console lendo um arquivo `.ics` (arquivo e, opcionalmente, uma data da semana desejada):

```bash
mvn compile exec:java "-Dexec.args=agenda.ics 2026-03-04"
```

## Como usar

| Quero... | Faça |
|---|---|
| Ver outro dia ou semana | Botões `‹` `Hoje` `›`, ou o seletor de data. `Dia` / `Semana` troca a visão |
| Criar um compromisso | Menu **+ Novo** (Reunião, Tarefa ou Lembrete) ou duplo clique numa área vazia da coluna |
| Editar | Duplo clique no cartão, ou botão direito → *Editar…* |
| Remover | Botão direito → *Remover…* |
| Concluir uma tarefa | Botão direito → *Marcar como concluída* |
| Remarcar para outro dia | Arraste o cartão para a coluna do outro dia (o horário se mantém) |
| Filtrar | Painel lateral: importância, tipo e busca por texto (título, pessoa ou local, sem diferenciar acentos). Sem nada marcado, mostra tudo |
| Importar do Outlook | Exporte o calendário como `.ics` e use **Arquivo → Importar .ics…** |
| Exportar | **Arquivo → Exportar .ics…** |

## Estrutura

```
src/main/java/br/com/tabula
├── Main.java                 ponto de entrada da interface gráfica
├── dominio/                  regras do negócio, sem nenhuma dependência de tela
│   ├── Evento                classe abstrata (título, período, importância)
│   ├── Reuniao, Tarefa, Lembrete
│   ├── Importancia, TipoEvento   (enums)
│   ├── Exportavel            (interface)
│   ├── ConteudoCartao        o que um evento mostra no cartão
│   └── FormatoICS, Formatos  utilitários de formato
├── agenda/                   o quadro e os serviços em volta dele
│   ├── Quadro                guarda eventos, filtra, ordena, exporta
│   ├── Filtravel (interface) e FiltroEventos
│   ├── FonteDeAgenda (interface) e FonteMock
│   ├── ServicoDeConflitos e Conflito
│   └── ResumoDoPeriodo
├── ics/                      leitura de arquivos .ics
│   ├── LeitorICS
│   └── FonteArquivoICS
├── console/AppConsole        versão em texto
└── ui/                       JavaFX
    ├── TabulaApp, TelaPrincipal
    ├── CartaoEvento
    └── DialogoEvento
```

A seta só vai de fora para dentro: `ui` e `console` conhecem `agenda` e `dominio`; `dominio` não conhece ninguém.

## Diagrama de classes

```mermaid
classDiagram
    direction TB

    class Evento {
        <<abstract>>
        -String id
        -String titulo
        -LocalDateTime inicio
        -LocalDateTime fim
        -Importancia importancia
        +getDuracao() Duration
        +setPeriodo(inicio, fim) void
        +moverParaDia(dia) void
        +sobrepoe(outro) boolean
        +getTipo() TipoEvento
        +ocupaTempo() boolean
        +desenhar() ConteudoCartao
    }
    class Reuniao {
        -List participantes
        -String local
        -String link
    }
    class Tarefa {
        -boolean concluida
    }
    class Lembrete
    class Importancia {
        <<enumeration>>
        ALTA
        MEDIA
        BAIXA
    }
    class TipoEvento {
        <<enumeration>>
        REUNIAO
        TAREFA
        LEMBRETE
    }
    class Exportavel {
        <<interface>>
        +exportar() String
    }
    class Filtravel {
        <<interface>>
        +filtrar(filtro) List
    }
    class FonteDeAgenda {
        <<interface>>
        +buscarEventos(inicio, fim) List
    }
    class Quadro {
        +adicionar(evento) boolean
        +substituir(evento) void
        +remover(id) boolean
        +filtrar(filtro) List
        +importarDe(fonte, inicio, fim) List
        +exportar() String
    }
    class FiltroEventos
    class ServicoDeConflitos {
        +detectar(eventos) List
        +idsEmConflito(eventos) Set
    }
    class ResumoDoPeriodo
    class FonteMock
    class FonteArquivoICS
    class LeitorICS
    class TelaPrincipal
    class CartaoEvento

    Evento <|-- Reuniao
    Evento <|-- Tarefa
    Evento <|-- Lembrete
    Evento ..|> Exportavel
    Evento --> Importancia
    Evento ..> TipoEvento
    Quadro ..|> Filtravel
    Quadro ..|> Exportavel
    Quadro o-- Evento
    Quadro ..> FonteDeAgenda
    Quadro ..> FiltroEventos
    FonteMock ..|> FonteDeAgenda
    FonteArquivoICS ..|> FonteDeAgenda
    FonteArquivoICS ..> LeitorICS
    ServicoDeConflitos ..> Evento
    ResumoDoPeriodo ..> ServicoDeConflitos
    TelaPrincipal --> Quadro
    TelaPrincipal ..> ServicoDeConflitos
    TelaPrincipal ..> CartaoEvento
    CartaoEvento ..> Evento
```

## Onde aparecem os pilares de P.O.O.

| Conceito | Onde |
|---|---|
| **Abstração** | `Evento` (abstrata) reúne o que todo compromisso tem: título, período, importância |
| **Herança** | `Reuniao`, `Tarefa` e `Lembrete` estendem `Evento` |
| **Polimorfismo** | `Evento.desenhar()`, `getTipo()`, `ocupaTempo()`, `textoParaBusca()` e as propriedades de exportação mudam em cada subclasse. Quem usa (`CartaoEvento`, `ServicoDeConflitos`, `FiltroEventos`) trata todos como `Evento`. Também `FonteDeAgenda`: `FonteMock` e `FonteArquivoICS` são intercambiáveis |
| **Encapsulamento** | Atributos privados e setters que validam: título obrigatório, fim depois do início, mesmo dia, importância obrigatória. Se a validação falha, o objeto não muda |
| **Interface** | `FonteDeAgenda`, `Filtravel`, `Exportavel` |
| **Enum** | `Importancia { ALTA, MEDIA, BAIXA }` e `TipoEvento { REUNIAO, TAREFA, LEMBRETE }` |
| **Baixo acoplamento** | `Quadro` só conhece a interface `FonteDeAgenda`; o domínio não conhece JavaFX |

Um detalhe sobre o `desenhar()` da proposta: ele devolve um `ConteudoCartao` (texto de horário, duração, título e
detalhes), não um componente JavaFX. Assim cada tipo continua decidindo como se mostra, mas o domínio não depende da
biblioteca gráfica, e as regras podem ser testadas sem abrir janela. A `CartaoEvento` transforma o conteúdo em tela.

## Fontes de agenda

`Quadro.importarDe(fonte, inicio, fim)` aceita qualquer `FonteDeAgenda`:

| Implementação | Situação |
|---|---|
| `FonteMock` | Pronta. Uma semana de exemplo, com conflitos de propósito |
| `FonteArquivoICS` | Pronta. Lê arquivos exportados do Outlook (`.ics`) |
| `FonteOutlookGraph` | **Não feita** (passo opcional). Exige cadastro de app no Azure e OAuth2 |

Para fazer a integração real, basta criar uma classe que implemente `FonteDeAgenda.buscarEventos(inicio, fim)`,
chame a Microsoft Graph (`GET /me/calendarView?startDateTime=...&endDateTime=...`) e converta cada item em
`Reuniao`/`Lembrete`. Nada mais no projeto precisa mudar.

## Regras e limitações

- **Um compromisso começa e termina no mesmo dia.** Isso mantém o quadro simples (cada cartão pertence a uma coluna).
  Na importação, o que atravessa a meia-noite é cortado às 23:59.
- **Lembrete não tem duração** e nunca gera conflito. **Tarefa concluída** também deixa de gerar conflito.
  Compromissos colados (um termina às 10h, o outro começa às 10h) não são conflito.
- **Importação de `.ics`:**
  - `VEVENT` vira reunião, `VTODO` vira tarefa; evento de dia inteiro ou sem duração vira lembrete;
  - a importância vem de `PRIORITY` (1–4 alta, 5 média, 6–9 baixa) ou de `X-MICROSOFT-CDO-IMPORTANCE`;
  - horário em UTC (`Z`) é convertido para o fuso do computador; horário com `TZID` é lido como horário local;
  - sem fim nem duração, o compromisso dura 30 minutos;
  - **eventos recorrentes (`RRULE`) não são expandidos**: só a primeira ocorrência aparece;
  - itens sem `DTSTART` são ignorados (a quantidade aparece na barra de status).
- Importar o mesmo arquivo duas vezes não duplica nada (a identidade é o `UID`).
- Os dados ficam só em memória: ao fechar o programa, o que foi criado se perde (use **Exportar .ics** para guardar).

## Roteiro

| # | Passo | Situação |
|---|---|---|
| 1 | Modelar as classes (UML) | Diagrama acima |
| 2 | Domínio + `FonteMock` + console | `AppConsole` |
| 3 | Interface do quadro em JavaFX | `ui/` |
| 4 | CRUD, filtros e conflitos | Incluído, junto com resumo da semana e arrastar para remarcar |
| 5 | Importação de `.ics` | `FonteArquivoICS` (e exportação) |
| 6 | Integração com o Outlook (opcional) | Pendente |
