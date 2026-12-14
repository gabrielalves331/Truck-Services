# Truck Services — API REST para as telas

Atualizado em 12/12/2026 (Módulo 2, Parte B). Veículos, busca e solicitações de transporte estão disponíveis.

## 1. Como as telas falam com a API

- As telas (HTML, CSS e JavaScript) ficam em `src/main/resources/static` e são servidas pelo próprio Spring Boot, em `http://localhost:8080`. Páginas e API têm a mesma origem, então **não há CORS**.
- Use sempre **URLs relativas**: `fetch('/api/veiculos')`. Nunca escreva endereço nem porta no código.
- Corpo e respostas em JSON, UTF-8. Datas simples: `2030-01-31`. Data e hora: ISO 8601, como `2026-12-20T09:00:00-03:00`.
- Rotas protegidas exigem o cabeçalho `Authorization: Bearer <token>`. O token vem do login e vale 2 horas.
- Tudo o que não começa com `/api` é público (páginas, CSS, JS e imagens). O que é privado fica sempre atrás de `/api`.
- A documentação interativa fica em `http://localhost:8080/swagger-ui.html`. Nela dá para testar cada rota: faça login, copie o token e use o botão **Authorize**.
- `http://localhost:8080/` abre o `static/index.html`. Os demais arquivos abrem pelo nome, como `/login.html`.

## 2. Ajudante de chamadas (exemplo de `static/js/api.js`)

Copie e adapte. Ele coloca o token, trata erros e volta ao login quando o token vence.

```js
const CHAVE_TOKEN = 'truckservices.token';

export function salvarToken(token) {
  localStorage.setItem(CHAVE_TOKEN, token);
}

export function sair() {
  localStorage.removeItem(CHAVE_TOKEN);
  window.location.href = '/login.html';
}

// publica = true em login e cadastro: nunca enviam token
export async function chamarApi(url, { metodo = 'GET', corpo, publica = false } = {}) {
  const cabecalhos = { 'Accept': 'application/json' };
  if (corpo !== undefined) cabecalhos['Content-Type'] = 'application/json';
  const token = localStorage.getItem(CHAVE_TOKEN);
  if (token && !publica) cabecalhos['Authorization'] = 'Bearer ' + token;

  const resposta = await fetch(url, {
    method: metodo,
    headers: cabecalhos,
    body: corpo === undefined ? undefined : JSON.stringify(corpo),
  });

  if (resposta.status === 401 && !publica) {
    sair();
    return null;
  }
  if (resposta.status === 204) return null;

  const dados = await resposta.json().catch(() => null);
  if (!resposta.ok) {
    const erro = new Error((dados && dados.detail) || 'Não foi possível concluir a operação.');
    erro.status = resposta.status;
    erro.campos = (dados && dados.erros) || {}; // mensagens por campo, no erro 400
    throw erro;
  }
  return dados;
}
```

Uso (em uma página com `<script type="module">`):

```js
import { chamarApi, salvarToken } from '/js/api.js';

const login = await chamarApi('/api/auth/login', {
  metodo: 'POST', publica: true, corpo: { email, senha },
});
salvarToken(login.token);

navigator.geolocation.getCurrentPosition(
  (posicao) => buscar(posicao.coords.latitude, posicao.coords.longitude),
  () => buscar(), // sem permissão: busca sem distância
);

function buscar(latitude, longitude) {
  const filtros = new URLSearchParams({ tipo: 'BAU' });
  if (latitude !== undefined) {
    filtros.set('latitude', latitude);
    filtros.set('longitude', longitude);
    filtros.set('raioKm', 30);
  }
  return chamarApi('/api/veiculos?' + filtros);
}
```

A localização do navegador só funciona em `localhost` ou em endereço `https`. Na publicação, use `https`.

## 3. Erros

