## Context

`camara_deputados.party` nasceu em `V15__party.sql` como catálogo fixo. O `id` é local (MDB = 1). A Câmara identifica o MDB como `36899`. O `PartyDto` documentado no `swagger.yaml` já usa `36899` no exemplo, mas a base não. Não há job de partido: `PartyRepository` só faz `findAll`.

O logo não vem em `GET /partidos` (`id`, `nome`, `sigla`, `uri`). Vem em `GET /partidos/{id}`, no campo `urlLogo`. Sem filtro, a lista traz só quem tem deputado em exercício (hoje 21). Com `dataInicio` e `dataFim`, a Câmara inclui quem já teve deputado.

O deputado guarda a sigla em `politicians.party` e a URI `…/partidos/{id}` em `politicians.party_uri`. Autores de proposição saem de um `json_build_object` em `PropositionRepository`, que já lê `pol.party`. Voto, discurso e a home SDUI não devolvem partido. `PoliticianSummaryDto` declara `party`, mas nenhuma operação do Swagger o referencia.

O sync existente passa por `SyncFlows`, `SyncExecutionGate`, `sync_schedule` e a Cabine. O fuso do agendamento é `America/Recife`.

## Goals / Non-Goals

**Goals:**

- Gravar o id da Câmara, a URI e a URL do logo, inclusive de partidos fora de exercício.
- Expor o logo em `GET /api/v1/parties` e em todo `PoliticianDto` já retornado (lista, detalhe, seguidos, autores de proposição).
- Resolver o logo na leitura, com uma única cópia na tabela `party`.
- Encaixar o fluxo no sync manual, no `sync/all`, no cron e na Cabine.

**Non-Goals:**

- Trocar o significado de `PartyDto.id`.
- Copiar `logo_url` para `politicians`.
- Alterar voto, discurso ou a home SDUI.
- Mudar o app mobile neste repositório. O cliente antigo ignora campo novo no JSON.
- Baixar o arquivo `.gif`. Persistimos a URL que a Câmara devolve.

## Decisions

### 1. Colunas novas, chave local preservada

Nova migração (a próxima versão Flyway; hoje a última é `V22`). Não editar `V15`.

- `camara_id INTEGER UNIQUE`
- `logo_url VARCHAR(500)`
- `uri VARCHAR(255)`
- `in_exercise BOOLEAN NOT NULL DEFAULT false`

`id` continua sendo a chave local. Partido novo recebe id por sequence a partir de `MAX(id)+1`, porque a coluna não é `SERIAL`. O id da Câmara não vira chave primária: as linhas 1–30 já estão em uso e o app trata `id` como número opaco, filtrando pela sigla.

`electoral_number` perde `UNIQUE` e passa a aceitar nulo. Número de legenda reaproveitado por partido antigo não pode impedir o insert. Os valores do seed permanecem.

Alternativa recusada: usar o id da Câmara como `PartyDto.id`. O exemplo do Swagger mente em relação ao seed, e mudar o campo no meio do caminho mistura dois significados.

### 2. Sync em duas leituras da lista, mais o detalhe

Fluxo `Parties` (`SyncFlows.PARTIES`), sem bloqueador, no mesmo estilo de votações. Cron padrão `0 0 22 * * *`, antes dos deputados. Entra em `DEFAULT_CRONS`, num `INSERT` em `sync_schedule`, na lista da Cabine e como primeiro passo de `SyncService.syncAll`. Endpoint `POST /api/v1/sync/parties` no `swagger.yaml`.

Passos:

1. `GET /partidos` sem data, paginado, guarda o conjunto de ids em exercício.
2. `GET /partidos?dataInicio=1822-05-01&dataFim={hoje}&itens=100`, página a página.
3. Para cada item, `GET /partidos/{id}` e lê `urlLogo`, `numeroEleitoral`, `uri`, `sigla`, `nome`.
4. Upsert:
   - se já existe `camara_id`, atualiza;
   - senão, se existe uma única linha com a mesma sigla e `camara_id` nulo, grava o id da Câmara nela (amarra o seed);
   - senão, insere linha nova.
