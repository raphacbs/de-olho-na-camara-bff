## ADDED Requirements

### Requirement: Sincronização de partidos

O sistema SHALL sincronizar partidos a partir da API Dados Abertos da Câmara, gravando em `camara_deputados.party` o id da Câmara (`camara_id`), a URI, a URL do logo (`logo_url`, vinda de `urlLogo` no detalhe `GET /partidos/{id}`) e a marca de partido em exercício. A carga SHALL incluir partidos que já tiveram deputado e não estão em exercício, além dos que estão. O fluxo SHALL se chamar `Parties`, SHALL entrar em `SyncExecutionGate` antes do trabalho e SHALL liberar a reserva em `finally`. SHALL existir `POST /api/v1/sync/parties`. `POST /api/v1/sync/all` SHALL executar esse fluxo. O agendamento padrão SHALL ser diário, no fuso `America/Recife`, e o fluxo SHALL aparecer na Cabine. A listagem sem filtro de data SHALL definir quem está em exercício. A listagem com intervalo de datas largo SHALL definir o conjunto persistido. Para cada partido listado, o sistema SHALL consultar o detalhe. Linha já existente com o mesmo `camara_id` SHALL ser atualizada. Se não houver `camara_id` e existir uma única linha local com a mesma sigla ainda sem id da Câmara, o sistema SHALL preencher essa linha. Nos demais casos, SHALL inserir linha nova, sem reutilizar o `id` local de outra linha. `logo_url` SHALL permanecer nulo quando o detalhe não trouxer `urlLogo`. Progresso de página SHALL ser retomável por `SyncProgressService`.

#### Scenario: Partido em exercício ganha logo

- **WHEN** o fluxo roda e o detalhe de um partido em exercício traz `urlLogo`
- **THEN** a linha correspondente fica com `camara_id`, `logo_url` e a marca de em exercício

#### Scenario: Partido histórico entra no catálogo

- **WHEN** a lista com intervalo de datas devolve um partido que não está na lista sem filtro
- **THEN** o sistema persiste a linha com `camara_id` e `logo_url`
- **AND** a marca de em exercício fica desligada

#### Scenario: Seed existente é amarrado pela sigla

- **WHEN** a Câmara devolve uma sigla que já existe em exatamente uma linha local sem `camara_id`
- **THEN** essa linha recebe o `camara_id` e o `logo_url`, sem criar outra linha da mesma sigla para esse id

#### Scenario: Sigla ambígua no seed

- **WHEN** mais de uma linha local sem `camara_id` compartilha a sigla devolvida pela Câmara
- **THEN** o sistema insere uma linha nova para aquele `camara_id`
- **AND** não escolhe uma das linhas locais para amarrar

#### Scenario: Detalhe sem logo

- **WHEN** o detalhe do partido não traz `urlLogo`
- **THEN** a linha é gravada com `logo_url` nulo
- **AND** uma sincronização anterior que já tinha logo não é apagada por falha de rede nesse detalhe

#### Scenario: Disparo manual

- **WHEN** um cliente autenticado chama `POST /api/v1/sync/parties`
- **THEN** o sistema inicia a sincronização de partidos e retorna confirmação conforme o contrato de sync

#### Scenario: Carga completa

- **WHEN** o cliente chama `POST /api/v1/sync/all`
- **THEN** a sincronização de partidos entra na sequência, antes da sincronização de deputados

#### Scenario: Retomada da página

- **WHEN** o fluxo é interrompido no meio da lista paginada
- **THEN** a execução seguinte continua a partir da página registrada em `sync_progress`
