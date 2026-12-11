const API_BASE_URL = 'http://localhost:8080/api/v1';

export class ApiError extends Error {
  constructor(status, message, code = null, data = null) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.data = data;
  }
}

async function request(endpoint, options = {}) {
  const url = `${API_BASE_URL}${endpoint}`;
  const config = {
    headers: {
      'Content-Type': 'application/json',
      ...options.headers,
    },
    ...options,
  };

  let response;
  try {
    response = await fetch(url, config);
  } catch {
    throw new ApiError(
      0,
      'Não foi possível conectar ao servidor SCAVA (http://localhost:8080). Verifique se o backend está em execução.',
      'NETWORK_ERROR'
    );
  }

  const contentType = response.headers.get('content-type') || '';
  let data = null;

  if (response.status !== 204) {
    if (contentType.includes('application/json')) {
      try {
        data = await response.json();
      } catch {
        data = null;
      }
    } else {
      const text = await response.text();
      data = text || null;
    }
  }

  if (!response.ok) {
    const mensagem =
      (data && typeof data === 'object' && (data.mensagem || data.message || data.error)) ||
      (typeof data === 'string' && data) ||
      `Erro na requisição (HTTP ${response.status})`;
    const codigo = (data && typeof data === 'object' && (data.codigo ?? data.code)) || response.status;
    throw new ApiError(response.status, mensagem, codigo, data);
  }

  return data;
}

export const scavaApi = {
  validarAcesso(placa) {
    return request('/acessos/validar', {
      method: 'POST',
      body: JSON.stringify({ placa: placa.trim().toUpperCase() }),
    });
  },

  listarHistorico(params = {}) {
    const search = new URLSearchParams();
    if (params.dataInicial) search.set('dataInicial', params.dataInicial);
    if (params.dataFinal) search.set('dataFinal', params.dataFinal);
    const query = search.toString();
    return request(`/acessos/historico${query ? `?${query}` : ''}`);
  },

  listarVeiculos() {
    return request('/veiculos');
  },

  cadastrarVeiculo(payload) {
    return request('/veiculos', {
      method: 'POST',
      body: JSON.stringify({
        placa: payload.placa.trim().toUpperCase(),
        proprietario: payload.proprietario.trim(),
        unidade: payload.unidade ? payload.unidade.trim() : '',
        autorizado: Boolean(payload.autorizado),
      }),
    });
  },

  atualizarVeiculo(id, payload) {
    return request(`/veiculos/${id}`, {
      method: 'PUT',
      body: JSON.stringify({
        placa: payload.placa.trim().toUpperCase(),
        proprietario: payload.proprietario.trim(),
        unidade: payload.unidade ? payload.unidade.trim() : '',
        autorizado: Boolean(payload.autorizado),
      }),
    });
  },

  alternarAutorizacao(id, autorizado) {
    return request(`/veiculos/${id}/autorizacao`, {
      method: 'PATCH',
      body: JSON.stringify({ autorizado }),
    });
  },

  excluirVeiculo(id) {
    return request(`/veiculos/${id}`, {
      method: 'DELETE',
    });
  },
};