Os erros trazem JSON neste formato (campo `erros` só no 400 de validação):

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Confira os campos informados.",
  "instance": "/api/veiculos",
  "erros": { "placa": "Placa inválida. Exemplos: ABC1D23 ou ABC-1234" }
}
```

| Status | Quando acontece |
| --- | --- |
| 400 | Campo inválido ou ausente, parâmetro inválido, regra não atendida |
| 401 | Sem token, token inválido ou vencido, ou e-mail e senha errados no login |
| 403 | Logado, mas sem o papel necessário ou o recurso é de outra pessoa |
| 404 | Recurso inexistente ou que o usuário não pode ver |
| 409 | Conflito: dado já existente (placa, e-mail, CPF) ou limite atingido |

Os 401 e 403 gerados pela segurança, por falta de token ou de papel, vêm **sem corpo JSON**. Use apenas o status.

## 4. Cadastro, login e perfil

### POST /api/auth/cadastro

Acesso: público. Cria a conta. Sem cabeçalho `Authorization`.

```json
{
  "nome": "Maria Teste",
  "cpf": "123.456.789-01",
  "email": "maria@exemplo.com",
  "telefone": "71 90000-0000",
  "senha": "uma-senha-boa",
  "dataNascimento": "1990-05-20",
  "papeis": ["MOTORISTA"],
  "motorista": {
    "cnhNumero": "12345678901",
    "cnhCategoria": "C",
    "cnhValidade": "2030-01-31",
    "cidade": "Simões Filho",
    "estado": "BA"
  }
}
```

- `cpf`: 11 números, com ou sem pontuação. `senha`: de 8 a 72 caracteres. `dataNascimento` é opcional.
- `papeis`: `DEMANDANTE` (quem contrata), `MOTORISTA` ou os dois. `AJUDANTE` é aceito, mas ainda sem funções.
- `motorista` é obrigatório para quem escolhe `MOTORISTA`; quem é só demandante não envia esse bloco. Aceita também `bio`, `disponivel`, `latitude` e `longitude`.
- `cnhCategoria`: A, B, C, D, E, AB, AC, AD ou AE. `estado`: sigla com 2 letras.
- Resposta 201: o perfil (formato de `GET /api/usuarios/me`).
- Erros: 400 (campos), 409 (e-mail ou CPF já em uso).

### POST /api/auth/login

Acesso: público.

```json
{ "email": "maria@exemplo.com", "senha": "uma-senha-boa" }
```

Resposta 200:

```json
{
  "token": "eyJhbGciOi...",
  "tipo": "Bearer",
  "expiraEmSegundos": 7200,
  "usuarioId": 7,
  "nome": "Maria Teste",
  "papeis": ["MOTORISTA"]
}
```

O e-mail não diferencia maiúsculas. Erro: 401 com a mesma mensagem para e-mail desconhecido e senha errada.

### GET /api/usuarios/me

Acesso: qualquer usuário logado. Devolve o próprio perfil. O CPF vem mascarado, e `motorista` só vem para motoristas.

```json
{
  "id": 7,
  "nome": "Maria Teste",
  "cpf": "***.***.***-01",
  "email": "maria@exemplo.com",
  "telefone": "71 90000-0000",
  "dataNascimento": "1990-05-20",
  "fotoUrl": null,
  "papeis": ["MOTORISTA"],
  "criadoEm": "2026-12-11T10:15:30.123456-03:00",
  "motorista": {
    "cnhNumero": "12345678901",
    "cnhCategoria": "C",
    "cnhValidade": "2030-01-31",
    "cidade": "Simões Filho",
    "estado": "BA",
    "bio": null,
    "disponivel": true,
    "latitude": null,
    "longitude": null
  }
}
```

### PUT /api/usuarios/me

Acesso: qualquer usuário logado. **Substitui** os quatro campos: envie todos. `fotoUrl` vazio apaga a foto; se preenchido, deve começar com `http://` ou `https://`.

```json
{ "nome": "Maria Souza", "telefone": "71 91111-1111", "dataNascimento": "1990-05-20", "fotoUrl": "" }
```

Resposta 200: o perfil atualizado. E-mail e CPF não mudam por aqui.

### PUT /api/usuarios/me/motorista

