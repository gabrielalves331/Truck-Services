# TRUCK SERVICES — MANUAL DO PROJETO

## 1. IDENTIDADE

Nome: Truck Services

Objetivo: conectar pessoas e empresas que precisam transportar cargas a profissionais que oferecem serviços de transporte, carregamento e descarregamento.

Proposta de valor: conectar quem precisa transportar com quem pode transportar.

Público: clientes, motoristas e ajudantes.

Premissa de usabilidade: se meu pai consegue usar, todo mundo consegue.

## 2. TECNOLOGIAS

- Java 21
- Spring Boot 3.5.x
- Maven
- PostgreSQL
- PostGIS
- Spring Data JPA
- Hibernate
- Spring Security
- JWT

IDE: Eclipse.

Banco de dados: truck_services.

## 3. REGRAS IMPORTANTES

- O banco PostgreSQL já existe e está configurado.
- A conexão com o banco já foi testada.
- Utilizar ddl-auto=validate.
- Nunca utilizar create, create-drop ou update.
- Não modificar tabelas ou dados sem autorização.
- Não expor senhas, tokens ou credenciais.
- Preservar implementações que já funcionam.
- Respeitar os tipos e relacionamentos existentes no banco.

## 4. ARQUITETURA

Organização por camadas:

- model: entidades.
- repository: persistência e consultas.
- service: regras de negócio.
- dto: transferência de dados.
- controller: endpoints HTTP.
- config: configurações.
- security: autenticação e autorização.
- exception: tratamento de erros.

## 5. ORDEM DE DESENVOLVIMENTO

1. Preparação e configuração.
2. Todos os Models.
3. Todos os Repositories.
4. DTOs e Services por módulo.
5. Controllers por módulo.
6. Autenticação e segurança.
7. Testes e integração.
8. Frontend e telas.

O desenvolvimento poderá ser adaptado por módulos após a conclusão dos Models e Repositories, mantendo a organização em camadas.

## 6. ESCOPO DO MVP

Prioridades:

- Cadastro de usuários.
- Login e autenticação.
- Perfis de usuário.
- Cadastro de veículos.
- Busca por profissionais e veículos.
- Solicitação de transporte.
- Aceitação e recusa de solicitações.
- Acompanhamento do serviço.
- Histórico.

Funcionalidades secundárias poderão ser adiadas conforme o prazo.

## 7. REGRAS DE DESENVOLVIMENTO

- Analisar antes de implementar.
- Não duplicar classes.
- Não inventar tabelas ou colunas.
- Entregar arquivos completos.
- Informar caminhos dos arquivos.
- Explicar decisões técnicas.
- Compilar e testar cada etapa.
- Não avançar com erros pendentes sem apresentar o diagnóstico.
- Solicitar autorização antes de alterações estruturais no banco.

## 8. CONTROLE DE CONTINUIDADE

Ao finalizar cada etapa, atualizar este manual ou o documento de acompanhamento com:

- Funcionalidades concluídas.
- Classes criadas.
- Arquivos modificados.
- Dependências adicionadas.
- Testes realizados.
- Erros conhecidos.
- Pendências.
- Próxima tarefa.

## 9. ESTADO ATUAL DO PROJETO

Data de referência: 09/12/2026.

Backend em estágio inicial.

Já existem:
- Entidade Papel.
- PapelRepository.
- TesteController.
- TruckServicesApplication.
- Configurações do Spring Boot.
- Conexão com PostgreSQL.

Existe um diagnóstico técnico produzido em 09/12/2026, que deverá ser consultado antes de novas implementações.

## 10. INSTRUÇÃO PRINCIPAL

Este documento é a referência permanente das decisões do projeto.

Antes de implementar qualquer funcionalidade, consulte também o inventário atualizado, o esquema SQL e os requisitos disponíveis.

Não considere este arquivo substituto da análise do código atual.

O objetivo é construir um sistema funcional, seguro, organizado e preparado para evolução.