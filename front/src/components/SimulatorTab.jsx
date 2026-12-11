import { useCallback, useEffect, useState } from 'react';
import {
  Camera,
  Clock,
  DoorClosed,
  DoorOpen,
  Loader2,
  RefreshCw,
  ScanLine,
  ShieldAlert,
  User,
  VideoOff,
  Wifi,
  WifiOff,
  X,
} from 'lucide-react';
import { ApiError, scavaApi } from '../services/api';
import { formatDateTime, normalizeLog } from '../utils/formatters';
import { PlateBadge } from './PlateBadge';
import { AccessStatusBadge } from './StatusBadge';

const DEFAULT_CAMERA_URL = 'http://192.168.1.105:8080/video';
const ACTIVE_WINDOW_MS = 10_000;
const POLL_INTERVAL_MS = 2_000;

export function SimulatorTab({ addToast }) {
  // IP Camera state
  const [cameraInput, setCameraInput] = useState(DEFAULT_CAMERA_URL);
  const [cameraUrl, setCameraUrl] = useState(DEFAULT_CAMERA_URL);
  const [cameraError, setCameraError] = useState(false);
  const [cameraKey, setCameraKey] = useState(0);

  // Real-time polling & gate status state
  const [recentLogs, setRecentLogs] = useState([]);
  const [loadingLogs, setLoadingLogs] = useState(true);
  const [apiOnline, setApiOnline] = useState(true);
  const [nowMs, setNowMs] = useState(() => Date.now());

  // Discreet manual test state
  const [showManualTest, setShowManualTest] = useState(false);
  const [manualPlaca, setManualPlaca] = useState('');
  const [validatingManual, setValidatingManual] = useState(false);

  const fetchHistory = useCallback(async (isInitial = false) => {
    if (isInitial) setLoadingLogs(true);
    try {
      const data = await scavaApi.listarHistorico();
      const list = Array.isArray(data) ? data : [];
      const sorted = [...list]
        .map(normalizeLog)
        .sort((a, b) => {
          const timeA = a.dataHora ? new Date(a.dataHora).getTime() : 0;
          const timeB = b.dataHora ? new Date(b.dataHora).getTime() : 0;
          return timeB - timeA;
        })
        .slice(0, 5);
      setRecentLogs(sorted);
      setApiOnline(true);
    } catch {
      setApiOnline(false);
    } finally {
      if (isInitial) setLoadingLogs(false);
    }
  }, []);

  // Poll backend every 2 seconds
  useEffect(() => {
    fetchHistory(true);
    const pollTimer = setInterval(() => {
      fetchHistory(false);
    }, POLL_INTERVAL_MS);
    return () => clearInterval(pollTimer);
  }, [fetchHistory]);

  // Tick every 1 second so the 10-second gate open/denied window expires smoothly
  useEffect(() => {
    const tickTimer = setInterval(() => {
      setNowMs(Date.now());
    }, 1000);
    return () => clearInterval(tickTimer);
  }, []);

  function handleConnectCamera(e) {
    e.preventDefault();
    const trimmed = cameraInput.trim();
    if (!trimmed) return;
    setCameraUrl(trimmed);
    setCameraError(false);
    setCameraKey((k) => k + 1);
  }

  function handleReconnectCamera() {
    setCameraError(false);
    setCameraKey((k) => k + 1);
  }

  async function handleManualValidate(e) {
    e.preventDefault();
    const cleaned = manualPlaca.trim().toUpperCase();
    if (!cleaned) {
      addToast({
        type: 'error',
        title: 'Placa obrigatória',
        message: 'Digite uma placa para testar a leitura.',
      });
      return;
    }

    setValidatingManual(true);
    try {
      const data = await scavaApi.validarAcesso(cleaned);
      addToast({
        type: 'success',
        title: 'Acesso Liberado',
        message: `${data?.placa || cleaned} — ${data?.proprietario || 'Autorizado'}`,
      });
      setManualPlaca('');
      await fetchHistory(false);
    } catch (err) {
      if (err instanceof ApiError && (err.status === 403 || err.status === 503)) {
        addToast({
          type: 'error',
          title: 'Acesso Negado',
          message: err.message,
        });
        await fetchHistory(false);
      } else {
        addToast({
          type: 'error',
          title: 'Falha na validação',
          message: err.message,
        });
      }
    } finally {
      setValidatingManual(false);
    }
  }

  // Determine current gate state from latest event
  const latestLog = recentLogs[0] || null;
  const latestTimeMs =
    latestLog && latestLog.dataHora ? new Date(latestLog.dataHora).getTime() : 0;
  const elapsedMs = latestTimeMs ? nowMs - latestTimeMs : Infinity;
  const isRecentEvent =
    Boolean(latestLog) &&
    !Number.isNaN(latestTimeMs) &&
    elapsedMs <= ACTIVE_WINDOW_MS &&
    elapsedMs >= -5000;

  const gateState = isRecentEvent
    ? latestLog.liberado
      ? 'LIBERADO'
      : 'NEGADO'
    : 'AGUARDANDO';

  return (
    <div className="space-y-6">
      {/* 2-Column Side-by-Side Monitoring Grid */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6 items-stretch">
        {/* Left Column: Live IP Camera */}
        <section className="rounded-2xl bg-[var(--bg-card)] border border-[var(--border-subtle)] overflow-hidden shadow-xs flex flex-col">
          <div className="px-5 py-4 border-b border-[var(--border-subtle)] space-y-3">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <Camera className="w-4 h-4 text-[var(--accent)]" />
                <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                  Câmera da Portaria (Ao Vivo)
                </h2>
              </div>
              <span
                className={`inline-flex items-center gap-1.5 text-[11px] font-medium px-2 py-0.5 rounded-full border ${
                  cameraError
                    ? 'border-[#DC2626]/30 bg-[#DC2626]/10 text-[#DC2626]'
                    : 'border-[var(--accent)]/30 bg-[var(--accent)]/10 text-[var(--accent)]'
                }`}
              >
                <span
                  className={`w-1.5 h-1.5 rounded-full ${
                    cameraError ? 'bg-[#DC2626]' : 'bg-[var(--accent)] animate-pulse'
                  }`}
                />
                {cameraError ? 'Offline' : 'Stream'}
              </span>
            </div>

            <form onSubmit={handleConnectCamera} className="flex gap-2">
              <input
                type="url"
                value={cameraInput}
                onChange={(e) => setCameraInput(e.target.value)}
                placeholder="http://192.168.1.105:8080/video"
                aria-label="URL do stream MJPEG da câmera IP"
                className="flex-1 min-w-0 px-3 py-1.5 rounded-lg text-xs bg-[var(--bg-main)] border border-[var(--border-subtle)] text-[var(--text-primary)] placeholder:text-[var(--text-secondary)]/60 focus:outline-none focus:ring-2 focus:ring-[var(--accent)]"
              />
              <button
                type="submit"
                className="px-3.5 py-1.5 rounded-lg text-xs font-semibold bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--accent-text)] transition-colors cursor-pointer shrink-0"
              >
                Conectar
              </button>
            </form>
          </div>

          <div className="flex-1 relative min-h-[260px] bg-[var(--bg-main)] flex items-center justify-center overflow-hidden">
            {!cameraError ? (
              <img
                key={`${cameraUrl}-${cameraKey}`}
                src={cameraUrl}
                alt="Stream ao vivo da câmera da portaria"
                onError={() => setCameraError(true)}
                className="w-full h-full object-cover max-h-[340px]"
              />
            ) : (
              <div className="flex flex-col items-center justify-center text-center p-6 gap-3">
                <div className="w-12 h-12 rounded-full bg-[var(--bg-card)] border border-[var(--border-subtle)] flex items-center justify-center text-[var(--text-secondary)]">
                  <VideoOff className="w-6 h-6" />
                </div>
                <div>
                  <p className="text-sm font-medium text-[var(--text-primary)]">
                    Aguardando sinal da câmera IP...
                  </p>
                  <p className="text-xs text-[var(--text-secondary)] mt-0.5 break-all max-w-xs">
                    {cameraUrl}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={handleReconnectCamera}
                  className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg text-xs font-medium border border-[var(--border-subtle)] bg-[var(--bg-card)] text-[var(--text-primary)] hover:border-[var(--accent)] hover:text-[var(--accent)] transition-colors cursor-pointer"
                >
                  <RefreshCw className="w-3.5 h-3.5" />
                  Tentar reconectar
                </button>
              </div>
            )}
          </div>
        </section>

        {/* Right Column: Real-Time Gate / Barrier Status */}
        <section className="rounded-2xl bg-[var(--bg-card)] border border-[var(--border-subtle)] overflow-hidden shadow-xs flex flex-col">
          <div className="px-5 py-4 border-b border-[var(--border-subtle)] flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <DoorClosed className="w-4 h-4 text-[var(--accent)]" />
              <h2 className="text-sm font-semibold text-[var(--text-primary)]">
                Status da Cancela (Tempo Real)
              </h2>
            </div>
            <span
              className={`inline-flex items-center gap-1.5 text-[11px] font-medium px-2 py-0.5 rounded-full border ${
                apiOnline
                  ? 'border-[var(--accent)]/30 bg-[var(--accent)]/10 text-[var(--accent)]'
                  : 'border-[#DC2626]/30 bg-[#DC2626]/10 text-[#DC2626]'
              }`}
              title="Polling automático a cada 2 segundos"
            >
              {apiOnline ? (
                <>
                  <Wifi className="w-3 h-3" />
                  Ao vivo (2s)
                </>
              ) : (
                <>
                  <WifiOff className="w-3 h-3" />
                  Sem conexão
                </>
              )}
            </span>
          </div>

          {/* Main Gate Status Display */}
          <div className="flex-1 p-5 flex flex-col justify-center">
            {gateState === 'LIBERADO' && latestLog && (
              <div
                className="rounded-xl p-5 bg-[#16A34A]/12 border-2 border-[#16A34A] text-center space-y-4 transition-all"
                role="status"
              >
                <div className="inline-flex items-center justify-center w-14 h-14 rounded-2xl bg-[#16A34A] text-white shadow-sm">
                  <DoorOpen className="w-7 h-7" />
                </div>

                <div>
                  <span className="inline-block px-2.5 py-0.5 rounded-full text-[11px] font-bold uppercase tracking-wider bg-[#16A34A] text-white mb-1.5">
                    Acesso Autorizado
                  </span>
                  <h3 className="text-xl font-bold text-[#16A34A] tracking-tight">
                    CANCELA ABERTA / ACESSO LIBERADO
                  </h3>
                </div>

                <div className="pt-3 border-t border-[#16A34A]/25 flex flex-col items-center gap-2.5">
                  <PlateBadge plate={latestLog.placa} size="lg" />
                  <div className="flex items-center gap-1.5 text-sm font-semibold text-[var(--text-primary)]">
                    <User className="w-4 h-4 text-[#16A34A]" />
                    <span>{latestLog.proprietario}</span>
                  </div>
                  <p className="text-xs text-[var(--text-secondary)]">
                    {formatDateTime(latestLog.dataHora)}
                  </p>
                </div>
              </div>
            )}

            {gateState === 'NEGADO' && latestLog && (
              <div
                className="rounded-xl p-5 bg-[#DC2626]/12 border-2 border-[#DC2626] text-center space-y-4 transition-all"
                role="status"
              >
                <div className="inline-flex items-center justify-center w-14 h-14 rounded-2xl bg-[#DC2626] text-white shadow-sm">
                  <ShieldAlert className="w-7 h-7" />
                </div>

                <div>
                  <span className="inline-block px-2.5 py-0.5 rounded-full text-[11px] font-bold uppercase tracking-wider bg-[#DC2626] text-white mb-1.5">
                    Bloqueado
                  </span>
                  <h3 className="text-xl font-bold text-[#DC2626] tracking-tight">
                    CANCELA FECHADA / ACESSO NEGADO
                  </h3>
                </div>

                <div className="pt-3 border-t border-[#DC2626]/25 flex flex-col items-center gap-2">
                  <PlateBadge plate={latestLog.placa} size="lg" />
                  <p className="text-xs text-[var(--text-secondary)]">
                    {formatDateTime(latestLog.dataHora)}
                  </p>
                </div>
              </div>
            )}

            {gateState === 'AGUARDANDO' && (
              <div className="rounded-xl p-5 bg-[var(--bg-main)] border border-[var(--border-subtle)] text-center space-y-4">
                <div className="inline-flex items-center justify-center w-14 h-14 rounded-2xl bg-[var(--bg-card)] border border-[var(--border-subtle)] text-[var(--text-secondary)]">
                  <DoorClosed className="w-7 h-7" />
                </div>

                <div>
                  <span className="inline-block px-2.5 py-0.5 rounded-full text-[11px] font-semibold uppercase tracking-wider bg-[var(--accent)]/15 text-[var(--accent)] mb-1.5">
                    Em Repouso
                  </span>
                  <h3 className="text-lg font-bold text-[var(--text-primary)] tracking-tight">
                    AGUARDANDO VEÍCULO
                  </h3>
                  <p className="text-xs text-[var(--text-secondary)] mt-1">
                    Cancela fechada. Monitorando leituras da portaria...
                  </p>
                </div>

                {latestLog && (
                  <div className="pt-3 border-t border-[var(--border-subtle)] text-xs text-[var(--text-secondary)] space-y-1.5">
                    <p className="uppercase tracking-wider font-semibold text-[10px]">
                      Última passagem registrada
                    </p>
                    <div className="flex items-center justify-center gap-2 flex-wrap">
                      <PlateBadge plate={latestLog.placa} size="sm" />
                      <AccessStatusBadge status={latestLog.status} />
                    </div>
                    <p>
                      {latestLog.proprietario} • {formatDateTime(latestLog.dataHora)}
                    </p>
                  </div>
                )}
              </div>
            )}
          </div>

          {/* Discreet Manual Test Footer */}
          <div className="px-5 py-3 border-t border-[var(--border-subtle)] bg-[var(--bg-main)]/40">
            {!showManualTest ? (
              <div className="flex justify-end">
                <button
                  type="button"
                  onClick={() => setShowManualTest(true)}
                  className="inline-flex items-center gap-1.5 text-xs font-medium text-[var(--text-secondary)] hover:text-[var(--accent)] transition-colors cursor-pointer"
                >
                  <ScanLine className="w-3.5 h-3.5" />
                  Testar Placa Manualmente
                </button>
              </div>
            ) : (
              <form
                onSubmit={handleManualValidate}
                className="flex items-center gap-2"
              >
                <input
                  type="text"
                  maxLength={10}
                  value={manualPlaca}
                  onChange={(e) => setManualPlaca(e.target.value.toUpperCase())}
                  placeholder="Ex: ABC1D23"
                  autoFocus
                  className="flex-1 min-w-0 font-mono-plate uppercase px-3 py-1.5 rounded-lg text-xs bg-[var(--bg-card)] border border-[var(--border-subtle)] text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-[var(--accent)]"
                />
                <button
                  type="submit"
                  disabled={validatingManual}
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-semibold bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--accent-text)] disabled:opacity-60 transition-colors cursor-pointer shrink-0"
                >
                  {validatingManual ? (
                    <Loader2 className="w-3.5 h-3.5 animate-spin" />
                  ) : (
                    'Validar'
                  )}
                </button>
                <button
                  type="button"
                  onClick={() => setShowManualTest(false)}
                  aria-label="Fechar teste manual"
                  className="p-1.5 rounded-lg text-[var(--text-secondary)] hover:text-[var(--text-primary)] cursor-pointer"
                >
                  <X className="w-3.5 h-3.5" />
                </button>
              </form>
            )}
          </div>
        </section>
      </div>

      {/* 5 Últimos Acessos Registrados */}
      <section className="rounded-2xl bg-[var(--bg-card)] border border-[var(--border-subtle)] overflow-hidden shadow-xs">
        <div className="flex items-center justify-between px-5 py-4 border-b border-[var(--border-subtle)]">
          <div className="flex items-center gap-2.5">
            <Clock className="w-4 h-4 text-[var(--accent)]" />
            <h3 className="text-sm font-semibold text-[var(--text-primary)]">
              Últimos 5 Acessos Registrados
            </h3>
          </div>
          <button
            type="button"
            onClick={() => fetchHistory(true)}
            disabled={loadingLogs}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:border-[var(--accent)] transition-colors cursor-pointer disabled:opacity-50"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loadingLogs ? 'animate-spin' : ''}`} />
            Atualizar
          </button>
        </div>

        {loadingLogs ? (
          <div className="flex items-center justify-center py-12 text-sm text-[var(--text-secondary)] gap-2">
            <Loader2 className="w-4 h-4 animate-spin text-[var(--accent)]" />
            Carregando acessos recentes...
          </div>
        ) : recentLogs.length === 0 ? (
          <div className="py-12 text-center text-sm text-[var(--text-secondary)]">
            Nenhum registro de acesso encontrado até o momento.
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
                {recentLogs.map((log) => (
                  <tr key={log.id} className="hover:bg-[var(--bg-main)]/40 transition-colors">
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
