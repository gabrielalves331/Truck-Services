import {
  chamarApi,
  salvarSessao,
  obterUsuarioSessao,
  temPapel,
  exigirLogin,
  sair,
  criarEl,
  mostrarAlerta,
  limparAlerta,
  exibirErrosCampos,
  formatarDataHora,
  formatarMoeda
} from '/js/api.js';

const MAPA_STATUS = {
  SOLICITADO: { texto: 'Solicitado', classe: 'badge-amarelo' },
  ACEITO: { texto: 'Aceito', classe: 'badge-azul' },
  EM_ANDAMENTO: { texto: 'Em andamento', classe: 'badge-azul' },
  CONCLUIDO: { texto: 'Concluído', classe: 'badge-verde' },
  RECUSADO: { texto: 'Recusado', classe: 'badge-vermelho' },
  CANCELADO: { texto: 'Cancelado', classe: 'badge-cinza' }
};

const ROTULOS_ACOES = {
  ACEITO: { texto: 'Aceitar', classe: 'btn-sucesso' },
  RECUSADO: { texto: 'Recusar', classe: 'btn-perigo' },
  EM_ANDAMENTO: { texto: 'Iniciar Transporte', classe: 'btn-primario' },
  CONCLUIDO: { texto: 'Concluir Transporte', classe: 'btn-sucesso' },
  CANCELADO: { texto: 'Cancelar', classe: 'btn-aviso' }
};

const NOMES_TIPO_VEICULO = {
  BAU: 'Baú',
  CARROCERIA: 'Carroceria',
  CACAMBA: 'Caçamba',
  PICKUP: 'Pickup'
};

document.addEventListener('DOMContentLoaded', () => {
  const pagina = document.body.dataset.pagina;

  if (pagina === 'login') {
    iniciarLogin();
    return;
  }
  if (pagina === 'cadastro') {
    iniciarCadastro();
    return;
  }

  // Todas as demais páginas exigem autenticação
  if (!exigirLogin()) return;
  montarNavbar(pagina);

  switch (pagina) {
    case 'inicio':
      iniciarInicio();
      break;
    case 'perfil':
      iniciarPerfil();
      break;
    case 'veiculos':
      iniciarVeiculos();
      break;
    case 'solicitar':
      iniciarSolicitar();
      break;
    case 'servicos':
      iniciarServicos();
      break;
  }
});

function montarNavbar(paginaAtiva) {
  const nav = document.getElementById('menu-principal');
  if (!nav) return;

  const usuario = obterUsuarioSessao();
  const ehMotorista = temPapel('MOTORISTA');

  const itens = [
    { href: '/index.html', texto: 'Início', id: 'inicio' },
    { href: '/servicos.html', texto: 'Meus Serviços', id: 'servicos' }
  ];

  if (ehMotorista) {
    itens.push({ href: '/veiculos.html', texto: 'Meus Veículos', id: 'veiculos' });
  }
  itens.push({ href: '/perfil.html', texto: 'Meu Perfil', id: 'perfil' });

  nav.textContent = '';
  itens.forEach(item => {
    const li = criarEl('li');
    const a = criarEl('a', item.id === paginaAtiva ? 'ativo' : '', item.texto);
    a.href = item.href;
    li.appendChild(a);
    nav.appendChild(li);
  });

  if (usuario && usuario.nome) {
    const liNome = criarEl('li');
    const span = criarEl('span', '', `Olá, ${usuario.nome.split(' ')[0]}`);
    span.style.opacity = '0.9';
    span.style.fontSize = '0.9rem';
    liNome.appendChild(span);
    nav.appendChild(liNome);
  }

  const liSair = criarEl('li');
  const btnSair = criarEl('button', '', 'Sair');
  btnSair.type = 'button';
  btnSair.addEventListener('click', sair);
  liSair.appendChild(btnSair);
  nav.appendChild(liSair);
}

/* ==================== LOGIN ==================== */
function iniciarLogin() {
  const form = document.getElementById('form-login');
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    limparAlerta('alerta-login');
    exibirErrosCampos({});

    const email = document.getElementById('email').value.trim();
    const senha = document.getElementById('senha').value;

    try {
      const dados = await chamarApi('/api/auth/login', {
        metodo: 'POST',
        publica: true,
        corpo: { email, senha }
      });
      salvarSessao(dados);
      window.location.href = '/index.html';
    } catch (err) {
      mostrarAlerta('alerta-login', err.message || 'E-mail ou senha inválidos.');
    }
  });
}

