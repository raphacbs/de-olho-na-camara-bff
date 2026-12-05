## Why

O app mostra a sigla do partido em texto porque o BFF não guarda a URL do logo. A API Dados Abertos da Câmara expõe `urlLogo` no detalhe de cada partido (`GET /partidos/{id}`), e a tabela `party` hoje é um seed estático, com id local, sem esse campo e sem sincronização.

## What Changes

- Persistir `camara_id`, `uri` e `logo_url` em `camara_deputados.party`, inclusive para partidos que não têm deputado em exercício.
- Sincronizar o catálogo com a Câmara: lista paginada em intervalo largo de datas e, para cada item, o detalhe que traz `urlLogo`.
- Devolver o logo em todo contrato que já expõe partido: `GET /api/v1/parties` e as respostas de deputado (lista, detalhe, seguidos e autores dentro de proposições).
- Manter o `id` de `PartyDto` como chave local da tabela. O id da Câmara entra em campo próprio (`camaraId`).
- A listagem de partidos continua com uma linha por sigla, para o filtro do app não duplicar chip. Linhas históricas da mesma sigla ficam na tabela.

## Capabilities

### New Capabilities

- (nenhuma)

### Modified Capabilities

- `legislative-data`: o catálogo de partidos passa a incluir logo e id da Câmara; autores de proposição passam a trazer a URL do logo.
- `politicians`: lista, detalhe e seguidos passam a trazer a URL do logo do partido do deputado.
- `data-sync`: novo fluxo de sincronização de partidos, agendado e disparável, que grava id da Câmara e `urlLogo`.

## Impact

- **Banco**: nova migração Flyway (não alterar `V15__party.sql`). Colunas `camara_id`, `logo_url` e `uri`. A unicidade de `electoral_number` deixa de valer, e a coluna passa a aceitar nulo, porque legenda antiga pode repetir número.
- **API**: `swagger.yaml` — `PartyDto.logoUrl` e `PartyDto.camaraId`; `PoliticianDto.partyLogoUrl` e `PoliticianSummaryDto.partyLogoUrl`. Regenerar as interfaces OpenAPI.
- **Sync**: fluxo novo `Parties` no padrão dos demais (`SyncExecutionGate`, `SyncFlows`, Cabine, fuso `America/Recife`). Cliente HTTP em `CamaraDeputadosService` para `/partidos` e `/partidos/{id}`.
- **Leitura**: join na hora da consulta, sem copiar a URL para `politicians`. Preferir o id embutido em `party_uri`; se a URI estiver vazia, usar a sigla canônica (partido em exercício, senão o `camara_id` mais recente).
- **Fora deste BFF**: o app mobile precisa passar a ler os campos novos. Voto, discurso e a home SDUI não expõem partido e não mudam.
