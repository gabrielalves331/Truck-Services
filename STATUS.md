# TRUCK SERVICES — STATUS DO DESENVOLVIMENTO

Última atualização: 11/12/2026

Prazo de entrega: 14/12/2026.

## ETAPA ATUAL
Módulo 2, Parte A (veículos, fotos, busca e frontend estático): código entregue, aguardando a execução dos testes Maven pelo desenvolvedor.

## CONCLUÍDO
- [x] Banco PostgreSQL criado e PostGIS configurado.
- [x] Conexão com Spring Boot testada.
- [x] Repositório Git criado e inventário inicial gerado.
- [x] Diagnóstico técnico e plano de implementação (09/12).
- [x] Etapa 1: Models e Repositories (validada em 10/12, BUILD SUCCESS).
- [x] Módulo 1: cadastro, login com JWT e perfil (validado em 11/12: 14 testes, 0 falhas, 0 erros, BUILD SUCCESS).

## ENTREGUE, AGUARDANDO VALIDAÇÃO (Módulo 2, Parte A)
Funcionalidades:
- [x] Cadastro de veículo do motorista logado (placa única, normalizada).
- [x] Listagem dos próprios veículos, consulta, edição e ativação/desativação.
- [x] Fotos por URL: cadastro, consulta e remoção (uma principal; máximo de 10).
- [x] Busca de veículos por tipo, capacidade e proximidade (PostGIS), em GET /api/veiculos.
- [x] Frontend estático: arquivos de src/main/resources/static são públicos; a API em /api/** exige login.
- [x] Guia de integração para as telas: docs/API.md.

Classes criadas:
- dto/veiculo: VeiculoRequest, VeiculoAtivoRequest, VeiculoResponse, VeiculoResumoResponse, MotoristaPublicoResponse, FotoVeiculoRequest, FotoVeiculoResponse.
- service: VeiculoService, BuscaVeiculoService.
- controller: VeiculoController.
- testes: ApiTestBase, FrontendEstaticoTest (5), VeiculoApiTest (11), BuscaVeiculoApiTest (10); recurso de teste static/teste-frontend.html.

Arquivos modificados:
- config/SecurityConfig (regras por papel em /api/veiculos; /api/** autenticado; demais caminhos públicos).
- exception/NegocioException (404) e GlobalExceptionHandler (parâmetro inválido em português).
- repository/VeiculoRepository (findByIdIn, existsByPlacaAndIdNot) e FotoVeiculoRepository (countByVeiculoId, findByVeiculoIdAndPrincipalTrue, findByIdAndVeiculoId).
- STATUS.md, CLAUDE.md e docs/API.md.

Dependências adicionadas: nenhuma. pom.xml, application.properties e o banco não foram alterados.

Testes esperados após a Parte A: 40 (14 anteriores + 26 novos). Comando: .\mvnw.cmd clean test

Verificações feitas na entrega, fora do Maven (o ambiente de desenvolvimento do assistente não acessa o Maven):
- Compilação com Java 21 usando substitutos das bibliotecas do Spring.
- 80 verificações de lógica dos services com repositórios simulados.
- Restrição de foto principal conferida no PostgreSQL com PostGIS.
Não executados fora do seu ambiente: Spring, Hibernate (métodos novos dos repositories) e os 26 testes novos.

## PRÓXIMAS ETAPAS
- Parte B: solicitações de transporte (solicitar, listar, consultar, aceitar, recusar e mudar status).
- Integração com as telas em static e publicação (requisito essencial).
- Mensagens, avaliações e pagamento simulado, se sobrar tempo.

## ÚLTIMA DECISÃO
Frontend em HTML, CSS e JavaScript dentro de src/main/resources/static, servido pelo próprio Spring Boot, sem JSP e sem segundo servidor. Todo controller fica em /api; páginas, CSS, JS e imagens são públicos, e os dados privados ficam atrás da API.

## ÚLTIMA TAREFA EXECUTADA
Entrega da Parte A do Módulo 2 e atualização desta documentação.

## PRÓXIMA TAREFA
Executar .\mvnw.cmd clean test, informar o resultado e, estando limpo, iniciar a Parte B.

## PROBLEMAS CONHECIDOS
- A cópia antiga de TruckServicesApplicationTests (pacote truck_services) e o TesteController continuam no projeto, a pedido, para preservar os 14 testes. Remoção pendente de autorização.
- O Documento de Requisitos ainda cita React, Angular ou Vue e uma pasta frontend; precisa dizer HTML, CSS e JavaScript servidos pelo Spring Boot.
- Sem limite de tentativas de login; CNH vencida é aceita; o token vale até vencer (2 horas).
- Os testes de busca sem coordenadas assumem menos de 50 veículos ativos no banco (limite de resultados).
- Publicação na internet pendente. O Swagger é público e deve ser desativado na publicação.
