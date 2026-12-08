import {
  Activity,
  FileSearch,
  Gauge,
  KeyRound,
  ShieldAlert,
  SlidersHorizontal,
  Zap
} from 'lucide-react';

const NAV_ITEMS = [
  { id: 'monitor', label: 'Live Monitor', icon: Activity, badge: 'LIVE' },
  { id: 'simulator', label: 'Traffic Simulator', icon: Zap },
  { id: 'logs', label: 'Request Logs', icon: FileSearch },
  { id: 'rules', label: 'Rate Limit Rules', icon: SlidersHorizontal },
  { id: 'clients', label: 'API Clients', icon: KeyRound }
];

export default function Sidebar({ activeTab, onSelectTab, wsConnected, activeEngine, violationCount }) {
  return (
    <aside className="w-64 shrink-0 border-r border-slate-800/80 bg-surface-900/90 flex flex-col justify-between">
      <div>
        {/* Brand */}
        <div className="px-5 py-5 border-b border-slate-800/80 flex items-center gap-3">
          <div className="h-9 w-9 rounded-xl bg-gradient-to-br from-cyan-400 to-indigo-600 flex items-center justify-center shadow-lg shadow-cyan-500/20">
            <Gauge className="h-5 w-5 text-white" />
          </div>
          <div>
            <div className="text-sm font-semibold tracking-tight text-white">SentinelGate</div>
            <div className="text-[11px] font-medium text-slate-400">API Rate Limiter</div>
          </div>
        </div>

        {/* Navigation */}
        <nav className="p-3 space-y-1">
          <div className="px-3 py-1.5 text-[10px] font-semibold uppercase tracking-wider text-slate-500">
            Observability & Control
          </div>
          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const isActive = activeTab === item.id;
            return (
              <button
                key={item.id}
                onClick={() => onSelectTab(item.id)}
                className={`w-full flex items-center justify-between px-3 py-2.5 rounded-lg text-sm font-medium transition-all ${
                  isActive
                    ? 'bg-cyan-500/15 text-cyan-300 border border-cyan-500/30 shadow-sm'
                    : 'text-slate-400 hover:text-slate-200 hover:bg-slate-800/60 border border-transparent'
                }`}
              >
                <span className="flex items-center gap-2.5">
                  <Icon className={`h-4 w-4 ${isActive ? 'text-cyan-400' : 'text-slate-400'}`} />
                  {item.label}
                </span>
                {item.badge && (
                  <span className="inline-flex items-center gap-1 text-[10px] font-semibold px-1.5 py-0.5 rounded bg-emerald-500/15 text-emerald-300 border border-emerald-500/30">
                    <span className={`h-1.5 w-1.5 rounded-full ${wsConnected ? 'bg-emerald-400 animate-pulse' : 'bg-amber-400'}`} />
                    {item.badge}
                  </span>
                )}
                {item.id === 'logs' && violationCount > 0 && (
                  <span className="text-[10px] font-mono font-semibold px-1.5 py-0.5 rounded-full bg-rose-500/20 text-rose-300 border border-rose-500/30">
                    {violationCount > 99 ? '99+' : violationCount}
                  </span>
                )}
              </button>
            );
          })}
        </nav>
      </div>

      {/* Infrastructure Status Card */}
      <div className="p-4 m-3 rounded-xl bg-surface-950/80 border border-slate-800/80 space-y-2.5">
        <div className="flex items-center justify-between">
          <span className="text-[11px] font-semibold uppercase tracking-wider text-slate-400">
            Engine Telemetry
          </span>
          <ShieldAlert className="h-3.5 w-3.5 text-cyan-400" />
        </div>
        <div className="space-y-1.5 text-xs">
          <div className="flex items-center justify-between">
            <span className="text-slate-400">Algorithm</span>
            <span className="font-mono text-slate-200">Token Bucket</span>
          </div>
          <div className="flex items-center justify-between">
            <span className="text-slate-400">Store</span>
            <span className="font-mono text-cyan-300">{activeEngine || 'redis-lua'}</span>
          </div>
          <div className="flex items-center justify-between">
            <span className="text-slate-400">WebSocket</span>
            <span className={wsConnected ? 'text-emerald-400 font-medium' : 'text-amber-400 font-medium'}>
              {wsConnected ? 'Connected' : 'Reconnecting'}
            </span>
          </div>
        </div>
      </div>
    </aside>
  );
}
