import { formatNumber } from '../../utils/formatters';

export default function EndpointBreakdown({ endpoints = [] }) {
  return (
    <div className="panel-glass rounded-xl p-5">
      <div className="flex items-center justify-between mb-4">
        <div>
          <h2 className="text-sm font-semibold text-white">Endpoint Health & Utilization</h2>
          <p className="text-xs text-slate-400">Request distribution, block ratio, and mean latency per route</p>
        </div>
      </div>

      {endpoints.length === 0 ? (
        <div className="py-8 text-center text-xs text-slate-500">No endpoint metrics recorded in window.</div>
      ) : (
        <div className="space-y-3">
          {endpoints.map((ep) => {
            const allowPct = ep.totalRequests > 0 ? (ep.allowedRequests / ep.totalRequests) * 100 : 100;
            return (
              <div key={ep.endpoint} className="p-3 rounded-lg bg-surface-950/70 border border-slate-800/80 space-y-2">
                <div className="flex items-center justify-between gap-2">
                  <span className="font-mono text-xs font-medium text-slate-200 truncate">{ep.endpoint}</span>
                  <div className="flex items-center gap-3 text-[11px] font-mono shrink-0">
                    <span className="text-slate-400">{formatNumber(ep.totalRequests)} reqs</span>
                    <span className="text-rose-400">{ep.blockRatePercent}% blocked</span>
                    <span className="text-cyan-300">{ep.avgLatencyMs} ms</span>
                  </div>
                </div>
                <div className="h-2 w-full rounded-full bg-rose-500/40 overflow-hidden flex">
                  <div className="h-full bg-emerald-400 transition-all" style={{ width: `${allowPct}%` }} />
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