Acesso: papel `MOTORISTA`. Atualiza os dados de motorista: `cnhNumero`, `cnhCategoria`, `cnhValidade`, `cidade` e `estado` (obrigatórios), mais `bio`, `disponivel`, `latitude` e `longitude` (opcionais). Sem `latitude` e `longitude`, a localização anterior é mantida; com uma sem a outra, 400. Sem `disponivel`, o valor atual é mantido. O motorista com `disponivel: false` não aparece nas buscas.

```json
{
  "cnhNumero": "12345678901", "cnhCategoria": "C", "cnhValidade": "2030-01-31",
  "cidade": "Salvador", "estado": "BA", "bio": "Mudanças e entregas.",
  "disponivel": true, "latitude": -12.9714, "longitude": -38.5014
}
```

Resposta 200: o perfil atualizado. Erros: 400, 403 (sem o papel de motorista).

## 5. Veículos

Placas: formato antigo ou Mercosul, como `ABC1D23` ou `ABC-1234`. O servidor grava em maiúsculas e sem hífen. Os tipos são sempre em maiúsculas: `BAU`, `CARROCERIA`, `CACAMBA` e `PICKUP`.

Só o dono altera um veículo. Quem não é o dono recebe 403, e um ID que não existe recebe 404.

### POST /api/veiculos

Acesso: papel `MOTORISTA`. O dono é o usuário do token.

```json
{
  "placa": "ABC-1D23",
  "tipo": "BAU",
  "marca": "Mercedes-Benz",
  "modelo": "Accelo 1016",
  "ano": 2019,
  "capacidadeKg": 5000,
  "capacidadeM3": 24,
  "descricao": "Baú fechado, ideal para mudanças."
}
```

- Obrigatórios: `placa`, `tipo`, `marca`, `modelo` e `capacidadeKg` (maior que zero). Opcionais: `ano` (1950 a 2100), `capacidadeM3` e `descricao` (até 1000 caracteres).
- Resposta 201: os detalhes do veículo (formato de `GET /api/veiculos/{id}`).
- Erros: 400 (campos), 403 (sem o papel de motorista), 409 (placa já existente, mesmo de veículo inativo).

### GET /api/veiculos/meus

Acesso: papel `MOTORISTA`. Lista os próprios veículos, ativos e inativos, do mais novo para o mais antigo. Cada item tem o formato do item de busca, mas sem `distanciaKm` e `motorista`.

### GET /api/veiculos/{id}

Acesso: qualquer usuário logado. Veículo inativo só aparece para o dono; para os demais, 404.

```json
{
  "id": 12,
  "placa": "ABC1D23",
  "tipo": "BAU",
  "marca": "Mercedes-Benz",
  "modelo": "Accelo 1016",
  "ano": 2019,
  "capacidadeKg": 5000.00,
  "capacidadeM3": 24.00,
  "descricao": "Baú fechado, ideal para mudanças.",
  "ativo": true,
  "criadoEm": "2026-12-11T10:15:30.123456-03:00",
  "fotos": [
    { "id": 3, "url": "https://exemplo.com/fotos/bau.jpg", "principal": true }
  ],
  "motorista": {
    "id": 7,
    "nome": "Carlos Mendes",
    "fotoUrl": null,
    "cidade": "Salvador",
    "estado": "BA",
    "bio": "Mais de 10 anos de estrada.",
    "disponivel": true
  }
}
```

O motorista aparece só com dados públicos: nunca CPF, CNH, e-mail nem telefone.

### PUT /api/veiculos/{id}

Acesso: dono (papel `MOTORISTA`). **Substitui** todos os campos, com o mesmo corpo do cadastro. Manter a própria placa é permitido. Resposta 200: os detalhes do veículo. Erros: 400, 403, 404, 409 (placa de outro veículo).

### PATCH /api/veiculos/{id}/ativo

Acesso: dono (papel `MOTORISTA`). Ativa ou desativa. Veículo inativo some da busca e dos detalhes de outros usuários.

