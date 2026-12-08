import { ArrowUpRight, Radio } from 'lucide-react';
import { decisionBadgeMeta, formatTime } from '../../utils/formatters';

export default function LiveEventStream({ events, paused, onViewAllLogs }) {
  return (
    <div className="panel-glass rounded-xl p-5 flex flex-col h-full">
      <div className="flex items-center justify-between gap-2 mb-3">
        <div className="flex items-center gap-2">
          <Radio className={`h-4 w-4 ${paused ? 'text-amber-400' : 'text-emerald-400 animate-pulse'}`} />
          <h2 className="text-sm font-semibold text-white">Live Request Stream</h2>
        </div>
        <button
          onClick={onViewAllLogs}
          className="inline-flex items-center gap-1 text-xs text-cyan-400 hover:text-cyan-300 font-medium"
        >
          MySQL Logs <ArrowUpRight className="h-3.5 w-3.5" />
        </button>
      </div>

      <div className="flex-1 overflow-y-auto max-h-72 space-y-2 pr-1">
        {events.length === 0 ? (
          <div className="h-48 flex flex-col items-center justify-center text-center text-xs text-slate-500">
            <p>Waiting for incoming gateway traffic...</p>
            <p className="mt-1 text-slate-600">Click "Simulate Traffic Burst" above to generate live WebSocket events.</p>
          </div>
        ) : (
          events.map((ev) => {
            const badge = decisionBadgeMeta(ev.decision);
            const pct = ev.bucketCapacity > 0 ? Math.round((ev.tokensRemaining / ev.bucketCapacity) * 100) : 0;
            return (
              <div
                key={ev.requestId}
                className="p-2.5 rounded-lg bg-surface-950/75 border border-slate-800/80 hover:border-slate-700 transition flex items-center justify-between gap-3"
              >
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2">
                    <span className={`inline-flex items-center gap-1 px-1.5 py-0.5 rounded text-[10px] font-semibold border ${badge.bg}`}>
                      <span className={`h-1.5 w-1.5 rounded-full ${badge.dot}`} />
                      {badge.label}
                    </span>
                    <span className="font-mono text-[11px] font-semibold text-cyan-300">{ev.httpMethod}</span>
                    <span className="font-mono text-xs text-slate-200 truncate">{ev.endpoint}</span>
                  </div>
                  <div className="mt-1 flex items-center gap-2 text-[11px] text-slate-400">
                    <span className="font-mono text-slate-300">{ev.clientId}</span>
                    <span>•</span>
                    <span>{ev.ruleName}</span>
                    <span>•</span>
                    <span className="font-mono">{ev.latencyMs}ms</span>
                  </div>
                </div>

                <div className="shrink-0 text-right space-y-1">
                  <div className="text-[10px] font-mono text-slate-400">
                    Tokens <span className="text-slate-200">{ev.tokensRemaining}/{ev.bucketCapacity}</span>
                    <span className="mx-1 text-slate-600">|</span>
                    Conc <span className="text-cyan-300">{ev.activeConcurrent}/{ev.maxConcurrent}</span>
                  </div>
                  <div className="w-28 h-1.5 rounded-full bg-slate-800 overflow-hidden ml-auto">
                    <div
                      className={`h-full rounded-full transition-all ${pct > 30 ? 'bg-emerald-400' : pct > 0 ? 'bg-amber-400' : 'bg-rose-500'}`}
                      style={{ width: `${Math.max(4, pct)}%` }}
                    />
                  </div>
                  <div className="text-[10px] font-mono text-slate-500">{formatTime(ev.timestamp)}</div>
                </div>
              </div>
            );
          })
        )}
      </div>
    </div>
  );
}
