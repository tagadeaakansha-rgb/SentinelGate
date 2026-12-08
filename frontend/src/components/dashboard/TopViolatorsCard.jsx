import { AlertTriangle } from 'lucide-react';
import { formatNumber, formatTime } from '../../utils/formatters';

export default function TopViolatorsCard({ topClients = [] }) {
  return (
    <div className="panel-glass rounded-xl p-5">
      <div className="flex items-center justify-between mb-4">
        <div>
          <h2 className="text-sm font-semibold text-white">Top Clients & Rate-Limit Violations</h2>
          <p className="text-xs text-slate-400">Consumers ranked by 429 violations and traffic volume</p>
        </div>
        <AlertTriangle className="h-4 w-4 text-amber-400" />
      </div>

      {topClients.length === 0 ? (
        <div className="py-8 text-center text-xs text-slate-500">No client activity recorded yet.</div>
      ) : (
        <div className="space-y-2.5">
          {topClients.map((c) => (
            <div
              key={c.clientId}
              className="p-3 rounded-lg bg-surface-950/70 border border-slate-800/80 flex items-center justify-between gap-3"
            >
              <div className="min-w-0">
                <div className="font-mono text-xs font-semibold text-slate-100 truncate">{c.clientId}</div>
                <div className="text-[11px] text-slate-400 mt-0.5">
                  Last seen {formatTime(c.lastSeen)} • {formatNumber(c.totalRequests)} total
                </div>
              </div>

              <div className="text-right shrink-0">
                <div className="font-mono text-xs font-semibold text-rose-400">
                  {formatNumber(c.blockedRequests)} blocked
                </div>
                <div className="text-[11px] font-mono text-slate-400">{c.blockRatePercent}% reject rate</div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