/* ==================== CADASTRO ==================== */
function iniciarCadastro() {
  const chkMotorista = document.getElementById('papel-motorista');
  const blocoMotorista = document.getElementById('bloco-motorista');
  const btnGps = document.getElementById('btn-gps-cadastro');

  chkMotorista.addEventListener('change', () => {
    blocoMotorista.classList.toggle('oculto', !chkMotorista.checked);
  });

  if (btnGps) {
    btnGps.addEventListener('click', () => {
      obterLocalizacaoBrowser((lat, lon) => {
        document.getElementById('latitude').value = lat.toFixed(6);
        document.getElementById('longitude').value = lon.toFixed(6);
      }, 'alerta-cadastro');
    });
  }

  const form = document.getElementById('form-cadastro');
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    limparAlerta('alerta-cadastro');
    exibirErrosCampos({});

    const papeis = [];
    if (document.getElementById('papel-demandante').checked) papeis.push('DEMANDANTE');
    if (chkMotorista.checked) papeis.push('MOTORISTA');

    if (papeis.length === 0) {
      mostrarAlerta('alerta-cadastro', 'Selecione pelo menos um perfil: Demandante ou Motorista.');
      return;
    }

    const corpo = {
      nome: document.getElementById('nome').value.trim(),
      cpf: document.getElementById('cpf').value.trim(),
      email: document.getElementById('email').value.trim(),
      telefone: document.getElementById('telefone').value.trim(),
      senha: document.getElementById('senha').value,
      dataNascimento: document.getElementById('dataNascimento').value || null,
      papeis
    };

    if (chkMotorista.checked) {
      const lat = document.getElementById('latitude').value;
      const lon = document.getElementById('longitude').value;
      corpo.motorista = {
        cnhNumero: document.getElementById('cnhNumero').value.trim(),
        cnhCategoria: document.getElementById('cnhCategoria').value,
        cnhValidade: document.getElementById('cnhValidade').value,
        cidade: document.getElementById('cidade').value.trim(),
        estado: document.getElementById('estado').value.trim().toUpperCase(),
        bio: document.getElementById('bio').value.trim() || null,
        disponivel: true,
        latitude: lat ? Number(lat) : null,
        longitude: lon ? Number(lon) : null
      };
    }

    try {
      await chamarApi('/api/auth/cadastro', {
        metodo: 'POST',
        publica: true,
        corpo
      });
      // Login automático após cadastro
      const login = await chamarApi('/api/auth/login', {
        metodo: 'POST',
        publica: true,
        corpo: { email: corpo.email, senha: corpo.senha }
      });
      salvarSessao(login);
      window.location.href = '/index.html';
    } catch (err) {
      exibirErrosCampos(err.campos);
      mostrarAlerta('alerta-cadastro', err.message);
    }
  });
}

/* ==================== INÍCIO (BUSCA + RECEBIDAS) ==================== */
function iniciarInicio() {
  const ehDemandante = temPapel('DEMANDANTE');
  const ehMotorista = temPapel('MOTORISTA');

  if (ehMotorista) {
    document.getElementById('secao-motorista-inicio').classList.remove('oculto');
    carregarSolicitacoesRecebidas();
    // Atualização automática a cada 20s conforme recomendado no API.md
    setInterval(carregarSolicitacoesRecebidas, 20000);
  }

  if (ehDemandante) {
    document.getElementById('secao-busca-veiculos').classList.remove('oculto');
    configurarBuscaVeiculos();
  }
}

async function carregarSolicitacoesRecebidas() {
  const listaEl = document.getElementById('lista-recebidas');
  try {
    const servicos = await chamarApi('/api/servicos/recebidas');
    listaEl.textContent = '';

    if (!servicos || servicos.length === 0) {
      listaEl.appendChild(criarEl('p', 'meta-info', 'Nenhuma solicitação pendente no momento.'));
      return;
    }

    servicos.forEach(s => {
      listaEl.appendChild(renderizarCardServico(s, () => carregarSolicitacoesRecebidas()));
    });
  } catch (err) {
    mostrarAlerta('alerta-inicio', err.message);
  }
}

