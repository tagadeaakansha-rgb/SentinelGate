import { Cpu, Layers, RefreshCw } from 'lucide-react';

export default function TokenBucketGauge({ snapshot, onRefresh }) {
  const capacity = snapshot?.capacity ?? 20;
  const available = snapshot?.availableTokens ?? capacity;
  const refill = snapshot?.refillRatePerSecond ?? 5;
  const activeConc = snapshot?.activeConcurrent ?? 0;
  const maxConc = snapshot?.maxConcurrent ?? 8;

  const pct = capacity > 0 ? Math.max(0, Math.min(100, (available / capacity) * 100)) : 0;
  const barColor =
    pct > 50 ? 'from-emerald-500 to-cyan-400' : pct > 20 ? 'from-amber-500 to-yellow-400' : 'from-rose-600 to-orange-500';

  return (
    <div className="panel-glass rounded-xl p-5 space-y-5">
      <div className="flex items-start justify-between gap-2">
        <div>
          <h3 className="text-sm font-semibold text-white">Live Token Bucket & Concurrency State</h3>
          <p className="text-xs text-slate-400">
            Policy: <span className="text-cyan-300 font-medium">{snapshot?.ruleName || '—'}</span>
          </p>
        </div>
        <button
          onClick={onRefresh}
          className="p-1.5 rounded-lg bg-surface-950 border border-slate-800 text-slate-400 hover:text-white transition"
          title="Refresh bucket state"
        >
          <RefreshCw className="h-3.5 w-3.5" />
        </button>
      </div>

      {/* Animated Token Bucket Tank */}
      <div className="p-4 rounded-xl bg-surface-950/90 border border-slate-800/80 space-y-3">
        <div className="flex items-baseline justify-between">
          <span className="text-xs font-medium text-slate-400">Available Tokens</span>
          <span className="font-mono text-2xl font-bold text-white">
            {Number(available).toFixed(1)} <span className="text-sm text-slate-500">/ {capacity}</span>
          </span>
        </div>

        <div className="relative h-6 w-full rounded-lg bg-slate-900 border border-slate-800 overflow-hidden">
          <div
            className={`h-full bg-gradient-to-r ${barColor} transition-all duration-300`}
            style={{ width: `${pct}%` }}
          />
          <div className="absolute inset-0 flex items-center justify-center text-[11px] font-mono font-semibold text-white drop-shadow">
            {pct.toFixed(0)}% FULL
          </div>
        </div>

        <div className="flex items-center justify-between text-xs text-slate-400 pt-1">
          <span>Refill Rate: <strong className="text-emerald-300 font-mono">+{refill} tokens/sec</strong></span>
          <span>Engine: <strong className="text-cyan-300 font-mono">{snapshot?.engineMode || 'redis-lua'}</strong></span>
        </div>
      </div>

      {/* Concurrency Slots Meter */}
      <div className="p-4 rounded-xl bg-surface-950/90 border border-slate-800/80 space-y-2.5">
        <div className="flex items-center justify-between text-xs">
          <span className="flex items-center gap-1.5 font-medium text-slate-300">
            <Layers className="h-3.5 w-3.5 text-indigo-400" />
            Per-User Concurrency Slots
          </span>
          <span className="font-mono font-semibold text-white">
            {activeConc} / {maxConc} active
          </span>
        </div>

        <div className="grid grid-cols-10 gap-1.5">
          {Array.from({ length: Math.min(20, maxConc) }).map((_, i) => {
            const occupied = i < activeConc;
            return (
              <div
                key={i}
                className={`h-3 rounded-sm transition-all ${
                  occupied
                    ? 'bg-indigo-400 shadow-sm shadow-indigo-400/50'
                    : 'bg-slate-800/90 border border-slate-700/60'
                }`}
              />
            );
          })}
        </div>
        <div className="flex items-center gap-1.5 text-[11px] text-slate-500">
          <Cpu className="h-3 w-3" />
          Requests exceeding {maxConc} simultaneous connections receive HTTP 429 (BLOCKED_CONCURRENCY).
        </div>
      </div>
    </div>
  );
}