```json
{ "ativo": false }
```

Resposta 200: os detalhes do veículo. Erros: 400 (campo ausente), 403, 404.

### POST /api/veiculos/{id}/fotos

Acesso: dono (papel `MOTORISTA`). A foto é informada por **endereço (URL)**; não há envio de arquivo.

```json
{ "url": "https://exemplo.com/fotos/bau.jpg", "principal": true }
```

- `url`: obrigatória, começa com `http://` ou `https://`, até 255 caracteres. `principal` é opcional.
- A primeira foto do veículo é sempre a principal. Marcar outra como principal tira a marca da anterior.
- Máximo de 10 fotos por veículo (409 na 11ª).
- Resposta 201: `{ "id": 3, "url": "https://exemplo.com/fotos/bau.jpg", "principal": true }`.

### GET /api/veiculos/{id}/fotos

Acesso: qualquer usuário logado (404 se o veículo está inativo e não é seu). Lista as fotos, a principal primeiro: `[ { "id": 3, "url": "...", "principal": true }, ... ]`.

### DELETE /api/veiculos/{id}/fotos/{fotoId}

Acesso: dono (papel `MOTORISTA`). Resposta 204, sem corpo. Se a foto removida era a principal, a primeira que sobrar assume o lugar. Erros: 403, 404.

### GET /api/veiculos (busca)

Acesso: qualquer usuário logado. Todos os parâmetros são opcionais e combinam entre si.

| Parâmetro | Exemplo | O que faz |
| --- | --- | --- |
| `tipo` | `tipo=BAU&tipo=PICKUP` | Tipos desejados. Repita o parâmetro para mais de um. Sem ele, todos |
| `capacidadeMin` | `capacidadeMin=1000` | Capacidade mínima em kg |
| `latitude` e `longitude` | `-12.9714` e `-38.5014` | Posição de quem busca. Sempre juntas. Ativa a ordem por distância |
| `raioKm` | `raioKm=30` | Raio em km, de 1 a 200 (padrão 20). Só vale com coordenadas |

Regras:

- Só aparecem veículos **ativos** de motoristas ativos e **disponíveis**. Os veículos do próprio usuário não aparecem.
- Com coordenadas, vem do mais perto para o mais longe, com `distanciaKm`. Sem coordenadas, `distanciaKm` vem `null`.
- No máximo 50 resultados. Sem resultados, a resposta é `[]` com status 200: mostre uma mensagem e sugira ampliar o raio.
- Erros 400: só latitude ou só longitude, coordenadas fora do intervalo, `raioKm` fora de 1 a 200, `capacidadeMin` negativa ou `tipo` desconhecido.

Resposta 200:

```json
[
  {
    "id": 12,
    "placa": "ABC1D23",
    "tipo": "BAU",
    "marca": "Mercedes-Benz",
    "modelo": "Accelo 1016",
    "ano": 2019,
    "capacidadeKg": 5000.00,
    "capacidadeM3": 24.00,
    "ativo": true,
    "fotoPrincipalUrl": "https://exemplo.com/fotos/bau.jpg",
    "distanciaKm": 3.4,
    "motorista": {
      "id": 7,
      "nome": "Carlos Mendes",
      "fotoUrl": null,
      "cidade": "Salvador",
      "estado": "BA",
      "bio": "Mais de 10 anos de estrada.",
      "disponivel": true
    }
  }
]
```

## 6. Solicitações de transporte

O fluxo da demonstração: o demandante solicita, o motorista recebe, aceita, inicia e conclui.

### O que a resposta de um serviço traz

Todas as rotas de serviço devolvem este formato (as listas devolvem um array dele). Ninguém recebe CPF, e-mail nem telefone da outra parte.