function configurarBuscaVeiculos() {
  let coordsAtuais = null;
  const statusGps = document.getElementById('status-gps-busca');

  const executarBusca = async () => {
    limparAlerta('alerta-inicio');
    const params = new URLSearchParams();

    document.querySelectorAll('input[name="filtro-tipo"]:checked').forEach(chk => {
      params.append('tipo', chk.value);
    });

    const cap = document.getElementById('filtro-capacidade').value;
    if (cap) params.set('capacidadeMin', cap);

    const raio = document.getElementById('filtro-raio').value;
    if (coordsAtuais) {
      params.set('latitude', coordsAtuais.lat);
      params.set('longitude', coordsAtuais.lon);
      if (raio) params.set('raioKm', raio);
    }

    try {
      const veiculos = await chamarApi('/api/veiculos?' + params.toString());
      renderizarResultadosVeiculos(veiculos, Boolean(coordsAtuais));
    } catch (err) {
      mostrarAlerta('alerta-inicio', err.message);
    }
  };

  document.getElementById('btn-usar-gps').addEventListener('click', () => {
    obterLocalizacaoBrowser((lat, lon) => {
      coordsAtuais = { lat, lon };
      statusGps.textContent = `Localização ativa (${lat.toFixed(4)}, ${lon.toFixed(4)})`;
      executarBusca();
    }, 'alerta-inicio');
  });

  document.getElementById('form-busca').addEventListener('submit', (e) => {
    e.preventDefault();
    executarBusca();
  });

  // Tenta geolocalização inicial silenciosa; se negada, busca sem coordenadas
  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        coordsAtuais = { lat: pos.coords.latitude, lon: pos.coords.longitude };
        statusGps.textContent = 'Ordenando por proximidade da sua localização atual.';
        executarBusca();
      },
      () => {
        statusGps.textContent = 'Localização não ativada (mostrando todos os veículos disponíveis).';
        executarBusca();
      },
      { timeout: 5000 }
    );
  } else {
    executarBusca();
  }
}

function renderizarResultadosVeiculos(veiculos, comCoordenadas) {
  const container = document.getElementById('resultados-veiculos');
  container.textContent = '';

  if (!veiculos || veiculos.length === 0) {
    const aviso = criarEl('div', 'alerta alerta-info');
    aviso.textContent = comCoordenadas
      ? 'Nenhum veículo encontrado nesse raio. Tente aumentar o raio de busca (km) ou reduzir os filtros.'
      : 'Nenhum veículo disponível com os filtros informados.';
    container.appendChild(aviso);
    return;
  }

  veiculos.forEach(v => {
    const card = criarEl('article', 'veiculo-card');

    if (v.fotoPrincipalUrl) {
      const img = document.createElement('img');
      img.className = 'veiculo-foto';
      img.src = v.fotoPrincipalUrl;
      img.alt = `${v.marca} ${v.modelo}`;
      card.appendChild(img);
    } else {
      const placeholder = criarEl('div', 'veiculo-foto', 'Sem foto cadastrada');
      placeholder.style.display = 'flex';
      placeholder.style.alignItems = 'center';
      placeholder.style.justifyContent = 'center';
      placeholder.style.color = '#6b7280';
      card.appendChild(placeholder);
    }

    const corpo = criarEl('div', 'veiculo-corpo');
    const topo = criarEl('div');

    const badge = criarEl('span', 'badge badge-azul', NOMES_TIPO_VEICULO[v.tipo] || v.tipo);
    topo.appendChild(badge);

    if (v.distanciaKm !== null && v.distanciaKm !== undefined) {
      const dist = criarEl('span', 'badge badge-verde', `${Number(v.distanciaKm).toFixed(1)} km`);
      dist.style.marginLeft = '0.4rem';
      topo.appendChild(dist);
    }

    const titulo = criarEl('h3', '', `${v.marca} ${v.modelo} (${v.ano || 'S/A'})`);
    titulo.style.marginTop = '0.5rem';
    titulo.style.marginBottom = '0.25rem';
    topo.appendChild(titulo);

    const capTexto = `${v.capacidadeKg} kg` + (v.capacidadeM3 ? ` • ${v.capacidadeM3} m³` : '');
    topo.appendChild(criarEl('p', 'meta-info', `Capacidade: ${capTexto} • Placa: ${v.placa}`));

    if (v.motorista) {
      topo.appendChild(criarEl('p', 'meta-info',
        `Motorista: ${v.motorista.nome} (${v.motorista.cidade}/${v.motorista.estado})`));
    }

    corpo.appendChild(topo);

    const acoes = criarEl('div', 'acoes-linha');
    const linkSolicitar = criarEl('a', 'btn btn-primario btn-pequeno', 'Solicitar Transporte');
    linkSolicitar.href = `/solicitar.html?veiculoId=${v.id}`;
    acoes.appendChild(linkSolicitar);
    corpo.appendChild(acoes);

    card.appendChild(corpo);
    container.appendChild(card);
  });
}

