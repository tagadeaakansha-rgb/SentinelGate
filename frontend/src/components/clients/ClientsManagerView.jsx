import { useState } from 'react';
import { Ban, CheckCircle2, Copy, Plus, RotateCcw, Trash2, X } from 'lucide-react';
import { api } from '../../services/api';
import { formatNumber, tierBadgeClass } from '../../utils/formatters';

const EMPTY_CLIENT = {
  clientId: '',
  displayName: '',
  tier: 'FREE',
  customCapacity: '',
  customRefillRate: '',
  customMaxConcurrent: '',
  notes: ''
};

export default function ClientsManagerView({ clients, onReload, onNotify }) {
  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState(EMPTY_CLIENT);
  const [saving, setSaving] = useState(false);

  const handleCreate = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await api.createClient({
        clientId: form.clientId.trim(),
        displayName: form.displayName.trim(),
        tier: form.tier,
        customCapacity: form.customCapacity ? Number(form.customCapacity) : null,
        customRefillRate: form.customRefillRate ? Number(form.customRefillRate) : null,
        customMaxConcurrent: form.customMaxConcurrent ? Number(form.customMaxConcurrent) : null,
        notes: form.notes
      });
      setModalOpen(false);
      setForm(EMPTY_CLIENT);
      await onReload();
      onNotify?.('API client registered');
    } catch (err) {
      onNotify?.(err.message, 'error');
    } finally {
      setSaving(false);
    }
  };

  const toggleStatus = async (c) => {
    try {
      await api.setClientStatus(c.id, !c.active);
      await onReload();
      onNotify?.(`Client "${c.clientId}" ${c.active ? 'suspended' : 'reactivated'}`);
    } catch (err) {
      onNotify?.(err.message, 'error');
    }
  };

  const resetQuota = async (c) => {
    try {
      await api.resetClientQuota(c.id);
      onNotify?.(`Token bucket & concurrency counters reset for ${c.clientId}`);
    } catch (err) {
      onNotify?.(err.message, 'error');
    }
  };

  const removeClient = async (c) => {
    try {
      await api.deleteClient(c.id);
      await onReload();
      onNotify?.(`Client "${c.clientId}" deleted`);
    } catch (err) {
      onNotify?.(err.message, 'error');
    }
  };

  const copyKey = (key) => {
    navigator.clipboard?.writeText(key);
    onNotify?.('API key copied to clipboard');
  };

  return (
    <div className="space-y-4">
      <div className="panel-glass rounded-xl p-4 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-sm font-semibold text-white">API Consumers & Quota Overrides</h2>
          <p className="text-xs text-slate-400">
            Manage API keys, subscription tiers (FREE 1x, PRO 2.5x, ENTERPRISE 5x), suspensions, and live Redis quota resets.
          </p>
        </div>
        <button
          onClick={() => setModalOpen(true)}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-gradient-to-r from-cyan-500 to-indigo-600 text-xs font-semibold text-white shadow-md shadow-cyan-500/20"
        >
          <Plus className="h-4 w-4" /> Register API Client
        </button>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        {clients.map((c) => (
          <div key={c.id} className="panel-glass rounded-xl p-5 space-y-3">
            <div className="flex items-start justify-between gap-3">
              <div>
                <div className="flex items-center gap-2">
                  <span className="text-sm font-semibold text-white">{c.displayName}</span>
                  <span className={`px-2 py-0.5 rounded text-[10px] font-semibold border ${tierBadgeClass(c.tier)}`}>
                    {c.tier}
                  </span>
                  {!c.active && (
                    <span className="px-2 py-0.5 rounded text-[10px] font-semibold bg-rose-500/15 text-rose-300 border border-rose-500/30">
                      SUSPENDED
                    </span>
                  )}
                </div>
                <div className="text-xs font-mono text-slate-400 mt-0.5">{c.clientId}</div>
              </div>

              <div className="flex items-center gap-1.5">
                <button
                  onClick={() => resetQuota(c)}
                  title="Reset Token Bucket & Concurrency"
                  className="p-1.5 rounded-lg bg-surface-950 border border-slate-800 text-slate-400 hover:text-cyan-300"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                </button>
                <button
                  onClick={() => toggleStatus(c)}
                  title={c.active ? 'Suspend client' : 'Activate client'}
                  className={`p-1.5 rounded-lg border ${
                    c.active
                      ? 'bg-surface-950 border-slate-800 text-slate-400 hover:text-amber-300'
                      : 'bg-emerald-500/15 border-emerald-500/30 text-emerald-300'
                  }`}
                >
                  {c.active ? <Ban className="h-3.5 w-3.5" /> : <CheckCircle2 className="h-3.5 w-3.5" />}
                </button>
                <button
                  onClick={() => removeClient(c)}
                  title="Delete client"
                  className="p-1.5 rounded-lg bg-surface-950 border border-slate-800 text-slate-400 hover:text-rose-400"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>

            <div className="flex items-center justify-between gap-2 px-3 py-2 rounded-lg bg-surface-950/90 border border-slate-800/80 text-xs font-mono">
              <span className="text-slate-300 truncate">{c.apiKey}</span>
              <button onClick={() => copyKey(c.apiKey)} className="text-cyan-400 hover:text-cyan-300 shrink-0">
                <Copy className="h-3.5 w-3.5" />
              </button>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-slate-400 pt-1">
              <div className="font-mono">
                Lifetime: <strong className="text-slate-200">{formatNumber(c.totalRequests)}</strong> reqs •{' '}
                <strong className="text-rose-400">{formatNumber(c.blockedRequests)}</strong> blocked
              </div>
              {c.customCapacity && (
                <span className="text-[11px] font-mono text-cyan-300">
                  Override: {c.customCapacity} cap / {c.customRefillRate}/s / {c.customMaxConcurrent} conc
                </span>
              )}
            </div>
          </div>
        ))}
      </div>

      {modalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4">
          <form onSubmit={handleCreate} className="panel-glass rounded-2xl max-w-lg w-full p-6 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-semibold text-white">Register New API Client</h3>
              <button type="button" onClick={() => setModalOpen(false)} className="text-slate-400 hover:text-white">
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-3 text-xs">
              <div>
                <label className="block text-slate-400 mb-1">Client ID</label>
                <input
                  required
                  value={form.clientId}
                  onChange={(e) => setForm({ ...form, clientId: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white font-mono"
                  placeholder="partner-service-01"
                />
              </div>
              <div>
                <label className="block text-slate-400 mb-1">Display Name</label>
                <input
                  required
                  value={form.displayName}
                  onChange={(e) => setForm({ ...form, displayName: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white"
                  placeholder="Partner Analytics Service"
                />
              </div>
              <div className="col-span-2">
                <label className="block text-slate-400 mb-1">Subscription Tier</label>
                <select
                  value={form.tier}
                  onChange={(e) => setForm({ ...form, tier: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white"
                >
                  <option value="FREE">FREE (1.0x Base Quota)</option>
                  <option value="PRO">PRO (2.5x Multiplier)</option>
                  <option value="ENTERPRISE">ENTERPRISE (5.0x Multiplier)</option>
                </select>
              </div>
              <div>
                <label className="block text-slate-400 mb-1">Custom Capacity (optional)</label>
                <input
                  type="number"
                  min={1}
                  value={form.customCapacity}
                  onChange={(e) => setForm({ ...form, customCapacity: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white font-mono"
                />
              </div>
              <div>
                <label className="block text-slate-400 mb-1">Custom Refill/s (optional)</label>
                <input
                  type="number"
                  step="0.1"
                  min={0.1}
                  value={form.customRefillRate}
                  onChange={(e) => setForm({ ...form, customRefillRate: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white font-mono"
                />
              </div>
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setModalOpen(false)}
                className="px-3.5 py-2 rounded-lg bg-surface-950 border border-slate-800 text-xs text-slate-300"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={saving}
                className="px-4 py-2 rounded-lg bg-gradient-to-r from-cyan-500 to-indigo-600 text-xs font-semibold text-white"
              >
                {saving ? 'Registering...' : 'Create Client'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
