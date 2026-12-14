const CHAVE_TOKEN = 'truckservices.token';
const CHAVE_USUARIO = 'truckservices.usuario';

export function salvarSessao(dadosLogin) {
  localStorage.setItem(CHAVE_TOKEN, dadosLogin.token);
  localStorage.setItem(CHAVE_USUARIO, JSON.stringify({
    id: dadosLogin.usuarioId,
    nome: dadosLogin.nome,
    papeis: dadosLogin.papeis || []
  }));
}

export function obterUsuarioSessao() {
  const bruto = localStorage.getItem(CHAVE_USUARIO);
  if (!bruto) return null;
  try {
    return JSON.parse(bruto);
  } catch {
    return null;
  }
}

export function temPapel(papel) {
  const usuario = obterUsuarioSessao();
  return Boolean(usuario && Array.isArray(usuario.papeis) && usuario.papeis.includes(papel));
}

export function exigirLogin() {
  const token = localStorage.getItem(CHAVE_TOKEN);
  if (!token) {
    window.location.href = '/login.html';
    return false;
  }
  return true;
}

export function sair() {
  localStorage.removeItem(CHAVE_TOKEN);
  localStorage.removeItem(CHAVE_USUARIO);
  window.location.href = '/login.html';
}

export async function chamarApi(url, { metodo = 'GET', corpo, publica = false } = {}) {
  const cabecalhos = { 'Accept': 'application/json' };
  if (corpo !== undefined) {
    cabecalhos['Content-Type'] = 'application/json';
  }

  const token = localStorage.getItem(CHAVE_TOKEN);
  if (token && !publica) {
    cabecalhos['Authorization'] = 'Bearer ' + token;
  }

  const resposta = await fetch(url, {
    method: metodo,
    headers: cabecalhos,
    body: corpo === undefined ? undefined : JSON.stringify(corpo),
  });

  if (resposta.status === 401 && !publica) {
    sair();
    return null;
  }

  if (resposta.status === 204) {
    return null;
  }

  const dados = await resposta.json().catch(() => null);
  if (!resposta.ok) {
    const mensagemPadrao =
      resposta.status === 403 ? 'Você não tem permissão para realizar esta ação.' :
      resposta.status === 404 ? 'Registro não encontrado.' :
      'Não foi possível concluir a operação.';

    const erro = new Error((dados && dados.detail) || mensagemPadrao);
    erro.status = resposta.status;
    erro.campos = (dados && dados.erros) || {};
    throw erro;
  }

  return dados;
}

/* Utilitários seguros de UI (sempre usando textContent contra XSS) */
export function criarEl(tag, classes = '', texto = '') {
  const el = document.createElement(tag);
  if (classes) el.className = classes;
  if (texto !== undefined && texto !== null && texto !== '') {
    el.textContent = texto;
  }
  return el;
}

export function mostrarAlerta(containerId, mensagem, tipo = 'erro') {
  const box = document.getElementById(containerId);
  if (!box) return;
  box.className = `alerta alerta-${tipo}`;
  box.textContent = mensagem;
  box.classList.remove('oculto');
}

export function limparAlerta(containerId) {
  const box = document.getElementById(containerId);
  if (!box) return;
  box.textContent = '';
  box.classList.add('oculto');
}

export function exibirErrosCampos(erros) {
  document.querySelectorAll('.erro-campo').forEach(el => { el.textContent = ''; });
  if (!erros) return;
  Object.entries(erros).forEach(([campo, msg]) => {
    const alvo = document.querySelector(`[data-erro="${campo}"]`);
    if (alvo) alvo.textContent = msg;
  });
}

export function formatarDataHora(iso) {
  if (!iso) return '-';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' });
}

export function formatarMoeda(valor) {
  if (valor === null || valor === undefined) return 'A combinar';
  return Number(valor).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}