/* ==================== SOLICITAR TRANSPORTE ==================== */
async function iniciarSolicitar() {
  const params = new URLSearchParams(window.location.search);
  const veiculoId = params.get('veiculoId');

  if (!veiculoId) {
    mostrarAlerta('alerta-solicitar', 'Veículo não informado. Volte à busca e escolha um veículo.');
    return;
  }

  try {
    const v = await chamarApi(`/api/veiculos/${encodeURIComponent(veiculoId)}`);
    const resumo = document.getElementById('resumo-veiculo-escolhido');
    resumo.textContent = '';
    resumo.appendChild(criarEl('h2', '', `${v.marca} ${v.modelo} (${NOMES_TIPO_VEICULO[v.tipo] || v.tipo})`));
    resumo.appendChild(criarEl('p', 'meta-info',
      `Capacidade máxima: ${v.capacidadeKg} kg` + (v.capacidadeM3 ? ` / ${v.capacidadeM3} m³` : '')));
    if (v.motorista) {
      resumo.appendChild(criarEl('p', 'meta-info',
        `Motorista: ${v.motorista.nome} — ${v.motorista.cidade}/${v.motorista.estado}`));
    }
    if (v.descricao) {
      resumo.appendChild(criarEl('p', '', v.descricao));
    }
  } catch (err) {
    mostrarAlerta('alerta-solicitar', err.message);
    return;
  }

  document.getElementById('btn-gps-origem').addEventListener('click', () => {
    obterLocalizacaoBrowser((lat, lon) => {
      document.getElementById('origemLatitude').value = lat.toFixed(6);
      document.getElementById('origemLongitude').value = lon.toFixed(6);
    }, 'alerta-solicitar');
  });

  document.getElementById('form-solicitar').addEventListener('submit', async (e) => {
    e.preventDefault();
    limparAlerta('alerta-solicitar');
    exibirErrosCampos({});

    const dataLocal = document.getElementById('dataAgendada').value;
    // Converte datetime-local (YYYY-MM-DDTHH:mm) para ISO 8601 com offset local
    const dataIso = dataLocal ? new Date(dataLocal).toISOString() : null;

    const origemLat = document.getElementById('origemLatitude').value;
    const origemLon = document.getElementById('origemLongitude').value;
    const destinoLat = document.getElementById('destinoLatitude').value;
    const destinoLon = document.getElementById('destinoLongitude').value;
    const peso = document.getElementById('pesoKg').value;
    const volume = document.getElementById('volumeM3').value;
    const valor = document.getElementById('valorAcordado').value;

    const corpo = {
      veiculoId: Number(veiculoId),
      tipoCarga: document.getElementById('tipoCarga').value.trim(),
      descricaoCarga: document.getElementById('descricaoCarga').value.trim() || null,
      pesoKg: peso ? Number(peso) : null,
      volumeM3: volume ? Number(volume) : null,
      origemEndereco: document.getElementById('origemEndereco').value.trim(),
      origemLatitude: origemLat ? Number(origemLat) : null,
      origemLongitude: origemLon ? Number(origemLon) : null,
      destinoEndereco: document.getElementById('destinoEndereco').value.trim(),
      destinoLatitude: destinoLat ? Number(destinoLat) : null,
      destinoLongitude: destinoLon ? Number(destinoLon) : null,
      dataAgendada: dataIso,
      precisaAjudante: document.getElementById('precisaAjudante').checked,
      valorAcordado: valor ? Number(valor) : null
    };

    try {
      await chamarApi('/api/servicos', { metodo: 'POST', corpo });
      window.location.href = '/servicos.html';
    } catch (err) {
      exibirErrosCampos(err.campos);
      mostrarAlerta('alerta-solicitar', err.message);
    }
  });
}

