import { useMemo, useState } from 'react';
import { formatTime } from '../../utils/formatters';

export default function LiveTrafficChart({ liveSeries, historicalSeries }) {
  const [mode, setMode] = useState('live');
  const [hoverIdx, setHoverIdx] = useState(null);

  const points = useMemo(() => {
    if (mode === 'live') {
      return liveSeries.map((p) => ({
        timestamp: p.timestamp,
        allowed: p.allowedPerSecond,
        blockedRate: p.blockedRateLimitPerSecond,
        blockedConc: p.blockedConcurrencyPerSecond,
        latency: p.averageLatencyMs
      }));
    }
    return (historicalSeries || []).map((p) => ({
      timestamp: p.timestamp,
      allowed: p.allowed,
      blockedRate: p.blockedRateLimit,
      blockedConc: p.blockedConcurrency,
      latency: p.avgLatencyMs
    }));
  }, [mode, liveSeries, historicalSeries]);

  const maxTotal = useMemo(() => {
    const peak = points.reduce((acc, p) => Math.max(acc, p.allowed + p.blockedRate + p.blockedConc), 0);
    return Math.max(5, Math.ceil(peak * 1.2));
  }, [points]);

  const hovered = hoverIdx !== null && points[hoverIdx] ? points[hoverIdx] : null;

  const width = 760;
  const height = 220;
  const padLeft = 36;
  const padRight = 14;
  const padTop = 14;
  const padBottom = 26;
  const plotW = width - padLeft - padRight;
  const plotH = height - padTop - padBottom;
  const stepX = points.length > 0 ? plotW / points.length : plotW;
  const barW = Math.max(4, Math.min(18, stepX * 0.62));

  return (
    <div className="panel-glass rounded-xl p-5 flex flex-col justify-between">
      <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
        <div>
          <h2 className="text-sm font-semibold text-white">Live API Traffic & Rate-Limit Decisions</h2>
          <p className="text-xs text-slate-400">
            {mode === 'live'
              ? 'Real-time 1-second WebSocket stream (Allowed vs 429 Blocked)'
              : 'Aggregated MySQL request buckets for selected time window'}
          </p>
        </div>

        <div className="flex items-center gap-3">
          <div className="hidden sm:flex items-center gap-3 text-[11px] text-slate-300">
            <span className="flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rounded-sm bg-emerald-400" /> Allowed
            </span>
            <span className="flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rounded-sm bg-rose-500" /> Token Limit (429)
            </span>
            <span className="flex items-center gap-1.5">
              <span className="h-2.5 w-2.5 rounded-sm bg-amber-400" /> Concurrency (429)
            </span>
          </div>

          <div className="inline-flex rounded-lg bg-surface-950 p-0.5 border border-slate-800">
            <button
              onClick={() => setMode('live')}
              className={`px-2.5 py-1 rounded-md text-xs font-medium transition ${
                mode === 'live' ? 'bg-cyan-500/20 text-cyan-300' : 'text-slate-400 hover:text-slate-200'
              }`}
            >
              Live WS
            </button>
            <button
              onClick={() => setMode('history')}
              className={`px-2.5 py-1 rounded-md text-xs font-medium transition ${
                mode === 'history' ? 'bg-cyan-500/20 text-cyan-300' : 'text-slate-400 hover:text-slate-200'
              }`}
            >
              MySQL Window
            </button>
          </div>
        </div>
      </div>

      <div className="relative w-full">
        <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-56 overflow-visible">
          {/* Y-axis gridlines */}
          {[0, 0.25, 0.5, 0.75, 1].map((ratio) => {
            const y = padTop + plotH * (1 - ratio);
            const val = Math.round(maxTotal * ratio);
            return (
              <g key={ratio}>
                <line
                  x1={padLeft}
                  y1={y}
                  x2={width - padRight}
                  y2={y}
                  stroke="rgba(148, 163, 184, 0.12)"
                  strokeDasharray="3 3"
                />
                <text x={padLeft - 8} y={y + 4} textAnchor="end" className="fill-slate-500 text-[10px] font-mono">
                  {val}
                </text>
              </g>
            );
          })}

          {/* Bars */}
          {points.map((p, idx) => {
            const x = padLeft + idx * stepX + (stepX - barW) / 2;
            const allowedH = (p.allowed / maxTotal) * plotH;
            const rateH = (p.blockedRate / maxTotal) * plotH;
            const concH = (p.blockedConc / maxTotal) * plotH;

            const yAllowed = padTop + plotH - allowedH;
            const yRate = yAllowed - rateH;
            const yConc = yRate - concH;

            return (
              <g
                key={idx}
                onMouseEnter={() => setHoverIdx(idx)}
                onMouseLeave={() => setHoverIdx(null)}
                className="cursor-pointer"
              >
                <rect
                  x={padLeft + idx * stepX}
                  y={padTop}
                  width={stepX}
                  height={plotH}
                  fill={hoverIdx === idx ? 'rgba(56, 189, 248, 0.06)' : 'transparent'}
                />
                {p.allowed > 0 && (
                  <rect x={x} y={yAllowed} width={barW} height={allowedH} rx={1.5} fill="#34d399" opacity="0.9" />
                )}
                {p.blockedRate > 0 && (
                  <rect x={x} y={yRate} width={barW} height={rateH} rx={1.5} fill="#f43f5e" opacity="0.95" />
                )}
                {p.blockedConc > 0 && (
                  <rect x={x} y={yConc} width={barW} height={concH} rx={1.5} fill="#fbbf24" opacity="0.95" />
                )}
                {idx % Math.max(1, Math.floor(points.length / 6)) === 0 && (
                  <text
                    x={x + barW / 2}
                    y={height - 6}
                    textAnchor="middle"
                    className="fill-slate-500 text-[10px] font-mono"
                  >
                    {formatTime(p.timestamp)}
                  </text>
                )}
              </g>
            );
          })}
        </svg>

        {hovered && (
          <div className="mt-2 flex flex-wrap items-center justify-between gap-2 px-3 py-2 rounded-lg bg-surface-950/90 border border-slate-800 text-xs font-mono">
            <span className="text-slate-400">{formatTime(hovered.timestamp)}</span>
            <span className="text-emerald-400">Allowed: {hovered.allowed}</span>
            <span className="text-rose-400">Rate Blocked: {hovered.blockedRate}</span>
            <span className="text-amber-400">Conc Blocked: {hovered.blockedConc}</span>
            <span className="text-cyan-300">Avg Latency: {hovered.latency} ms</span>
          </div>
        )}
      </div>
    </div>
  );
}