```json
{
  "id": 21,
  "status": "SOLICITADO",
  "tipoCarga": "Mudança residencial",
  "descricaoCarga": "Apartamento de 2 quartos",
  "pesoKg": 1800.00,
  "volumeM3": 9.00,
  "origem": { "endereco": "Rua A, 10, Salvador", "latitude": -12.9714, "longitude": -38.5014 },
  "destino": { "endereco": "Rua B, 20, Camaçari", "latitude": -12.6975, "longitude": -38.3247 },
  "dataAgendada": "2026-12-20T09:00:00-03:00",
  "precisaAjudante": true,
  "valorAcordado": 650.00,
  "criadoEm": "2026-12-12T10:15:30.123456-03:00",
  "atualizadoEm": "2026-12-12T10:15:30.123456-03:00",
  "demandante": { "id": 5, "nome": "Ana Souza", "fotoUrl": null },
  "motorista": { "id": 7, "nome": "Carlos Mendes", "fotoUrl": null },
  "veiculo": { "id": 12, "placa": "ABC1D23", "tipo": "BAU", "marca": "Mercedes-Benz", "modelo": "Accelo 1016" },
  "meuPapel": "DEMANDANTE",
  "acoesPermitidas": ["CANCELADO"]
}
```

- `meuPapel`: `DEMANDANTE` ou `MOTORISTA`, conforme quem está consultando.
- `acoesPermitidas`: os status que **quem está logado** pode escolher agora. Use esta lista para mostrar os botões, sem repetir as regras na tela. Uma lista vazia significa que o usuário não tem nada a fazer.
- `valorAcordado` é o valor proposto pelo demandante.

### Status e quem muda cada um

| De | Para | Quem pode |
| --- | --- | --- |
| `SOLICITADO` | `ACEITO` ou `RECUSADO` | Motorista do serviço |
| `SOLICITADO` | `CANCELADO` | Demandante (o motorista deve recusar) |
| `ACEITO` | `EM_ANDAMENTO` | Motorista |
| `ACEITO` | `CANCELADO` | Demandante ou motorista |
| `EM_ANDAMENTO` | `CONCLUIDO` | Motorista |

`RECUSADO`, `CANCELADO` e `CONCLUIDO` são finais. Em andamento, ninguém cancela. Sugestão de rótulos: `ACEITO` = Aceitar, `RECUSADO` = Recusar, `EM_ANDAMENTO` = Iniciar, `CONCLUIDO` = Concluir, `CANCELADO` = Cancelar.

### POST /api/servicos

Acesso: papel `DEMANDANTE`. O demandante é o usuário do token, e o motorista é sempre o dono do veículo escolhido.

```json
{
  "veiculoId": 12,
  "tipoCarga": "Mudança residencial",
  "descricaoCarga": "Apartamento de 2 quartos",
  "pesoKg": 1800,
  "volumeM3": 9,
  "origemEndereco": "Rua A, 10, Salvador",
  "origemLatitude": -12.9714,
  "origemLongitude": -38.5014,
  "destinoEndereco": "Rua B, 20, Camaçari",
  "destinoLatitude": -12.6975,
  "destinoLongitude": -38.3247,
  "dataAgendada": "2026-12-20T09:00:00-03:00",
  "precisaAjudante": true,
  "valorAcordado": 650.00
}
```

- Obrigatórios: `veiculoId`, `tipoCarga` (até 60 caracteres), `origemEndereco`, `destinoEndereco` (até 255) e `dataAgendada`, que deve estar no futuro.
- Opcionais: `descricaoCarga` (até 1000), `pesoKg` (maior que zero), `volumeM3`, `precisaAjudante` (padrão `false`), `valorAcordado` (não negativo) e as coordenadas de origem e de destino, sempre latitude e longitude juntas.
- Resposta 201: o serviço, com status `SOLICITADO`.
- Erros: 400 (campos inválidos, coordenadas incompletas, carga acima da capacidade do veículo, veículo do próprio demandante), 403 (sem o papel de demandante), 404 (veículo inexistente), 409 (veículo inativo ou motorista indisponível).

### GET /api/servicos

Acesso: qualquer usuário logado. Lista os serviços em que o usuário é demandante ou motorista, do mais novo para o mais antigo. Serve também de histórico.

