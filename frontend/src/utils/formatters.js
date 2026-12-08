export function formatNumber(value) {
  if (value === null || value === undefined || Number.isNaN(Number(value))) return '0';
  return new Intl.NumberFormat('en-US').format(Number(value));
}

export function formatTime(isoString) {
  if (!isoString) return '—';
  const date = new Date(isoString);
  return date.toLocaleTimeString('en-US', {
    hour12: false,
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  });
}

export function formatDateTime(isoString) {
  if (!isoString) return '—';
  const date = new Date(isoString);
  return date.toLocaleString('en-US', {
    month: 'short',
    day: '2-digit',
    hour12: false,
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  });
}

export function decisionBadgeMeta(decision) {
  switch (decision) {
    case 'ALLOWED':
      return {
        label: 'ALLOWED',
        bg: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
        dot: 'bg-emerald-400'
      };
    case 'BLOCKED_RATE_LIMIT':
      return {
        label: '429 RATE LIMIT',
        bg: 'bg-rose-500/15 text-rose-300 border-rose-500/30',
        dot: 'bg-rose-400'
      };
    case 'BLOCKED_CONCURRENCY':
      return {
        label: '429 CONCURRENCY',
        bg: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
        dot: 'bg-amber-400'
      };
    case 'BLOCKED_SUSPENDED':
      return {
        label: '403 SUSPENDED',
        bg: 'bg-purple-500/15 text-purple-300 border-purple-500/30',
        dot: 'bg-purple-400'
      };
    default:
      return {
        label: decision || 'UNKNOWN',
        bg: 'bg-slate-500/15 text-slate-300 border-slate-500/30',
        dot: 'bg-slate-400'
      };
  }
}

export function tierBadgeClass(tier) {
  switch (tier) {
    case 'ENTERPRISE':
      return 'bg-cyan-500/15 text-cyan-300 border-cyan-500/30';
    case 'PRO':
      return 'bg-indigo-500/15 text-indigo-300 border-indigo-500/30';
    default:
      return 'bg-slate-500/15 text-slate-300 border-slate-500/30';
  }
}
