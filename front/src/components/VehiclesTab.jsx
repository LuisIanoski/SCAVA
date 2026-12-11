import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Car,
  Loader2,
  Pencil,
  Plus,
  Search,
  Trash2,
  X,
  AlertTriangle,
} from 'lucide-react';
import { scavaApi } from '../services/api';
import { PlateBadge } from './PlateBadge';
import { VehicleAuthBadge } from './StatusBadge';

export function VehiclesTab({ addToast }) {
  const [vehicles, setVehicles] = useState([]);
  const [loading, setLoading] = useState(true);
  const [searchQuery, setSearchQuery] = useState('');

  // Create form state
  const [placa, setPlaca] = useState('');
  const [proprietario, setProprietario] = useState('');
  const [unidade, setUnidade] = useState('');
  const [autorizado, setAutorizado] = useState(true);
  const [creating, setCreating] = useState(false);

  // Row action loading state
  const [togglingId, setTogglingId] = useState(null);

  // Edit modal state
  const [editingVehicle, setEditingVehicle] = useState(null);
  const [editForm, setEditForm] = useState({
    placa: '',
    proprietario: '',
    unidade: '',
    autorizado: true,
  });
  const [savingEdit, setSavingEdit] = useState(false);

  // Delete confirmation modal state
  const [deletingVehicle, setDeletingVehicle] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const fetchVehicles = useCallback(async () => {
    setLoading(true);
    try {
      const data = await scavaApi.listarVeiculos();
      setVehicles(Array.isArray(data) ? data : []);
    } catch (err) {
      addToast({
        type: 'error',
        title: 'Erro ao listar veículos',
        message: err.message,
      });
    } finally {
      setLoading(false);
    }
  }, [addToast]);

  useEffect(() => {
    fetchVehicles();
  }, [fetchVehicles]);

  const filteredVehicles = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return vehicles;
    return vehicles.filter((v) => {
      const p = String(v.placa || '').toLowerCase();
      const prop = String(v.proprietario || '').toLowerCase();
      const un = String(v.unidade || '').toLowerCase();
      return p.includes(q) || prop.includes(q) || un.includes(q);
    });
  }, [vehicles, searchQuery]);

  async function handleCreate(e) {
    e.preventDefault();
    if (!placa.trim() || !proprietario.trim()) {
      addToast({
        type: 'error',
        title: 'Campos obrigatórios',
        message: 'Informe a placa e o proprietário do veículo.',
      });
      return;
    }

    setCreating(true);
    try {
      await scavaApi.cadastrarVeiculo({
        placa,
        proprietario,
        unidade,
        autorizado,
      });
      addToast({
        type: 'success',
        title: 'Veículo cadastrado',
        message: `Placa ${placa.trim().toUpperCase()} adicionada com sucesso.`,
      });
      setPlaca('');
      setProprietario('');
      setUnidade('');
      setAutorizado(true);
      await fetchVehicles();
    } catch (err) {
      addToast({
        type: 'error',
        title: err.status === 409 ? 'Placa já cadastrada' : 'Erro ao cadastrar',
        message: err.message,
      });
    } finally {
      setCreating(false);
    }
  }

  async function handleToggleAuthorization(vehicle) {
    setTogglingId(vehicle.id);
    const nextState = !vehicle.autorizado;
    try {
      await scavaApi.alternarAutorizacao(vehicle.id, nextState);
      setVehicles((prev) =>
        prev.map((v) =>
          v.id === vehicle.id ? { ...v, autorizado: nextState } : v
        )
      );
      addToast({
        type: 'success',
        title: 'Autorização atualizada',
        message: `${vehicle.placa} agora está ${nextState ? 'Ativo' : 'Bloqueado'}.`,
      });
    } catch (err) {
      addToast({
        type: 'error',
        title: 'Erro ao alterar autorização',
        message: err.message,
      });
    } finally {
      setTogglingId(null);
    }
  }

  function openEditModal(vehicle) {
    setEditingVehicle(vehicle);
    setEditForm({
      placa: String(vehicle.placa || '').toUpperCase(),
      proprietario: vehicle.proprietario || '',
      unidade: vehicle.unidade || '',
      autorizado: Boolean(vehicle.autorizado),
    });
  }

  async function handleSaveEdit(e) {
    e.preventDefault();
    if (!editForm.placa.trim() || !editForm.proprietario.trim()) {
      addToast({
        type: 'error',
        title: 'Campos obrigatórios',
        message: 'Placa e proprietário não podem ficar vazios.',
      });
      return;
    }

    setSavingEdit(true);
    try {
      await scavaApi.atualizarVeiculo(editingVehicle.id, editForm);
      addToast({
        type: 'success',
        title: 'Veículo atualizado',
        message: `Dados de ${editForm.placa.trim().toUpperCase()} salvos.`,
      });
      setEditingVehicle(null);
      await fetchVehicles();
    } catch (err) {
      addToast({
        type: 'error',
        title: err.status === 409 ? 'Conflito de placa' : 'Erro ao atualizar',
        message: err.message,
      });
    } finally {
      setSavingEdit(false);
    }
  }

  async function handleConfirmDelete() {
    if (!deletingVehicle) return;
    setDeleting(true);
    try {
      await scavaApi.excluirVeiculo(deletingVehicle.id);
      addToast({
        type: 'success',
        title: 'Veículo excluído',
        message: `Placa ${deletingVehicle.placa} removida do sistema.`,
      });
      setDeletingVehicle(null);
      await fetchVehicles();
    } catch (err) {
      addToast({
        type: 'error',
        title: 'Erro ao excluir',
        message: err.message,
      });
    } finally {
      setDeleting(false);
    }
  }

  return (
    <div className="space-y-6">
      {/* Compact Create Form */}
      <section className="rounded-2xl bg-[var(--bg-card)] border border-[var(--border-subtle)] p-5 shadow-xs">
        <div className="flex items-center gap-2 mb-4">
          <Car className="w-4 h-4 text-[var(--accent)]" />
          <h2 className="text-sm font-semibold text-[var(--text-primary)]">
            Cadastrar Novo Veículo
          </h2>
        </div>

        <form
          onSubmit={handleCreate}
          className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-12 gap-3 items-end"
        >
          <div className="lg:col-span-2">
            <label
              htmlFor="cad-placa"
              className="block text-xs font-medium text-[var(--text-secondary)] mb-1"
            >
              Placa *
            </label>
            <input
              id="cad-placa"
              type="text"
              required
              maxLength={10}
              value={placa}
              onChange={(e) => setPlaca(e.target.value.toUpperCase())}
              placeholder="ABC1D23"
              className="w-full font-mono-plate uppercase px-3 py-2 rounded-lg text-sm bg-[var(--bg-main)] border border-[var(--border-subtle)] text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-[var(--accent)]"
            />
          </div>

          <div className="lg:col-span-4">
            <label
              htmlFor="cad-proprietario"
              className="block text-xs font-medium text-[var(--text-secondary)] mb-1"
            >
              Proprietário *
            </label>
            <input
              id="cad-proprietario"
              type="text"
              required
              value={proprietario}
              onChange={(e) => setProprietario(e.target.value)}
              placeholder="Nome completo"
              className="w-full px-3 py-2 rounded-lg text-sm bg-[var(--bg-main)] border border-[var(--border-subtle)] text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-[var(--accent)]"
            />
          </div>

          <div className="lg:col-span-2">
            <label
              htmlFor="cad-unidade"
              className="block text-xs font-medium text-[var(--text-secondary)] mb-1"
            >
              Unidade
            </label>
            <input
              id="cad-unidade"
              type="text"
              value={unidade}
              onChange={(e) => setUnidade(e.target.value)}
              placeholder="Ex: Apt 102"
              className="w-full px-3 py-2 rounded-lg text-sm bg-[var(--bg-main)] border border-[var(--border-subtle)] text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-[var(--accent)]"
            />
          </div>

          <div className="lg:col-span-2 flex items-center h-[38px]">
            <label className="inline-flex items-center gap-2 text-sm text-[var(--text-primary)] cursor-pointer select-none">
              <input
                type="checkbox"
                checked={autorizado}
                onChange={(e) => setAutorizado(e.target.checked)}
                className="w-4 h-4 rounded accent-[var(--accent)] cursor-pointer"
              />
              <span>Autorizado</span>
            </label>
          </div>

          <div className="lg:col-span-2">
            <button
              type="submit"
              disabled={creating}
              className="w-full inline-flex items-center justify-center gap-1.5 px-4 py-2 rounded-lg text-sm font-semibold bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--accent-text)] disabled:opacity-60 transition-colors cursor-pointer"
            >
              {creating ? (
                <Loader2 className="w-4 h-4 animate-spin" />
              ) : (
                <Plus className="w-4 h-4" />
              )}
              Cadastrar
            </button>
          </div>
        </form>
      </section>

      {/* Vehicles Table */}
      <section className="rounded-2xl bg-[var(--bg-card)] border border-[var(--border-subtle)] overflow-hidden shadow-xs">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 px-5 py-4 border-b border-[var(--border-subtle)]">
          <div>
            <h3 className="text-sm font-semibold text-[var(--text-primary)]">
              Veículos Cadastrados
            </h3>
            <p className="text-xs text-[var(--text-secondary)]">
              {filteredVehicles.length}{' '}
              {filteredVehicles.length === 1 ? 'veículo' : 'veículos'} exibidos
            </p>
          </div>

          <div className="relative w-full sm:w-72">
            <Search className="w-4 h-4 text-[var(--text-secondary)] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Buscar por placa ou proprietário..."
              className="w-full pl-9 pr-8 py-2 rounded-lg text-sm bg-[var(--bg-main)] border border-[var(--border-subtle)] text-[var(--text-primary)] placeholder:text-[var(--text-secondary)] focus:outline-none focus:ring-2 focus:ring-[var(--accent)]"
            />
            {searchQuery && (
              <button
                type="button"
                onClick={() => setSearchQuery('')}
                className="absolute right-2.5 top-1/2 -translate-y-1/2 text-[var(--text-secondary)] hover:text-[var(--text-primary)] cursor-pointer"
                aria-label="Limpar busca"
              >
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>
        </div>

        {loading ? (
          <div className="flex items-center justify-center py-14 text-sm text-[var(--text-secondary)] gap-2">
            <Loader2 className="w-4 h-4 animate-spin text-[var(--accent)]" />
            Carregando veículos...
          </div>
        ) : filteredVehicles.length === 0 ? (
          <div className="py-14 text-center text-sm text-[var(--text-secondary)]">
            {searchQuery
              ? 'Nenhum veículo corresponde à sua busca.'
              : 'Nenhum veículo cadastrado no sistema.'}
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-sm">
              <thead>
                <tr className="border-b border-[var(--border-subtle)] text-xs uppercase tracking-wider text-[var(--text-secondary)] bg-[var(--bg-main)]/50">
                  <th className="py-3 px-5 font-semibold">Placa</th>
                  <th className="py-3 px-5 font-semibold">Proprietário</th>
                  <th className="py-3 px-5 font-semibold">Unidade</th>
                  <th className="py-3 px-5 font-semibold">Status</th>
                  <th className="py-3 px-5 font-semibold text-right">Ações</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[var(--border-subtle)]">
                {filteredVehicles.map((v) => {
                  const isToggling = togglingId === v.id;
                  return (
                    <tr
                      key={v.id}
                      className="hover:bg-[var(--bg-main)]/40 transition-colors"
                    >
                      <td className="py-3.5 px-5 whitespace-nowrap">
                        <PlateBadge plate={v.placa} size="sm" />
                      </td>
                      <td className="py-3.5 px-5 font-medium text-[var(--text-primary)]">
                        {v.proprietario}
                      </td>
                      <td className="py-3.5 px-5 text-[var(--text-secondary)]">
                        {v.unidade || '—'}
                      </td>
                      <td className="py-3.5 px-5 whitespace-nowrap">
                        <VehicleAuthBadge authorized={v.autorizado} />
                      </td>
                      <td className="py-3.5 px-5 whitespace-nowrap text-right">
                        <div className="inline-flex items-center justify-end gap-2">
                          {/* Switch Autorização */}
                          <button
                            type="button"
                            role="switch"
                            aria-checked={Boolean(v.autorizado)}
                            aria-label={`Alternar autorização de ${v.placa}`}
                            disabled={isToggling}
                            onClick={() => handleToggleAuthorization(v)}
                            title={
                              v.autorizado
                                ? 'Bloquear veículo'
                                : 'Autorizar veículo'
                            }
                            className={`relative inline-flex h-6 w-11 shrink-0 items-center rounded-full border transition-colors cursor-pointer disabled:opacity-50 ${
                              v.autorizado
                                ? 'bg-[#16A34A] border-[#16A34A]'
                                : 'bg-[var(--bg-main)] border-[var(--border-subtle)]'
                            }`}
                          >
                            <span
                              className={`inline-block h-4 w-4 transform rounded-full bg-white shadow-xs transition-transform ${
                                v.autorizado ? 'translate-x-6' : 'translate-x-1'
                              }`}
                            />
                          </button>

                          {/* Editar */}
                          <button
                            type="button"
                            onClick={() => openEditModal(v)}
                            title="Editar veículo"
                            aria-label={`Editar ${v.placa}`}
                            className="p-2 rounded-lg border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--accent)] hover:border-[var(--accent)] transition-colors cursor-pointer"
                          >
                            <Pencil className="w-4 h-4" />
                          </button>

                          {/* Excluir */}
                          <button
                            type="button"
                            onClick={() => setDeletingVehicle(v)}
                            title="Excluir veículo"
                            aria-label={`Excluir ${v.placa}`}
                            className="p-2 rounded-lg border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[#DC2626] hover:border-[#DC2626] transition-colors cursor-pointer"
                          >
                            <Trash2 className="w-4 h-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {/* Edit Modal */}
      {editingVehicle && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-xs"
          role="dialog"
          aria-modal="true"
          aria-labelledby="edit-modal-title"
        >
          <div className="w-full max-w-md rounded-2xl bg-[var(--bg-card)] border border-[var(--border-subtle)] p-6 shadow-xl">
            <div className="flex items-center justify-between mb-4">
              <h3
                id="edit-modal-title"
                className="text-base font-bold text-[var(--text-primary)]"
              >
                Editar Veículo
              </h3>
              <button
                type="button"
                onClick={() => setEditingVehicle(null)}
                className="text-[var(--text-secondary)] hover:text-[var(--text-primary)] p-1 rounded cursor-pointer"
                aria-label="Fechar modal"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSaveEdit} className="space-y-4">
              <div>
                <label className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
                  Placa *
                </label>
                <input
                  type="text"
                  required
                  maxLength={10}
                  value={editForm.placa}
                  onChange={(e) =>
                    setEditForm((prev) => ({
                      ...prev,
                      placa: e.target.value.toUpperCase(),
                    }))
                  }
                  className="w-full font-mono-plate uppercase px-3 py-2 rounded-lg text-sm bg-[var(--bg-main)] border border-[var(--border-subtle)] text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-[var(--accent)]"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
                  Proprietário *
                </label>
                <input
                  type="text"
                  required
                  value={editForm.proprietario}
                  onChange={(e) =>
                    setEditForm((prev) => ({
                      ...prev,
                      proprietario: e.target.value,
                    }))
                  }
                  className="w-full px-3 py-2 rounded-lg text-sm bg-[var(--bg-main)] border border-[var(--border-subtle)] text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-[var(--accent)]"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
                  Unidade
                </label>
                <input
                  type="text"
                  value={editForm.unidade}
                  onChange={(e) =>
                    setEditForm((prev) => ({ ...prev, unidade: e.target.value }))
                  }
                  placeholder="Ex: Apt 102"
                  className="w-full px-3 py-2 rounded-lg text-sm bg-[var(--bg-main)] border border-[var(--border-subtle)] text-[var(--text-primary)] focus:outline-none focus:ring-2 focus:ring-[var(--accent)]"
                />
              </div>

              <label className="inline-flex items-center gap-2 text-sm text-[var(--text-primary)] cursor-pointer select-none">
                <input
                  type="checkbox"
                  checked={editForm.autorizado}
                  onChange={(e) =>
                    setEditForm((prev) => ({
                      ...prev,
                      autorizado: e.target.checked,
                    }))
                  }
                  className="w-4 h-4 rounded accent-[var(--accent)] cursor-pointer"
                />
                <span>Veículo autorizado</span>
              </label>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setEditingVehicle(null)}
                  className="px-4 py-2 rounded-lg text-sm font-medium border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] cursor-pointer"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={savingEdit}
                  className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-sm font-semibold bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--accent-text)] disabled:opacity-60 cursor-pointer"
                >
                  {savingEdit && <Loader2 className="w-4 h-4 animate-spin" />}
                  Salvar Alterações
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Delete Confirmation Modal */}
      {deletingVehicle && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-xs"
          role="dialog"
          aria-modal="true"
          aria-labelledby="delete-modal-title"
        >
          <div className="w-full max-w-sm rounded-2xl bg-[var(--bg-card)] border border-[var(--border-subtle)] p-6 shadow-xl">
            <div className="flex items-start gap-3 mb-4">
              <div className="w-10 h-10 rounded-full bg-[#DC2626]/15 text-[#DC2626] flex items-center justify-center shrink-0">
                <AlertTriangle className="w-5 h-5" />
              </div>
              <div>
                <h3
                  id="delete-modal-title"
                  className="text-base font-bold text-[var(--text-primary)]"
                >
                  Excluir Veículo
                </h3>
                <p className="text-sm text-[var(--text-secondary)] mt-1">
                  Tem certeza que deseja remover o veículo{' '}
                  <span className="font-mono-plate font-bold text-[var(--text-primary)]">
                    {deletingVehicle.placa}
                  </span>{' '}
                  ({deletingVehicle.proprietario})? Esta ação não pode ser desfeita.
                </p>
              </div>
            </div>

            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setDeletingVehicle(null)}
                className="px-4 py-2 rounded-lg text-sm font-medium border border-[var(--border-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)] cursor-pointer"
              >
                Cancelar
              </button>
              <button
                type="button"
                disabled={deleting}
                onClick={handleConfirmDelete}
                className="inline-flex items-center gap-1.5 px-4 py-2 rounded-lg text-sm font-semibold bg-[#DC2626] hover:bg-[#B91C1C] text-white disabled:opacity-60 cursor-pointer"
              >
                {deleting && <Loader2 className="w-4 h-4 animate-spin" />}
                Excluir
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
