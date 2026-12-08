import { Pause, Play, RefreshCw, Radio, Zap } from 'lucide-react';

export default function TopBar({
  title,
  subtitle,
  wsConnected,
  liveRps,
  inFlight,
  streamPaused,
  onToggleStreamPause,
  windowMinutes,
  onChangeWindowMinutes,
  onQuickBurst,
  burstLoading,
  onRefresh
}) {
  return (
    <header className="sticky top-0 z-20 border-b border-slate-800/80 bg-surface-950/85 backdrop-blur-md px-6 py-3.5 flex flex-wrap items-center justify-between gap-4">
      <div>
        <h1 className="text-lg font-semibold tracking-tight text-white">{title}</h1>
        <p className="text-xs text-slate-400">{subtitle}</p>
      </div>

      <div className="flex flex-wrap items-center gap-2.5">
        {/* Live WebSocket RPS Pill */}
        <div className="flex items-center gap-2 px-3 py-1.5 rounded-lg bg-surface-900 border border-slate-800 text-xs">
          <Radio className={`h-3.5 w-3.5 ${wsConnected ? 'text-emerald-400 animate-pulse' : 'text-amber-400'}`} />
          <span className="text-slate-400">Live RPS:</span>
          <span className="font-mono font-semibold text-white">{liveRps}</span>
          <span className="text-slate-600">|</span>
          <span className="text-slate-400">In-Flight:</span>
          <span className="font-mono font-semibold text-cyan-300">{inFlight}</span>
        </div>

        {/* Time window selector */}
        <select
          value={windowMinutes}
          onChange={(e) => onChangeWindowMinutes(Number(e.target.value))}
          className="px-2.5 py-1.5 rounded-lg bg-surface-900 border border-slate-800 text-xs text-slate-200 focus:outline-none focus:border-cyan-500/60"
        >
          <option value={5}>Last 5 min</option>
          <option value={15}>Last 15 min</option>
          <option value={60}>Last 1 hour</option>
          <option value={1440}>Last 24 hours</option>
        </select>

        {/* Pause/Resume stream */}
        <button
          onClick={onToggleStreamPause}
          className={`inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border text-xs font-medium transition ${
            streamPaused
              ? 'bg-amber-500/15 border-amber-500/30 text-amber-300'
              : 'bg-surface-900 border-slate-800 text-slate-300 hover:border-slate-700'
          }`}
        >
          {streamPaused ? <Play className="h-3.5 w-3.5" /> : <Pause className="h-3.5 w-3.5" />}
          {streamPaused ? 'Resume Stream' : 'Pause Stream'}
        </button>

        {/* Quick Burst CTA */}
        <button
          onClick={onQuickBurst}
          disabled={burstLoading}
          className="inline-flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg bg-gradient-to-r from-cyan-500 to-indigo-600 hover:from-cyan-400 hover:to-indigo-500 text-xs font-semibold text-white shadow-md shadow-cyan-500/20 transition disabled:opacity-60"
        >
          <Zap className="h-3.5 w-3.5" />
          {burstLoading ? 'Bursting...' : 'Simulate Traffic Burst'}
        </button>

        <button
          onClick={onRefresh}
          title="Refresh analytics"
          className="p-1.5 rounded-lg bg-surface-900 border border-slate-800 text-slate-300 hover:text-white hover:border-slate-700 transition"
        >
          <RefreshCw className="h-4 w-4" />
        </button>
      </div>
    </header>
  );
}
