import { useCallback, useEffect, useState } from 'react';
import {
  ClipboardList,
  Download,
  Filter,
  Loader2,
  RotateCcw,
} from 'lucide-react';
import { scavaApi } from '../services/api';
import {
  exportLogsToCsv,
  formatDateTime,
  normalizeLog,
  toIsoLocalSeconds,
} from '../utils/formatters';
import { PlateBadge } from './PlateBadge';
import { AccessStatusBadge } from './StatusBadge';

export function HistoryTab({ addToast }) {
  const [dataInicial, setDataInicial] = useState('');
  const [dataFinal, setDataFinal] = useState('');
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(true);

  const fetchHistory = useCallback(
    async (initial = '', final = '') => {
      setLoading(true);
      try {
        const params = {};
        if (initial) params.dataInicial = toIsoLocalSeconds(initial);
        if (final) params.dataFinal = toIsoLocalSeconds(final);

        const data = await scavaApi.listarHistorico(params);
        const list = Array.isArray(data) ? data : [];
        const sorted = [...list].map(normalizeLog).sort((a, b) => {
          const timeA = a.dataHora ? new Date(a.dataHora).getTime() : 0;
          const timeB = b.dataHora ? new Date(b.dataHora).getTime() : 0;
          return timeB - timeA;
        });
        setLogs(sorted);
      } catch (err) {
        addToast({
          type: 'error',
          title: 'Erro ao carregar histórico',
          message: err.message,
        });
      } finally {
        setLoading(false);
      }
    },
    [addToast]
  );

  useEffect(() => {
    fetchHistory();
  }, [fetchHistory]);

  function handleFilter(e) {
    e.preventDefault();
    if (dataInicial && dataFinal && dataInicial > dataFinal) {
      addToast({
        type: 'error',
        title: 'Intervalo inválido',
        message: 'A data inicial não pode ser posterior à data final.',
      });
      return;
    }
    fetchHistory(dataInicial, dataFinal);
  }

  function handleClear() {
    setDataInicial('');
    setDataFinal('');
    fetchHistory('', '');
  }

  function handleExportCsv() {
    if (!logs.length) {
      addToast({
        type: 'info',
        title: 'Nada para exportar',
        message: 'Não há registros visíveis para gerar o arquivo CSV.',
      });
      return;
    }
    exportLogsToCsv(logs);
    addToast({
      type: 'success',
      title: 'CSV exportado',
      message: `${logs.length} ${logs.length === 1 ? 'registro exportado' : 'registros exportados'} com sucesso.`,
    });
  }

  return (
    <div className="space-y-6">
      {/* Filter Bar */}
      <section className="rounded-2xl bg-[var(--bg-card)] border border-[var(--border-subtle)] p-5 shadow-xs">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-4">
          <div className="flex items-center gap-2">
            <ClipboardList className="w-4 h-4 text-[var(--accent)]" />
            <h2 className="text-sm font-semibold text-[var(--text-primary)]">
              Auditoria e Histórico de Acessos
            </h2>
          </div>

          <button
            type="button"
            onClick={handleExportCsv}
            disabled={loading || logs.length === 0}
            className="inline-flex items-center justify-center gap-2 px-4 py-2 rounded-lg text-xs font-semibold border border-[var(--border-subtle)] bg-[var(--bg-main)] text-[var(--text-primary)] hover:border-[var(--accent)] hover:text-[var(--accent)] disabled:opacity-50 transition-colors cursor-pointer"
          >
            <Download className="w-4 h-4" />
            Exportar CSV
          </button>
        </div>

        <form
          onSubmit={handleFilter}
          className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-12 gap-3 items-end"
        >
          <div className="lg:col-span-4">
            <label
              htmlFor="filtro-data-inicial"
              className="block text-xs font-medium text-[var(--text-secondary)] mb-1"
            >
              Data Inicial
            </label>
            <input
              id="filtro-data-inicial"
              type="datetime-local"
              value={dataInicial}
              onChange={(e) => setDataInicial(e.target.value)}
              className="w-full px-3 py-2 rounded-lg text-sm bg-[var(--bg-main)] border border-[var(--border-subtle)] text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-[var(--accent)]"
            />
          </div>

          <div className="lg:col-span-4">
            <label
              htmlFor="filtro-data-final"
              className="block text-xs font-medium text-[var(--text-secondary)] mb-1"
            >
              Data Final
            </label>
            <input
              id="filtro-data-final"
              type="datetime-local"
              value={dataFinal}
              onChange={(e) => setDataFinal(e.target.value)}
              className="w-full px-3 py-2 rounded-lg text-sm bg-[var(--bg-main)] border border-[var(--border-subtle)] text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-[var(--accent)]"
            />
          </div>

          <div className="lg:col-span-2">
            <button
              type="submit"
              disabled={loading}
              className="w-full inline-flex items-center justify-center gap-1.5 px-4 py-2 rounded-lg text-sm font-semibold bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--accent-text)] disabled:opacity-60 transition-colors cursor-pointer"
            >
              <Filter className="w-4 h-4" />
              Filtrar
            </button>
          </div>

          <div className="lg:col-span-2">
            <button
              type="button"
              onClick={handleClear}
              disabled={loading}
              className="w-full inline-flex items-center justify-center gap-1.5 px-4 py-2 rounded-lg text-sm font-medium border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--accent)] disabled:opacity-60 transition-colors cursor-pointer"
            >
              <RotateCcw className="w-4 h-4" />
              Limpar
            </button>
          </div>
        </form>
      </section>

      {/* Logs Table */}
      <section className="rounded-2xl bg-[var(--bg-card)] border border-[var(--border-subtle)] overflow-hidden shadow-xs">
        <div className="px-5 py-3.5 border-b border-[var(--border-subtle)] flex items-center justify-between">
          <span className="text-xs font-medium text-[var(--text-secondary)]">
            {loading
              ? 'Consultando registros...'
              : `${logs.length} ${logs.length === 1 ? 'registro encontrado' : 'registros encontrados'} (ordem decrescente)`}
          </span>
        </div>

        {loading ? (
          <div className="flex items-center justify-center py-14 text-sm text-[var(--text-secondary)] gap-2">
            <Loader2 className="w-4 h-4 animate-spin text-[var(--accent)]" />
            Carregando histórico de acessos...
          </div>
        ) : logs.length === 0 ? (
          <div className="py-14 text-center text-sm text-[var(--text-secondary)]">
            Nenhum registro de acesso encontrado para o período selecionado.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-sm">
              <thead>
                <tr className="border-b border-[var(--border-subtle)] text-xs uppercase tracking-wider text-[var(--text-secondary)] bg-[var(--bg-main)]/50">
                  <th className="py-3 px-5 font-semibold">Data / Hora</th>
                  <th className="py-3 px-5 font-semibold">Placa Lida</th>
                  <th className="py-3 px-5 font-semibold">Proprietário</th>
                  <th className="py-3 px-5 font-semibold text-right">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--border-subtle)]">
                {logs.map((log) => (
                  <tr
                    key={log.id}
                    className="hover:bg-[var(--bg-main)]/40 transition-colors"
                  >
                    <td className="py-3.5 px-5 text-[var(--text-secondary)] whitespace-nowrap">
                      {formatDateTime(log.dataHora)}
                    </td>
                    <td className="py-3.5 px-5 whitespace-nowrap">
                      <PlateBadge plate={log.placa} size="sm" />
                    </td>
                    <td className="py-3.5 px-5 font-medium text-[var(--text-primary)]">
                      {log.proprietario}
                    </td>
                    <td className="py-3.5 px-5 text-right whitespace-nowrap">
                      <AccessStatusBadge status={log.status} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