/* ==================== MEUS SERVIÇOS E HISTÓRICO ==================== */
function iniciarServicos() {
  const filtroStatus = document.getElementById('filtro-status-servico');
  const filtroComo = document.getElementById('filtro-como-servico');

  const carregar = async () => {
    limparAlerta('alerta-servicos');
    const params = new URLSearchParams();
    if (filtroStatus.value) params.set('status', filtroStatus.value);
    if (filtroComo.value) params.set('como', filtroComo.value);

    const qs = params.toString();
    const url = '/api/servicos' + (qs ? `?${qs}` : '');

    try {
      const lista = await chamarApi(url);
      const container = document.getElementById('lista-servicos');
      container.textContent = '';

      if (!lista || lista.length === 0) {
        container.appendChild(criarEl('p', 'meta-info', 'Nenhum serviço encontrado para os filtros selecionados.'));
        return;
      }

      lista.forEach(s => {
        container.appendChild(renderizarCardServico(s, carregar));
      });
    } catch (err) {
      mostrarAlerta('alerta-servicos', err.message);
    }
  };

  filtroStatus.addEventListener('change', carregar);
  filtroComo.addEventListener('change', carregar);
  carregar();
}

function renderizarCardServico(servico, aoAtualizar) {
  const card = criarEl('div', 'card');
  const infoStatus = MAPA_STATUS[servico.status] || { texto: servico.status, classe: 'badge-cinza' };

  const cabecalho = criarEl('div');
  cabecalho.style.display = 'flex';
  cabecalho.style.justifyContent = 'space-between';
  cabecalho.style.alignItems = 'center';
  cabecalho.style.flexWrap = 'wrap';
  cabecalho.style.gap = '0.5rem';

  const titulo = criarEl('h3', '', `#${servico.id} — ${servico.tipoCarga}`);
  titulo.style.marginBottom = '0';
  cabecalho.appendChild(titulo);

  const badges = criarEl('div');
  badges.style.display = 'flex';
  badges.style.gap = '0.4rem';
  badges.appendChild(criarEl('span', `badge ${infoStatus.classe}`, infoStatus.texto));
  badges.appendChild(criarEl('span', 'badge badge-cinza',
    servico.meuPapel === 'MOTORISTA' ? 'Como Motorista' : 'Como Demandante'));
  cabecalho.appendChild(badges);

  card.appendChild(cabecalho);

  if (servico.descricaoCarga) {
    const desc = criarEl('p', '', servico.descricaoCarga);
    desc.style.marginTop = '0.5rem';
    card.appendChild(desc);
  }

  card.appendChild(criarEl('p', 'meta-info', `Origem: ${servico.origem?.endereco || '-'}`));
  card.appendChild(criarEl('p', 'meta-info', `Destino: ${servico.destino?.endereco || '-'}`));
  card.appendChild(criarEl('p', 'meta-info',
    `Data agendada: ${formatarDataHora(servico.dataAgendada)} • Valor proposto: ${formatarMoeda(servico.valorAcordado)}`));

  const detalhesCarga = [];
  if (servico.pesoKg) detalhesCarga.push(`Peso: ${servico.pesoKg} kg`);
  if (servico.volumeM3) detalhesCarga.push(`Volume: ${servico.volumeM3} m³`);
  detalhesCarga.push(servico.precisaAjudante ? 'Precisa de ajudante' : 'Sem ajudante');
  card.appendChild(criarEl('p', 'meta-info', detalhesCarga.join(' • ')));

  if (servico.veiculo) {
    card.appendChild(criarEl('p', 'meta-info',
      `Veículo: ${servico.veiculo.marca} ${servico.veiculo.modelo} (${servico.veiculo.placa})`));
  }

  const contraparte = servico.meuPapel === 'MOTORISTA'
    ? `Cliente: ${servico.demandante?.nome || '-'}`
    : `Motorista: ${servico.motorista?.nome || '-'}`;
  card.appendChild(criarEl('p', 'meta-info', contraparte));

  // Botões gerados estritamente a partir de servico.acoesPermitidas
  if (Array.isArray(servico.acoesPermitidas) && servico.acoesPermitidas.length > 0) {
    const linhaBotoes = criarEl('div', 'acoes-linha');
    servico.acoesPermitidas.forEach(novoStatus => {
      const cfg = ROTULOS_ACOES[novoStatus] || { texto: novoStatus, classe: 'btn-primario' };
      const btn = criarEl('button', `btn btn-pequeno ${cfg.classe}`, cfg.texto);
      btn.type = 'button';
      btn.addEventListener('click', async () => {
        if (novoStatus === 'CANCELADO' || novoStatus === 'RECUSADO') {
          if (!window.confirm(`Confirma "${cfg.texto}" para o serviço #${servico.id}?`)) return;
        }
        try {
          await chamarApi(`/api/servicos/${servico.id}/status`, {
            metodo: 'PATCH',
            corpo: { status: novoStatus }
          });
          if (aoAtualizar) aoAtualizar();
        } catch (err) {
          alert(err.message);
          if (err.status === 409 && aoAtualizar) aoAtualizar();
        }
      });
      linhaBotoes.appendChild(btn);
    });
    card.appendChild(linhaBotoes);
  }

  return card;
}

