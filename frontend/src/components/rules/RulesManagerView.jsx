import { useState } from 'react';
import { Pencil, Plus, Power, Trash2, X } from 'lucide-react';
import { api } from '../../services/api';

const EMPTY_FORM = {
  name: '',
  endpointPattern: '/api/v1/gateway/**',
  httpMethod: '*',
  targetTier: '',
  capacity: 20,
  refillRatePerSecond: 5,
  maxConcurrentRequests: 8,
  priority: 50,
  enabled: true,
  tierScalingEnabled: true,
  description: ''
};

export default function RulesManagerView({ rules, onReload, onNotify }) {
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [saving, setSaving] = useState(false);

  const openCreate = () => {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setModalOpen(true);
  };

  const openEdit = (rule) => {
    setEditingId(rule.id);
    setForm({
      name: rule.name,
      endpointPattern: rule.endpointPattern,
      httpMethod: rule.httpMethod,
      targetTier: rule.targetTier || '',
      capacity: rule.capacity,
      refillRatePerSecond: rule.refillRatePerSecond,
      maxConcurrentRequests: rule.maxConcurrentRequests,
      priority: rule.priority,
      enabled: rule.enabled,
      tierScalingEnabled: rule.tierScalingEnabled,
      description: rule.description || ''
    });
    setModalOpen(true);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        ...form,
        targetTier: form.targetTier || null,
        capacity: Number(form.capacity),
        refillRatePerSecond: Number(form.refillRatePerSecond),
        maxConcurrentRequests: Number(form.maxConcurrentRequests),
        priority: Number(form.priority)
      };
      if (editingId) {
        await api.updateRule(editingId, payload);
        onNotify?.('Rule updated & rate limiter cache refreshed');
      } else {
        await api.createRule(payload);
        onNotify?.('New rate-limit policy created');
      }
      setModalOpen(false);
      await onReload();
    } catch (err) {
      onNotify?.(err.message, 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleToggle = async (rule) => {
    try {
      await api.toggleRule(rule.id, !rule.enabled);
      await onReload();
      onNotify?.(`Policy "${rule.name}" ${rule.enabled ? 'disabled' : 'enabled'}`);
    } catch (err) {
      onNotify?.(err.message, 'error');
    }
  };

  const handleDelete = async (rule) => {
    try {
      await api.deleteRule(rule.id);
      await onReload();
      onNotify?.(`Policy "${rule.name}" removed`);
    } catch (err) {
      onNotify?.(err.message, 'error');
    }
  };

  return (
    <div className="space-y-4">
      <div className="panel-glass rounded-xl p-4 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-sm font-semibold text-white">Token Bucket & Concurrency Policies</h2>
          <p className="text-xs text-slate-400">
            Rules are evaluated in ascending priority order and persisted in MySQL with instant cache invalidation.
          </p>
        </div>
        <button
          onClick={openCreate}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-gradient-to-r from-cyan-500 to-indigo-600 text-xs font-semibold text-white shadow-md shadow-cyan-500/20"
        >
          <Plus className="h-4 w-4" /> New Policy Rule
        </button>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {rules.map((rule) => (
          <div
            key={rule.id}
            className={`panel-glass rounded-xl p-5 space-y-3 border ${
              rule.enabled ? 'border-slate-800/90' : 'border-slate-800/40 opacity-65'
            }`}
          >
            <div className="flex items-start justify-between gap-3">
              <div>
                <div className="flex items-center gap-2">
                  <span className="text-sm font-semibold text-white">{rule.name}</span>
                  <span className="px-1.5 py-0.5 rounded bg-slate-800 text-[10px] font-mono text-slate-300">
                    P{rule.priority}
                  </span>
                </div>
                <div className="mt-1 font-mono text-xs text-cyan-300">
                  <span className="text-indigo-300 mr-1.5">{rule.httpMethod}</span>
                  {rule.endpointPattern}
                </div>
              </div>

              <div className="flex items-center gap-1.5">
                <button
                  onClick={() => handleToggle(rule)}
                  title={rule.enabled ? 'Disable rule' : 'Enable rule'}
                  className={`p-1.5 rounded-lg border transition ${
                    rule.enabled
                      ? 'bg-emerald-500/15 border-emerald-500/30 text-emerald-300'
                      : 'bg-slate-900 border-slate-700 text-slate-400'
                  }`}
                >
                  <Power className="h-3.5 w-3.5" />
                </button>
                <button
                  onClick={() => openEdit(rule)}
                  className="p-1.5 rounded-lg bg-surface-950 border border-slate-800 text-slate-400 hover:text-white"
                >
                  <Pencil className="h-3.5 w-3.5" />
                </button>
                <button
                  onClick={() => handleDelete(rule)}
                  className="p-1.5 rounded-lg bg-surface-950 border border-slate-800 text-slate-400 hover:text-rose-400"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>

            {rule.description && <p className="text-xs text-slate-400">{rule.description}</p>}

            <div className="grid grid-cols-3 gap-2 pt-1">
              <div className="p-2.5 rounded-lg bg-surface-950/80 border border-slate-800/80">
                <div className="text-[10px] text-slate-500 uppercase">Burst Capacity</div>
                <div className="font-mono text-sm font-semibold text-white mt-0.5">{rule.capacity} reqs</div>
              </div>
              <div className="p-2.5 rounded-lg bg-surface-950/80 border border-slate-800/80">
                <div className="text-[10px] text-slate-500 uppercase">Refill Rate</div>
                <div className="font-mono text-sm font-semibold text-emerald-300 mt-0.5">
                  {rule.refillRatePerSecond} /sec
                </div>
              </div>
              <div className="p-2.5 rounded-lg bg-surface-950/80 border border-slate-800/80">
                <div className="text-[10px] text-slate-500 uppercase">Max Concurrent</div>
                <div className="font-mono text-sm font-semibold text-indigo-300 mt-0.5">
                  {rule.maxConcurrentRequests} slots
                </div>
              </div>
            </div>
          </div>
        ))}
      </div>

      {modalOpen && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4">
          <form onSubmit={handleSubmit} className="panel-glass rounded-2xl max-w-lg w-full p-6 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-sm font-semibold text-white">
                {editingId ? 'Edit Rate Limit Policy' : 'Create Rate Limit Policy'}
              </h3>
              <button type="button" onClick={() => setModalOpen(false)} className="text-slate-400 hover:text-white">
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-3 text-xs">
              <div className="col-span-2">
                <label className="block text-slate-400 mb-1">Policy Name</label>
                <input
                  required
                  value={form.name}
                  onChange={(e) => setForm({ ...form, name: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white"
                  placeholder="e.g. Checkout Burst Protection"
                />
              </div>
              <div>
                <label className="block text-slate-400 mb-1">Endpoint Ant Pattern</label>
                <input
                  required
                  value={form.endpointPattern}
                  onChange={(e) => setForm({ ...form, endpointPattern: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white font-mono"
                />
              </div>
              <div>
                <label className="block text-slate-400 mb-1">HTTP Method</label>
                <select
                  value={form.httpMethod}
                  onChange={(e) => setForm({ ...form, httpMethod: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white"
                >
                  <option value="*">* (All)</option>
                  <option value="GET">GET</option>
                  <option value="POST">POST</option>
                  <option value="PUT">PUT</option>
                  <option value="DELETE">DELETE</option>
                </select>
              </div>
              <div>
                <label className="block text-slate-400 mb-1">Bucket Capacity</label>
                <input
                  type="number"
                  min={1}
                  required
                  value={form.capacity}
                  onChange={(e) => setForm({ ...form, capacity: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white font-mono"
                />
              </div>
              <div>
                <label className="block text-slate-400 mb-1">Refill Rate (tokens/sec)</label>
                <input
                  type="number"
                  step="0.1"
                  min={0.1}
                  required
                  value={form.refillRatePerSecond}
                  onChange={(e) => setForm({ ...form, refillRatePerSecond: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white font-mono"
                />
              </div>
              <div>
                <label className="block text-slate-400 mb-1">Max Concurrent</label>
                <input
                  type="number"
                  min={1}
                  required
                  value={form.maxConcurrentRequests}
                  onChange={(e) => setForm({ ...form, maxConcurrentRequests: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white font-mono"
                />
              </div>
              <div>
                <label className="block text-slate-400 mb-1">Priority (Lower = First)</label>
                <input
                  type="number"
                  min={1}
                  required
                  value={form.priority}
                  onChange={(e) => setForm({ ...form, priority: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white font-mono"
                />
              </div>
              <div className="col-span-2">
                <label className="block text-slate-400 mb-1">Description</label>
                <input
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                  className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-white"
                  placeholder="Optional operational context"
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
                {saving ? 'Saving...' : 'Save Policy'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
