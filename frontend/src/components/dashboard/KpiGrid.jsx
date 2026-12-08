import { Activity, CheckCircle2, Clock, ShieldBan } from 'lucide-react';
import { formatNumber } from '../../utils/formatters';

export default function KpiGrid({ summary, liveInFlight }) {
  const total = summary?.totalRequests ?? 0;
  const allowed = summary?.allowedRequests ?? 0;
  const blocked =
    (summary?.blockedRateLimitRequests ?? 0) +
    (summary?.blockedConcurrencyRequests ?? 0) +
    (summary?.blockedSuspendedRequests ?? 0);
  const blockRate = summary?.blockRatePercent ?? 0;
  const avgLatency = summary?.avgLatencyMs ?? 0;
  const p95Latency = summary?.p95LatencyMs ?? 0;

  const cards = [
    {
      label: 'Total API Requests',
      value: formatNumber(total),
      sub: `${summary?.activeRulesCount ?? 0} active rules • ${summary?.registeredClientsCount ?? 0} clients`,
      icon: Activity,
      accent: 'text-cyan-400',
      ring: 'bg-cyan-500/10 border-cyan-500/20'
    },
    {
      label: 'Allowed Requests (2xx)',
      value: formatNumber(allowed),
      sub: total > 0 ? `${(100 - blockRate).toFixed(1)}% pass-through rate` : 'No traffic in window',
      icon: CheckCircle2,
      accent: 'text-emerald-400',
      ring: 'bg-emerald-500/10 border-emerald-500/20'
    },
    {
      label: 'Blocked Requests (429/403)',
      value: formatNumber(blocked),
      sub: `${summary?.blockedRateLimitRequests ?? 0} token-limit • ${summary?.blockedConcurrencyRequests ?? 0} concurrency`,
      icon: ShieldBan,
      accent: 'text-rose-400',
      ring: 'bg-rose-500/10 border-rose-500/20'
    },
    {
      label: 'Gateway Latency & Load',
      value: `${avgLatency} ms`,
      sub: `P95: ${p95Latency} ms • In-flight: ${liveInFlight}`,
      icon: Clock,
      accent: 'text-indigo-400',
      ring: 'bg-indigo-500/10 border-indigo-500/20'
    }
  ];

  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
      {cards.map((c) => {
        const Icon = c.icon;
        return (
          <div key={c.label} className="panel-glass rounded-xl p-4 flex items-start justify-between gap-3">
            <div>
              <div className="text-xs font-medium text-slate-400">{c.label}</div>
              <div className="mt-1.5 text-2xl font-bold tracking-tight text-white font-mono">{c.value}</div>
              <div className="mt-1.5 text-[11px] text-slate-400">{c.sub}</div>
            </div>
            <div className={`p-2.5 rounded-xl border ${c.ring}`}>
              <Icon className={`h-5 w-5 ${c.accent}`} />
            </div>
          </div>
        );
      })}
    </div>
  );
}