| Parâmetro | Exemplo | O que faz |
| --- | --- | --- |
| `status` | `status=CONCLUIDO` | Só os serviços neste status |
| `como` | `como=MOTORISTA` | `DEMANDANTE`: os pedidos que fiz. `MOTORISTA`: os serviços dos meus veículos |

Resposta 200: um array de serviços (`[]` quando não há). Erro 400 para `status` ou `como` desconhecidos.

### GET /api/servicos/recebidas

Acesso: papel `MOTORISTA`. Lista **somente as solicitações pendentes** (`SOLICITADO`) dos veículos do motorista logado, da mais antiga para a mais nova. Nunca mostra solicitações de outros motoristas. Ao aceitar, recusar ou cancelar, a solicitação sai desta lista.

Resposta 200: um array de serviços. Não há notificação automática: para a demonstração, a tela do motorista pode consultar esta rota a cada 15 ou 30 segundos.

### GET /api/servicos/{id}

Acesso: o demandante ou o motorista do serviço. Quem não participa recebe 404, como se o serviço não existisse. Resposta 200: o serviço.

### PATCH /api/servicos/{id}/status

Acesso: o demandante ou o motorista do serviço, conforme a tabela de status.

```json
{ "status": "ACEITO" }
```

Resposta 200: o serviço com o novo status e as novas `acoesPermitidas`.

| Situação | Resposta |
| --- | --- |
| Quem não participa do serviço | 404 |
| Participante sem permissão para a mudança (por exemplo, o demandante tentando aceitar, ou o motorista cancelando uma solicitação pendente) | 403 |
| Mudança fora do fluxo, estado final ou o mesmo status de agora (por exemplo, cancelar em andamento) | 409 |
| Outra pessoa mudou o status antes | 409, com a mensagem "alterado por outra pessoa": recarregue o serviço |
| `status` ausente ou desconhecido | 400 |

Exemplo com `fetch`:

```js
const atualizado = await chamarApi('/api/servicos/21/status', {
  metodo: 'PATCH',
  corpo: { status: 'ACEITO' },
});
// atualizado.status === 'ACEITO'; atualizado.acoesPermitidas tem os próximos botões
```

### Roteiro de demonstração

1. Cadastrar um motorista (com CNH, cidade, estado e coordenadas) e um demandante.
2. O motorista cadastra um veículo e uma foto.
3. O demandante busca veículos por `GET /api/veiculos` (com latitude, longitude e raio) e escolhe um.
4. O demandante solicita o transporte em `POST /api/servicos`.
5. O motorista vê a solicitação em `GET /api/servicos/recebidas`.
6. O motorista muda o status para `ACEITO`, depois `EM_ANDAMENTO` e por fim `CONCLUIDO`, em `PATCH /api/servicos/{id}/status`.
7. Os dois veem o serviço concluído em `GET /api/servicos?status=CONCLUIDO`.

## 7. Cuidados nas telas

1. Use URLs relativas, como `/api/auth/login`.
2. Use links com `.html` e caminhos a partir da raiz, como `/js/api.js` e `/css/estilo.css`.
3. **Não envie o cabeçalho `Authorization` em `/api/auth/login` e `/api/auth/cadastro`.** Qualquer requisição com token vencido recebe 401, até em rota pública. O ajudante acima já cuida disso.
4. Ao receber 401, apague o token e volte ao login.
5. Mostre dados vindos da API com `textContent`, **nunca** com `innerHTML`. Nomes, descrições e endereços são digitados por outros usuários e permitiriam injetar script que roubaria o token.
6. Salve HTML, CSS e JS em UTF-8 e inclua `<meta charset="UTF-8">`.
7. Mantenha várias páginas `.html`. Rotas no navegador (pushState) exigiriam uma regra extra no servidor.
8. Edite os arquivos em `src/main/resources/static`. Com o build automático do Eclipse, a cópia vai para `target/classes`, e basta recarregar a página com Ctrl+F5.
9. Não guarde o token em arquivos do projeto nem o envie ao Git.
