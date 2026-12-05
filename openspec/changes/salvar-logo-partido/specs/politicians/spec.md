## MODIFIED Requirements

### Requirement: Listagem paginada de deputados

O sistema SHALL expor `GET /api/v1/politicians` com paginação (`page`, `size`) e filtros opcionais por nome, partido (sigla) e UF, retornando dados sincronizados da Câmara. Cada `PoliticianDto` SHALL incluir `partyLogoUrl`, resolvido pelo id de partido presente em `partyUri` quando a URI existir e, na ausência dela, pela sigla canônica de `GET /api/v1/parties`.

#### Scenario: Lista com filtros

- **WHEN** o cliente autenticado solicita a lista com `party` e `state`
- **THEN** o sistema retorna apenas deputados que atendem aos filtros, paginados

#### Scenario: Logo do partido na lista

- **WHEN** o deputado da página tem partido com `logo_url` persistido
- **THEN** o item traz `partyLogoUrl` com essa URL

#### Scenario: Deputado sem logo de partido

- **WHEN** não há logo persistido para o partido do deputado
- **THEN** `partyLogoUrl` vem nulo
- **AND** `party` continua com a sigla

### Requirement: Detalhe de deputado

O sistema SHALL expor `GET /api/v1/politicians/{id}` retornando os dados do deputado identificado pelo id interno ou identificador definido no contrato OpenAPI. O `PoliticianDto` SHALL incluir `partyLogoUrl` com a mesma regra de resolução da listagem.

#### Scenario: Deputado existente

- **WHEN** o id corresponde a um deputado persistido
- **THEN** o sistema retorna o detalhe completo conforme `PoliticianDto`
- **AND** `partyLogoUrl` segue o logo persistido do partido, ou nulo se não houver

#### Scenario: Deputado inexistente

- **WHEN** o id não existe
- **THEN** o sistema responde com erro apropriado (ex.: 404) conforme implementação

### Requirement: Listar políticos seguidos

O sistema SHALL expor `GET /api/v1/followed` para o usuário autenticado, listando deputados associados em `user_followed_politicians`, com paginação. Cada item SHALL incluir `partyLogoUrl` com a mesma regra da listagem de deputados.

#### Scenario: Usuário com seguidos

- **WHEN** o usuário possui vínculos de follow
- **THEN** o sistema retorna a lista paginada de políticos seguidos
- **AND** cada item traz `partyLogoUrl` quando o partido tem logo persistido
