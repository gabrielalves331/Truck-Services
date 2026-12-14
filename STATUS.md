# TRUCK SERVICES — STATUS DO DESENVOLVIMENTO

Última atualização: 12/12/2026

Prazo de entrega: 14/12/2026.

## ETAPA ATUAL
Módulo 2, Parte B, etapa B2 (mudança de status): código entregue, aguardando a execução dos testes Maven pelo desenvolvedor.

## CONCLUÍDO
- [x] Banco PostgreSQL criado e PostGIS configurado.
- [x] Conexão com Spring Boot testada.
- [x] Repositório Git criado e inventário inicial gerado.
- [x] Diagnóstico técnico e plano de implementação (09/12).
- [x] Etapa 1: Models e Repositories (validada em 10/12, BUILD SUCCESS).
- [x] Módulo 1: cadastro, login com JWT e perfil (validado em 11/12, BUILD SUCCESS).
- [x] Módulo 2, Parte A: veículos, fotos, busca por proximidade e frontend estático (validada em 12/12: 40 testes, 0 falhas, 0 erros, BUILD SUCCESS em 30,5 s).

## ENTREGUE, AGUARDANDO VALIDAÇÃO (Módulo 2, Parte B)
Funcionalidades:
- [x] Solicitação de transporte pelo demandante (POST /api/servicos), com validações e regras de capacidade, veículo ativo e motorista disponível.
- [x] Lista dos serviços do usuário, com filtros status e como (GET /api/servicos).
- [x] Solicitações pendentes dos veículos do motorista logado (GET /api/servicos/recebidas).
- [x] Consulta de um serviço, restrita aos participantes (GET /api/servicos/<built-in function id>); quem não participa recebe 404.
- [x] Mudança de status (PATCH /api/servicos/{id}/status): motorista aceita, recusa, inicia e conclui; demandante cancela em SOLICITADO ou ACEITO; motorista cancela só em ACEITO; ninguém cancela em EM_ANDAMENTO; RECUSADO, CONCLUIDO e CANCELADO são finais.
- [x] Proteção contra mudanças simultâneas: o UPDATE condicional do repository devolve 409 quando outra pessoa mudou o status antes.

Classes criadas:
- service: FluxoStatusServico, ServicoService.
- dto/servico: SolicitacaoRequest, ServicoResponse, StatusRequest.
- controller: ServicoController.
- testes: FluxoStatusServicoTest (7), ServicoServiceTest (19), ServicoApiTest (18).

Arquivos modificados:
- config/SecurityConfig (POST /api/servicos para DEMANDANTE; GET /api/servicos/recebidas para MOTORISTA).
- ApiTestBase (métodos de apoio cadastrarMotoristaEDemandante e idDe).
- docs/API.md, STATUS.md e CLAUDE.md.

Dependências adicionadas: nenhuma. pom.xml, application.properties, entidades, repositories e o banco não foram alterados.

Testes esperados: 84 (40 anteriores + 44 novos). Comando: .\mvnw.cmd clean test

Verificações feitas na entrega:
- Compilação com Java 21 usando substitutos das bibliotecas do Spring.
- 26 testes de unidade (fluxo de status e ServicoService) executados de verdade com JUnit e Mockito, sem Spring nem banco: todos passaram.
- Restrições da tabela servico e UPDATE condicional conferidos no PostgreSQL com PostGIS.
- O ambiente de desenvolvimento do assistente não acessa o Maven: Spring, Hibernate e os testes de API (18 em ServicoApiTest) não foram executados fora do seu ambiente.

## PRÓXIMAS ETAPAS
- Integração com as telas em static e demonstração do fluxo completo.
- Publicação na internet (requisito essencial).
- Mensagens, avaliações e pagamento simulado, se sobrar tempo.

## ÚLTIMA DECISÃO
Cancelamento: o demandante cancela em SOLICITADO ou ACEITO; o motorista cancela somente em ACEITO (em SOLICITADO ele recusa); não há cancelamento em EM_ANDAMENTO. Iniciar e concluir cabem ao motorista. A publicação será tratada em paralelo, sem atrasar a entrega funcional.

## ÚLTIMA TAREFA EXECUTADA
Entrega da etapa B2 da Parte B e atualização desta documentação.

## PRÓXIMA TAREFA
Executar .\mvnw.cmd clean test e informar o resultado. Estando limpo, integrar as telas e ensaiar a demonstração.

## PROBLEMAS CONHECIDOS
- A cópia antiga de TruckServicesApplicationTests (pacote truck_services) e o TesteController continuam no projeto, a pedido, para preservar os testes. Remoção pendente de autorização.
- O Documento de Requisitos ainda cita React, Angular ou Vue e uma pasta frontend; precisa dizer HTML, CSS e JavaScript servidos pelo Spring Boot.
- Sem limite de tentativas de login; CNH vencida é aceita; o token vale até vencer (2 horas).
- Os testes de busca sem coordenadas assumem menos de 50 veículos ativos no banco (limite de resultados).
- Não há notificação automática de novas solicitações: a tela do motorista consulta GET /api/servicos/recebidas periodicamente.
- Publicação na internet pendente. O Swagger é público e deve ser desativado na publicação.
