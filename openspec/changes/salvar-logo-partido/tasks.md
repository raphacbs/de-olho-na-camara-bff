## 1. Banco

- [x] 1.1 Criar a próxima migração Flyway em `party`: `camara_id` único, `logo_url`, `uri`, `in_exercise` com default falso, sequence para `id` a partir de `MAX(id)+1`, e `electoral_number` anulável sem unicidade
- [x] 1.2 Inserir o fluxo `Parties` em `sync_schedule` com cron `0 0 22 * * *` e `enabled` verdadeiro, sem alterar linhas já aplicadas

## 2. Contrato HTTP

- [x] 2.1 Acrescentar `camaraId` e `logoUrl` em `PartyDto`, e `partyLogoUrl` em `PoliticianDto` e `PoliticianSummaryDto`, no `swagger.yaml`
- [x] 2.2 Acrescentar `POST /api/v1/sync/parties` no mesmo contrato dos outros disparos de sync
- [x] 2.3 Rodar `mvn generate-sources` e implementar os métodos novos nas interfaces geradas

## 3. Sincronização

- [x] 3.1 Buscar `GET /partidos` e `GET /partidos/{id}` em `CamaraDeputadosService`, lendo `urlLogo`, `numeroEleitoral`, sigla, nome e URI
- [x] 3.2 Persistir o upsert no repositório: atualiza por `camara_id`, amarra a única linha local da sigla sem `camara_id`, senão insere; não apaga `logo_url` já gravado quando o detalhe falha
- [x] 3.3 Criar `PartySyncJob` no fluxo `Parties`, com `SyncExecutionGate`, checkpoint de página e as duas listas (sem data para em exercício, com intervalo largo para o catálogo)
- [x] 3.4 Registrar o fluxo em `SyncFlows` (sem bloqueador), `DEFAULT_CRONS`, Cabine, `SyncService` (método próprio e primeiro passo de `syncAll`)

## 4. Leitura

- [x] 4.1 Fazer `GET /api/v1/parties` devolver uma linha por sigla, na ordem em exercício, maior `camara_id`, linha sem `camara_id`, preenchendo `camaraId` e `logoUrl`
- [x] 4.2 Preencher `partyLogoUrl` na lista, no detalhe e nos seguidos, preferindo o id de `party_uri` e caindo na sigla canônica
- [x] 4.3 Preencher `partyLogoUrl` nos autores de proposição com a mesma regra, no JSON de `PropositionRepository` e no mapeamento para `PoliticianDto`

## 5. Verificação

- [x] 5.1 Cobrir com teste a deduplicação por sigla, o logo nulo e a preferência da URI sobre a sigla
- [x] 5.2 Rodar `mvn -DskipTests=false test` e corrigir falhas
