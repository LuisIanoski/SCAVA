export function formatDateTime(value) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  return new Intl.DateTimeFormat('pt-BR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  }).format(date);
}

export function toIsoLocalSeconds(datetimeLocalValue) {
  if (!datetimeLocalValue) return '';
  // datetime-local gives "YYYY-MM-DDTHH:mm" or "YYYY-MM-DDTHH:mm:ss"
  return datetimeLocalValue.length === 16
    ? `${datetimeLocalValue}:00`
    : datetimeLocalValue;
}

export function normalizeLog(log) {
  const placa = log?.placaLida ?? log?.placa ?? '—';
  const proprietario = log?.proprietario || 'Não identificado';
  const dataHora = log?.dataHora ?? log?.dataHoraAcesso ?? log?.timestamp ?? log?.criadoEm ?? null;
  const rawStatus = String(log?.status ?? log?.resultado ?? (log?.autorizado === true ? 'LIBERADO' : log?.autorizado === false ? 'NEGADO' : 'NEGADO')).toUpperCase();
  const liberado = rawStatus.includes('LIBERADO') || rawStatus === 'PERMITIDO' || rawStatus === 'AUTORIZADO';

  return {
    id: log?.id ?? `${placa}-${dataHora}-${Math.random()}`,
    placa,
    proprietario,
    unidade: log?.unidade ?? '',
    dataHora,
    status: liberado ? 'LIBERADO' : 'NEGADO',
    liberado,
  };
}

export function exportLogsToCsv(logs, filenamePrefix = 'scava-historico-acessos') {
  const headers = ['Data/Hora', 'Placa Lida', 'Proprietario', 'Status'];
  const escapeCell = (val) => {
    const str = String(val ?? '');
    if (str.includes(',') || str.includes('"') || str.includes('\n')) {
      return `"${str.replace(/"/g, '""')}"`;
    }
    return str;
  };

  const rows = logs.map((item) => {
    const log = normalizeLog(item);
    return [
      formatDateTime(log.dataHora),
      log.placa,
      log.proprietario,
      log.status,
    ]
      .map(escapeCell)
      .join(',');
  });

  const csvContent = '\uFEFF' + [headers.join(','), ...rows].join('\r\n');
  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);

  const now = new Date();
  const stamp = now.toISOString().slice(0, 19).replace(/[:T]/g, '-');
  const link = document.createElement('a');
  link.href = url;
  link.setAttribute('download', `${filenamePrefix}-${stamp}.csv`);
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}