/* ==================== MEUS VEÍCULOS (MOTORISTA) ==================== */
function iniciarVeiculos() {
  if (!temPapel('MOTORISTA')) {
    window.location.href = '/index.html';
    return;
  }

  const form = document.getElementById('form-veiculo');
  const btnCancelarEdicao = document.getElementById('btn-cancelar-edicao');
  const tituloForm = document.getElementById('titulo-form-veiculo');

  const resetarFormulario = () => {
    form.reset();
    document.getElementById('veiculo-id-edicao').value = '';
    tituloForm.textContent = 'Cadastrar Novo Veículo';
    btnCancelarEdicao.classList.add('oculto');
    exibirErrosCampos({});
  };

  btnCancelarEdicao.addEventListener('click', resetarFormulario);

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    limparAlerta('alerta-veiculos');
    exibirErrosCampos({});

    const idEdicao = document.getElementById('veiculo-id-edicao').value;
    const ano = document.getElementById('ano').value;
    const capM3 = document.getElementById('capacidadeM3').value;

    const corpo = {
      placa: document.getElementById('placa').value.trim().toUpperCase(),
      tipo: document.getElementById('tipo').value,
      marca: document.getElementById('marca').value.trim(),
      modelo: document.getElementById('modelo').value.trim(),
      ano: ano ? Number(ano) : null,
      capacidadeKg: Number(document.getElementById('capacidadeKg').value),
      capacidadeM3: capM3 ? Number(capM3) : null,
      descricao: document.getElementById('descricao').value.trim() || null
    };

    try {
      if (idEdicao) {
        await chamarApi(`/api/veiculos/${idEdicao}`, { metodo: 'PUT', corpo });
        mostrarAlerta('alerta-veiculos', 'Veículo atualizado com sucesso!', 'sucesso');
      } else {
        await chamarApi('/api/veiculos', { metodo: 'POST', corpo });
        mostrarAlerta('alerta-veiculos', 'Veículo cadastrado com sucesso!', 'sucesso');
      }
      resetarFormulario();
      carregarMeusVeiculos();
    } catch (err) {
      exibirErrosCampos(err.campos);
      mostrarAlerta('alerta-veiculos', err.message);
    }
  });

  carregarMeusVeiculos();
}

async function carregarMeusVeiculos() {
  const container = document.getElementById('lista-meus-veiculos');
  try {
    const veiculos = await chamarApi('/api/veiculos/meus');
    container.textContent = '';

    if (!veiculos || veiculos.length === 0) {
      container.appendChild(criarEl('p', 'meta-info', 'Você ainda não cadastrou nenhum veículo.'));
      return;
    }

    for (const v of veiculos) {
      // Busca detalhes completos para carregar todas as fotos e descrição
      const detalhe = await chamarApi(`/api/veiculos/${v.id}`);
      container.appendChild(renderizarCardMeuVeiculo(detalhe));
    }
  } catch (err) {
    mostrarAlerta('alerta-veiculos', err.message);
  }
}

