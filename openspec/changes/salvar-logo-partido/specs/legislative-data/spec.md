## MODIFIED Requirements

### Requirement: Partidos políticos

O sistema SHALL expor `GET /api/v1/parties` retornando a lista de partidos disponíveis para filtros e exibição. Cada item SHALL seguir `PartyDto`, incluindo `camaraId` (id do partido na API Dados Abertos da Câmara) e `logoUrl` (valor de `urlLogo` do detalhe do partido). O campo `id` SHALL continuar sendo a chave local de `camara_deputados.party`. A lista SHALL conter no máximo uma linha por sigla. Quando mais de uma linha persistida compartilhar a sigla, a escolhida SHALL ser, nesta ordem: a marcada como em exercício, a de maior `camara_id`, a linha de catálogo ainda sem `camara_id`.

#### Scenario: Listar partidos

- **WHEN** o cliente autenticado chama o endpoint
- **THEN** o sistema retorna array de partidos conforme `PartyDto`
- **AND** cada item inclui `camaraId` e `logoUrl` quando esses dados foram sincronizados

#### Scenario: Uma sigla, um chip

- **WHEN** a tabela guarda mais de uma linha com a mesma sigla
- **THEN** a resposta traz uma única entrada dessa sigla
- **AND** essa entrada é a do partido em exercício, ou, se nenhum estiver em exercício, a de maior `camara_id`

#### Scenario: Partido sem logo na Câmara

- **WHEN** o detalhe do partido na Câmara não traz `urlLogo`
- **THEN** o item correspondente volta com `logoUrl` nulo
- **AND** sigla, nome e número eleitoral permanecem preenchidos conforme o que estiver persistido

## ADDED Requirements

### Requirement: Logo do partido do autor da proposição

O sistema SHALL incluir `partyLogoUrl` em cada deputado aninhado nas respostas de proposição que já devolvem `PoliticianDto` em `politicians`. A URL SHALL ser a do catálogo de partidos, resolvida pelo id presente em `party_uri` do deputado quando essa URI existir, e, na ausência dela, pela sigla canônica usada em `GET /api/v1/parties`.

#### Scenario: Autor com URI de partido

- **WHEN** o autor persistido tem `party_uri` apontando para um partido já sincronizado com `logo_url`
- **THEN** o `PoliticianDto` desse autor traz `partyLogoUrl` igual a essa URL

#### Scenario: Autor só com sigla

- **WHEN** o autor não tem `party_uri` e a sigla existe no catálogo
- **THEN** `partyLogoUrl` é o `logoUrl` da linha que `GET /api/v1/parties` devolveria para essa sigla

#### Scenario: Sigla sem logo

- **WHEN** não há logo persistido para o partido do autor
- **THEN** `partyLogoUrl` vem nulo
- **AND** o campo `party` continua com a sigla
