import { useCallback, useEffect, useState } from 'react';
import { Flame, Play, RotateCcw, Send, ShieldAlert } from 'lucide-react';
import { api } from '../../services/api';
import TokenBucketGauge from './TokenBucketGauge';

const GATEWAY_ENDPOINTS = [
  { label: 'GET /api/v1/gateway/orders', endpoint: '/api/v1/gateway/orders', method: 'GET' },
  { label: 'POST /api/v1/gateway/orders', endpoint: '/api/v1/gateway/orders', method: 'POST' },
  { label: 'POST /api/v1/gateway/payments (Strict)', endpoint: '/api/v1/gateway/payments', method: 'POST' },
  { label: 'GET /api/v1/gateway/analytics (Low Conc)', endpoint: '/api/v1/gateway/analytics', method: 'GET' },
  { label: 'GET /api/v1/gateway/users', endpoint: '/api/v1/gateway/users', method: 'GET' }
];

export default function TrafficSimulator({ clients, onTrafficGenerated }) {
  const [selectedClientId, setSelectedClientId] = useState('acme-mobile-app');
  const [selectedRouteIdx, setSelectedRouteIdx] = useState(0);
  const [burstCount, setBurstCount] = useState(12);
  const [parallelMode, setParallelMode] = useState(true);
  const [delayMs, setDelayMs] = useState(250);
  const [running, setRunning] = useState(false);
  const [results, setResults] = useState([]);
  const [bucketSnapshot, setBucketSnapshot] = useState(null);

  const selectedClient = clients.find((c) => c.clientId === selectedClientId) || clients[0];
  const selectedRoute = GATEWAY_ENDPOINTS[selectedRouteIdx];

  const refreshBucket = useCallback(async () => {
    try {
      const snap = await api.getBucketState({
        clientId: selectedClient?.clientId || selectedClientId,
        apiKey: selectedClient?.apiKey,
        endpoint: selectedRoute.endpoint,
        method: selectedRoute.method
      });
      setBucketSnapshot(snap);
    } catch {
      // ignore transient error
    }
  }, [selectedClient, selectedClientId, selectedRoute]);

  useEffect(() => {
    refreshBucket();
    const timer = setInterval(refreshBucket, 1200);
    return () => clearInterval(timer);
  }, [refreshBucket]);

  const executeSingle = async () => {
    setRunning(true);
    try {
      const res = await api.invokeGateway({
        endpoint: selectedRoute.endpoint,
        method: selectedRoute.method,
        apiKey: selectedClient?.apiKey,
        clientId: selectedClient?.clientId || selectedClientId,
        delayMs
      });
      setResults((prev) => [{ id: crypto.randomUUID(), ...res, ts: new Date().toLocaleTimeString() }, ...prev].slice(0, 40));
      await refreshBucket();
      onTrafficGenerated?.();
    } finally {
      setRunning(false);
    }
  };

  const executeBurst = async () => {
    setRunning(true);
    try {
      if (parallelMode) {
        const calls = Array.from({ length: burstCount }).map(() =>
          api.invokeGateway({
            endpoint: selectedRoute.endpoint,
            method: selectedRoute.method,
            apiKey: selectedClient?.apiKey,
            clientId: selectedClient?.clientId || selectedClientId,
            delayMs
          })
        );
        const batch = await Promise.all(calls);
        const stamped = batch.map((r) => ({ id: crypto.randomUUID(), ...r, ts: new Date().toLocaleTimeString() }));
        setResults((prev) => [...stamped, ...prev].slice(0, 40));
      } else {
        for (let i = 0; i < burstCount; i++) {
          const r = await api.invokeGateway({
            endpoint: selectedRoute.endpoint,
            method: selectedRoute.method,
            apiKey: selectedClient?.apiKey,
            clientId: selectedClient?.clientId || selectedClientId,
            delayMs: 0
          });
          setResults((prev) => [{ id: crypto.randomUUID(), ...r, ts: new Date().toLocaleTimeString() }, ...prev].slice(0, 40));
        }
      }
      await refreshBucket();
      onTrafficGenerated?.();
    } finally {
      setRunning(false);
    }
  };

  const handleResetBucket = async () => {
    if (!selectedClient) return;
    await api.resetClientQuota(selectedClient.id);
    await refreshBucket();
  };

  const allowedCount = results.filter((r) => r.status >= 200 && r.status < 300).length;
  const blockedCount = results.filter((r) => r.status === 429 || r.status === 403).length;

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        {/* Controls */}
        <div className="lg:col-span-7 panel-glass rounded-xl p-5 space-y-5">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-sm font-semibold text-white">Interactive Gateway Traffic Simulator</h2>
              <p className="text-xs text-slate-400">
                Dispatch real HTTP requests to protected endpoints and inspect Token Bucket & Concurrency behavior
              </p>
            </div>
            {selectedClient && (
              <button
                onClick={handleResetBucket}
                className="inline-flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg bg-surface-950 border border-slate-800 text-xs text-slate-300 hover:text-white transition"
              >
                <RotateCcw className="h-3.5 w-3.5" /> Reset Client Bucket
              </button>
            )}
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1.5">API Client Identity</label>
              <select
                value={selectedClientId}
                onChange={(e) => setSelectedClientId(e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-xs text-slate-100 focus:outline-none focus:border-cyan-500"
              >
                {clients.map((c) => (
                  <option key={c.id} value={c.clientId}>
                    {c.displayName} ({c.tier}) — {c.clientId}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1.5">Target Gateway Endpoint</label>
              <select
                value={selectedRouteIdx}
                onChange={(e) => setSelectedRouteIdx(Number(e.target.value))}
                className="w-full px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-xs text-slate-100 focus:outline-none focus:border-cyan-500"
              >
                {GATEWAY_ENDPOINTS.map((ep, idx) => (
                  <option key={ep.label} value={idx}>
                    {ep.label}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1.5">
                Burst Requests ({burstCount})
              </label>
              <input
                type="range"
                min={2}
                max={40}
                value={burstCount}
                onChange={(e) => setBurstCount(Number(e.target.value))}
                className="w-full accent-cyan-400"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1.5">
                Simulated Work Delay ({delayMs} ms)
              </label>
              <input
                type="range"
                min={0}
                max={1000}
                step={50}
                value={delayMs}
                onChange={(e) => setDelayMs(Number(e.target.value))}
                className="w-full accent-indigo-400"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-400 mb-1.5">Dispatch Mode</label>
              <div className="flex rounded-lg bg-surface-950 p-1 border border-slate-800">
                <button
                  onClick={() => setParallelMode(true)}
                  className={`flex-1 py-1 rounded text-xs font-medium ${
                    parallelMode ? 'bg-indigo-500/25 text-indigo-300' : 'text-slate-400'
                  }`}
                >
                  Parallel
                </button>
                <button
                  onClick={() => setParallelMode(false)}
                  className={`flex-1 py-1 rounded text-xs font-medium ${
                    !parallelMode ? 'bg-cyan-500/25 text-cyan-300' : 'text-slate-400'
                  }`}
                >
                  Sequential
                </button>
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-3 pt-1">
            <button
              onClick={executeSingle}
              disabled={running}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-surface-800 hover:bg-slate-700 border border-slate-700 text-xs font-semibold text-white transition disabled:opacity-50"
            >
              <Send className="h-3.5 w-3.5 text-cyan-400" /> Send 1 Request
            </button>

            <button
              onClick={executeBurst}
              disabled={running}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-gradient-to-r from-cyan-500 to-indigo-600 hover:from-cyan-400 hover:to-indigo-500 text-xs font-semibold text-white shadow-lg shadow-cyan-500/20 transition disabled:opacity-50"
            >
              {parallelMode ? <Flame className="h-3.5 w-3.5" /> : <Play className="h-3.5 w-3.5" />}
              {running ? 'Dispatching...' : `Launch ${burstCount} ${parallelMode ? 'Concurrent' : 'Sequential'} Requests`}
            </button>

            {results.length > 0 && (
              <div className="ml-auto flex items-center gap-3 text-xs font-mono">
                <span className="text-emerald-400">200 OK: {allowedCount}</span>
                <span className="text-rose-400">429/403 Blocked: {blockedCount}</span>
              </div>
            )}
          </div>
        </div>

        {/* Live Gauge */}
        <div className="lg:col-span-5">
          <TokenBucketGauge snapshot={bucketSnapshot} onRefresh={refreshBucket} />
        </div>
      </div>

      {/* Response Header Inspector */}
      <div className="panel-glass rounded-xl p-5">
        <div className="flex items-center justify-between mb-3">
          <h3 className="text-sm font-semibold text-white">HTTP Response & Rate-Limit Header Inspector</h3>
          {results.length > 0 && (
            <button onClick={() => setResults([])} className="text-xs text-slate-400 hover:text-slate-200">
              Clear history
            </button>
          )}
        </div>

        {results.length === 0 ? (
          <div className="py-10 text-center text-xs text-slate-500">
            Execute a request or burst above to inspect live <code className="text-cyan-400">X-RateLimit-*</code> and{' '}
            <code className="text-indigo-400">X-Concurrent-*</code> response headers.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="border-b border-slate-800 text-slate-400">
                  <th className="py-2 pr-3 font-medium">Time</th>
                  <th className="py-2 pr-3 font-medium">Status</th>
                  <th className="py-2 pr-3 font-medium">Decision / Message</th>
                  <th className="py-2 pr-3 font-medium">Remaining</th>
                  <th className="py-2 pr-3 font-medium">Concurrency</th>
                  <th className="py-2 pr-3 font-medium">Retry-After</th>
                  <th className="py-2 font-medium text-right">Latency</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/60 font-mono">
                {results.map((r) => (
                  <tr key={r.id} className="hover:bg-slate-800/30">
                    <td className="py-2 pr-3 text-slate-400">{r.ts}</td>
                    <td className="py-2 pr-3">
                      <span
                        className={`px-2 py-0.5 rounded text-[11px] font-semibold ${
                          r.ok
                            ? 'bg-emerald-500/15 text-emerald-300 border border-emerald-500/30'
                            : 'bg-rose-500/15 text-rose-300 border border-rose-500/30'
                        }`}
                      >
                        {r.status}
                      </span>
                    </td>
                    <td className="py-2 pr-3 font-sans text-slate-200">
                      {r.ok ? (
                        r.body?.message || 'Allowed'
                      ) : (
                        <span className="inline-flex items-center gap-1 text-rose-300">
                          <ShieldAlert className="h-3.5 w-3.5 shrink-0" />
                          {r.body?.error}: {r.body?.message}
                        </span>
                      )}
                    </td>
                    <td className="py-2 pr-3 text-cyan-300">
                      {r.headers.remaining ?? '—'} / {r.headers.limit ?? '—'}
                    </td>
                    <td className="py-2 pr-3 text-indigo-300">
                      {r.headers.concurrentActive ?? '—'} / {r.headers.concurrentLimit ?? '—'}
                    </td>
                    <td className="py-2 pr-3 text-amber-300">{r.headers.retryAfter ? `${r.headers.retryAfter}s` : '—'}</td>
                    <td className="py-2 text-right text-slate-300">{r.elapsedMs} ms</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