function renderizarCardMeuVeiculo(v) {
  const card = criarEl('div', 'card');

  const topo = criarEl('div');
  topo.style.display = 'flex';
  topo.style.justifyContent = 'space-between';
  topo.style.alignItems = 'center';
  topo.style.flexWrap = 'wrap';

  const titulo = criarEl('h3', '', `${v.marca} ${v.modelo} — ${v.placa}`);
  titulo.style.marginBottom = '0';
  topo.appendChild(titulo);

  const badgeStatus = criarEl('span',
    `badge ${v.ativo ? 'badge-verde' : 'badge-cinza'}`,
    v.ativo ? 'Ativo' : 'Inativo');
  topo.appendChild(badgeStatus);
  card.appendChild(topo);

  card.appendChild(criarEl('p', 'meta-info',
    `Tipo: ${NOMES_TIPO_VEICULO[v.tipo] || v.tipo} • Ano: ${v.ano || '-'} • Capacidade: ${v.capacidadeKg} kg` +
    (v.capacidadeM3 ? ` / ${v.capacidadeM3} m³` : '')));

  if (v.descricao) {
    card.appendChild(criarEl('p', '', v.descricao));
  }

  // Galeria de Fotos do Veículo
  const galeria = criarEl('div', 'galeria-fotos');
  if (Array.isArray(v.fotos) && v.fotos.length > 0) {
    v.fotos.forEach(foto => {
      const item = criarEl('div', 'foto-item');
      const img = document.createElement('img');
      img.src = foto.url;
      img.alt = 'Foto do veículo';
      item.appendChild(img);

      if (foto.principal) {
        const tag = criarEl('div', 'badge badge-azul', 'Principal');
        tag.style.margin = '0.3rem 0';
        item.appendChild(tag);
      }

      const btnDel = criarEl('button', 'btn btn-perigo btn-pequeno', 'Excluir');
      btnDel.type = 'button';
      btnDel.style.width = '100%';
      btnDel.style.marginTop = '0.3rem';
      btnDel.addEventListener('click', async () => {
        try {
          await chamarApi(`/api/veiculos/${v.id}/fotos/${foto.id}`, { metodo: 'DELETE' });
          carregarMeusVeiculos();
        } catch (err) {
          mostrarAlerta('alerta-veiculos', err.message);
        }
      });
      item.appendChild(btnDel);
      galeria.appendChild(item);
    });
  }
  card.appendChild(galeria);

  // Formulário rápido de adicionar foto por URL
  const formFoto = criarEl('form', 'acoes-linha');
  const inputUrl = document.createElement('input');
  inputUrl.type = 'url';
  inputUrl.placeholder = 'URL da foto (https://...)';
  inputUrl.required = true;
  inputUrl.style.flex = '1';
  inputUrl.style.minWidth = '220px';

  const chkLabel = criarEl('label', 'checkbox-label');
  const chkPrincipal = document.createElement('input');
  chkPrincipal.type = 'checkbox';
  chkLabel.appendChild(chkPrincipal);
  chkLabel.appendChild(document.createTextNode('Foto principal'));

  const btnAddFoto = criarEl('button', 'btn btn-secundario btn-pequeno', 'Adicionar Foto');
  btnAddFoto.type = 'submit';

  formFoto.appendChild(inputUrl);
  formFoto.appendChild(chkLabel);
  formFoto.appendChild(btnAddFoto);

  formFoto.addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await chamarApi(`/api/veiculos/${v.id}/fotos`, {
        metodo: 'POST',
        corpo: { url: inputUrl.value.trim(), principal: chkPrincipal.checked }
      });
      carregarMeusVeiculos();
    } catch (err) {
      mostrarAlerta('alerta-veiculos', err.message);
    }
  });
  card.appendChild(formFoto);

  // Ações do veículo (Editar / Ativar-Desativar)
  const acoes = criarEl('div', 'acoes-linha');
  const btnEditar = criarEl('button', 'btn btn-primario btn-pequeno', 'Editar Dados');
  btnEditar.type = 'button';
  btnEditar.addEventListener('click', () => {
    document.getElementById('veiculo-id-edicao').value = v.id;
    document.getElementById('placa').value = v.placa;
    document.getElementById('tipo').value = v.tipo;
    document.getElementById('marca').value = v.marca;
    document.getElementById('modelo').value = v.modelo;
    document.getElementById('ano').value = v.ano || '';
    document.getElementById('capacidadeKg').value = v.capacidadeKg;
    document.getElementById('capacidadeM3').value = v.capacidadeM3 || '';
    document.getElementById('descricao').value = v.descricao || '';
    document.getElementById('titulo-form-veiculo').textContent = `Editando Veículo: ${v.placa}`;
    document.getElementById('btn-cancelar-edicao').classList.remove('oculto');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  });

  const btnAtivo = criarEl('button',
    `btn btn-pequeno ${v.ativo ? 'btn-aviso' : 'btn-sucesso'}`,
    v.ativo ? 'Desativar Veículo' : 'Ativar Veículo');
  btnAtivo.type = 'button';
  btnAtivo.addEventListener('click', async () => {
    try {
      await chamarApi(`/api/veiculos/${v.id}/ativo`, {
        metodo: 'PATCH',
        corpo: { ativo: !v.ativo }
      });
      carregarMeusVeiculos();
    } catch (err) {
      mostrarAlerta('alerta-veiculos', err.message);
    }
  });

  acoes.appendChild(btnEditar);
  acoes.appendChild(btnAtivo);
  card.appendChild(acoes);

  return card;
}