5. `in_exercise` fica verdadeiro só para os ids do passo 1.

`urlLogo` ausente grava `null`. Checkpoint em `SyncProgressService` pela página da lista histórica, para retomar no mesmo padrão dos outros jobs. O volume é de dezenas de detalhes, não de milhares: as chamadas de detalhe seguem em série, na thread do job, sem `syncWorkerExecutor`.

Cliente em `CamaraDeputadosService`, no `HTTPShepherd` já usado para deputados.

Alternativa recusada: montar a URL `…/img/partidos/{SIGLA}.gif`. O padrão aparece nos exemplos (MDB, PT, UNIÃO), mas sigla com acento ou partido sem gif quebra. A fonte é o detalhe.

### 3. Uma sigla na listagem, várias linhas na tabela

A mesma sigla pode ter existido em mais de uma legislatura, com ids diferentes. A tabela guarda todas. `GET /api/v1/parties` devolve uma linha por sigla, para o chip do app não duplicar:

1. `in_exercise = true`
2. senão, maior `camara_id`
3. senão, a linha do seed (`camara_id` nulo)

`PartyDto` ganha `camaraId` e `logoUrl`. `id` permanece o local. `uri` fica só na tabela.

### 4. Logo do deputado por join, na leitura

`partyLogoUrl` em `PoliticianDto`. `PoliticianSummaryDto` ganha o mesmo campo para o schema não ficar pela metade, embora nenhuma operação o use hoje.

Resolução, nessa ordem:

1. id numérico no fim de `politicians.party_uri`, casado com `party.camara_id`;
2. senão, a linha canônica da sigla (a mesma regra da listagem).

O JSON de autores em `PropositionRepository` usa o mesmo critério. `pol.party_uri` já está na tabela, mesmo quando o JSON ainda não o expõe. Não é preciso gravar a URL no deputado: troca de partido no próximo sync de deputados passa a apontar para outra URI, e o join acompanha.

### 5. Contrato e geração

Atualizar `swagger.yaml` e regenerar as interfaces (`mvn generate-sources`). `PartyController` e o mapeamento de `PoliticianDto` (incluindo o `toApiDto` de autores) preenchem os campos novos. Filtro por sigla não muda.

## Risks / Trade-offs

- [Sigla repetida no histórico] → várias linhas, uma só na API; o deputado prefere o id da URI.
- [Seed amarrado à sigla errada se dois partidos antigos compartilham a sigla e os dois ainda têm `camara_id` nulo] → só amarra quando existe uma única linha local com aquela sigla e sem `camara_id`. Havendo ambiguidade, insere linha nova e deixa o seed sem id da Câmara.
- [Número de legenda repetido] → unicidade removida.
- [Logo nulo para partido que a Câmara não tem] → resposta com `logoUrl` / `partyLogoUrl` nulos; a sigla em texto continua.
- [Página histórica longa ou instabilidade da API] → checkpoint por página; detalhe que falhar conta em `error_count` e não apaga logo já gravado.
- [Cliente antigo] → campos novos são aditivos. Rollback de código deixa as colunas sem uso. Não há migração destrutiva.

## Migration Plan

1. Subir a migração com colunas anuláveis e a sequence. O `GET /api/v1/parties` segue válido, com logo nulo até o primeiro sync.
2. Disparar `POST /api/v1/sync/parties` (ou esperar o cron das 22h, fuso `America/Recife`).
3. App passa a ler `logoUrl` e `partyLogoUrl` em mudança separada.

Rollback de aplicação: voltar o binário. As colunas extras não são lidas. Não reescrever migração já aplicada.

## Open Questions

Nenhuma que impeça a implementação. O desenho do logo no app fica fora deste repositório.