/* ==================== MEU PERFIL ==================== */
async function iniciarPerfil() {
  try {
    const perfil = await chamarApi('/api/usuarios/me');
    document.getElementById('perfil-email').value = perfil.email || '';
    document.getElementById('perfil-cpf').value = perfil.cpf || '';
    document.getElementById('perfil-nome').value = perfil.nome || '';
    document.getElementById('perfil-telefone').value = perfil.telefone || '';
    document.getElementById('perfil-nascimento').value = perfil.dataNascimento || '';
    document.getElementById('perfil-foto').value = perfil.fotoUrl || '';

    if (perfil.motorista) {
      const secMot = document.getElementById('secao-perfil-motorista');
      secMot.classList.remove('oculto');
      document.getElementById('mot-cnhNumero').value = perfil.motorista.cnhNumero || '';
      document.getElementById('mot-cnhCategoria').value = perfil.motorista.cnhCategoria || 'B';
      document.getElementById('mot-cnhValidade').value = perfil.motorista.cnhValidade || '';
      document.getElementById('mot-cidade').value = perfil.motorista.cidade || '';
      document.getElementById('mot-estado').value = perfil.motorista.estado || '';
      document.getElementById('mot-bio').value = perfil.motorista.bio || '';
      document.getElementById('mot-disponivel').checked = Boolean(perfil.motorista.disponivel);
      document.getElementById('mot-latitude').value = perfil.motorista.latitude ?? '';
      document.getElementById('mot-longitude').value = perfil.motorista.longitude ?? '';
    }
  } catch (err) {
    mostrarAlerta('alerta-perfil', err.message);
  }

  document.getElementById('form-perfil-pessoal').addEventListener('submit', async (e) => {
    e.preventDefault();
    limparAlerta('alerta-perfil');
    exibirErrosCampos({});

    const corpo = {
      nome: document.getElementById('perfil-nome').value.trim(),
      telefone: document.getElementById('perfil-telefone').value.trim(),
      dataNascimento: document.getElementById('perfil-nascimento').value || null,
      fotoUrl: document.getElementById('perfil-foto').value.trim()
    };

    try {
      await chamarApi('/api/usuarios/me', { metodo: 'PUT', corpo });
      mostrarAlerta('alerta-perfil', 'Dados pessoais atualizados com sucesso!', 'sucesso');
    } catch (err) {
      exibirErrosCampos(err.campos);
      mostrarAlerta('alerta-perfil', err.message);
    }
  });

  document.getElementById('btn-gps-perfil').addEventListener('click', () => {
    obterLocalizacaoBrowser((lat, lon) => {
      document.getElementById('mot-latitude').value = lat.toFixed(6);
      document.getElementById('mot-longitude').value = lon.toFixed(6);
    }, 'alerta-perfil');
  });

  document.getElementById('form-perfil-motorista').addEventListener('submit', async (e) => {
    e.preventDefault();
    limparAlerta('alerta-perfil');
    exibirErrosCampos({});

    const lat = document.getElementById('mot-latitude').value;
    const lon = document.getElementById('mot-longitude').value;

    const corpo = {
      cnhNumero: document.getElementById('mot-cnhNumero').value.trim(),
      cnhCategoria: document.getElementById('mot-cnhCategoria').value,
      cnhValidade: document.getElementById('mot-cnhValidade').value,
      cidade: document.getElementById('mot-cidade').value.trim(),
      estado: document.getElementById('mot-estado').value.trim().toUpperCase(),
      bio: document.getElementById('mot-bio').value.trim() || null,
      disponivel: document.getElementById('mot-disponivel').checked,
      latitude: lat ? Number(lat) : null,
      longitude: lon ? Number(lon) : null
    };

    try {
      await chamarApi('/api/usuarios/me/motorista', { metodo: 'PUT', corpo });
      mostrarAlerta('alerta-perfil', 'Dados de motorista atualizados com sucesso!', 'sucesso');
    } catch (err) {
      exibirErrosCampos(err.campos);
      mostrarAlerta('alerta-perfil', err.message);
    }
  });
}

/* ==================== HELPER GEOLOCALIZAÇÃO ==================== */
function obterLocalizacaoBrowser(aoObter, alertaId) {
  if (!navigator.geolocation) {
    mostrarAlerta(alertaId, 'Seu navegador não suporta geolocalização.');
    return;
  }
  navigator.geolocation.getCurrentPosition(
    (pos) => aoObter(pos.coords.latitude, pos.coords.longitude),
    () => mostrarAlerta(alertaId, 'Não foi possível obter a localização. Verifique a permissão do navegador.')
  );
}