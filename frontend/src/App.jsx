import { useCallback, useEffect, useRef, useState } from 'react';
import { api } from './services/api';
import { createTelemetrySocket } from './services/websocket';
import Sidebar from './components/layout/Sidebar';
import TopBar from './components/layout/TopBar';
import KpiGrid from './components/dashboard/KpiGrid';
import LiveTrafficChart from './components/dashboard/LiveTrafficChart';
import LiveEventStream from './components/dashboard/LiveEventStream';
import EndpointBreakdown from './components/dashboard/EndpointBreakdown';
import TopViolatorsCard from './components/dashboard/TopViolatorsCard';
import TrafficSimulator from './components/simulator/TrafficSimulator';
import RequestLogsView from './components/logs/RequestLogsView';
import RulesManagerView from './components/rules/RulesManagerView';
import ClientsManagerView from './components/clients/ClientsManagerView';

const TAB_META = {
  monitor: {
    title: 'Real-Time API Traffic Monitor',
    subtitle: 'Live WebSocket telemetry, Token Bucket enforcement, and MySQL analytics'
  },
  simulator: {
    title: 'Traffic Simulator & Token Bucket Lab',
    subtitle: 'Stress-test burst limits and per-user concurrency caps against live gateway routes'
  },
  logs: {
    title: 'MySQL Request Audit Logs',
    subtitle: 'Searchable request history, rate-limit violations, and CSV export'
  },
  rules: {
    title: 'Rate Limit Policies',
    subtitle: 'Configure Token Bucket capacity, refill rate, and concurrency limits per route'
  },
  clients: {
    title: 'API Clients & Quotas',
    subtitle: 'Manage API keys, tier multipliers, suspensions, and bucket resets'
  }
};

function createInitialLiveSeries() {
  const now = Date.now();
  return Array.from({ length: 30 }).map((_, idx) => ({
    timestamp: new Date(now - (29 - idx) * 1000).toISOString(),
    allowedPerSecond: 0,
    blockedRateLimitPerSecond: 0,
    blockedConcurrencyPerSecond: 0,
    totalPerSecond: 0,
    averageLatencyMs: 0,
    activeInFlightRequests: 0
  }));
}

export default function App() {
  const [activeTab, setActiveTab] = useState('monitor');
  const [windowMinutes, setWindowMinutes] = useState(15);
  const [summary, setSummary] = useState(null);
  const [rules, setRules] = useState([]);
  const [clients, setClients] = useState([]);
  const [wsConnected, setWsConnected] = useState(false);
  const [streamPaused, setStreamPaused] = useState(false);
  const [liveEvents, setLiveEvents] = useState([]);
  const [liveSeries, setLiveSeries] = useState(createInitialLiveSeries);
  const [liveRps, setLiveRps] = useState(0);
  const [inFlight, setInFlight] = useState(0);
  const [activeEngine, setActiveEngine] = useState('redis-lua');
  const [burstLoading, setBurstLoading] = useState(false);
  const [toast, setToast] = useState(null);

  const pausedRef = useRef(streamPaused);
  pausedRef.current = streamPaused;

  const showToast = useCallback((message, type = 'success') => {
    setToast({ message, type });
    setTimeout(() => setToast(null), 3500);
  }, []);

  const loadAnalytics = useCallback(async () => {
    try {
      const data = await api.getAnalyticsSummary(windowMinutes);
      setSummary(data);
      if (data?.activeEngine) setActiveEngine(data.activeEngine);
    } catch {
      // backend might be starting
    }
  }, [windowMinutes]);

  const loadRulesAndClients = useCallback(async () => {
    try {
      const [r, c] = await Promise.all([api.getRules(), api.getClients()]);
      setRules(r || []);
      setClients(c || []);
    } catch {
      // ignore initial failure
    }
  }, []);

  useEffect(() => {
    loadAnalytics();
    loadRulesAndClients();
    const poll = setInterval(loadAnalytics, 5000);
    return () => clearInterval(poll);
  }, [loadAnalytics, loadRulesAndClients]);

  useEffect(() => {
    const disconnect = createTelemetrySocket({
      onConnect: () => setWsConnected(true),
      onDisconnect: () => setWsConnected(false),
      onTrafficEvent: (ev) => {
        if (pausedRef.current) return;
        setLiveEvents((prev) => [ev, ...prev].slice(0, 60));
      },
      onMetricsSnapshot: (snap) => {
        setLiveRps(snap.totalPerSecond);
        setInFlight(snap.activeInFlightRequests);
        if (snap.activeEngine) setActiveEngine(snap.activeEngine);
        if (pausedRef.current) return;
        setLiveSeries((prev) => [...prev.slice(-39), snap]);
      }
    });
    return disconnect;
  }, []);

  const handleQuickBurst = async () => {
    setBurstLoading(true);
    try {
      const targets = [
        { endpoint: '/api/v1/gateway/orders', method: 'GET', apiKey: 'sk_live_acme_free_01', delayMs: 40 },
        { endpoint: '/api/v1/gateway/payments', method: 'POST', apiKey: 'sk_live_bot_99', delayMs: 80 },
        { endpoint: '/api/v1/gateway/analytics', method: 'GET', apiKey: 'sk_live_fintech_pro_02', delayMs: 120 },
        { endpoint: '/api/v1/gateway/users', method: 'GET', apiKey: 'sk_live_global_ent_03', delayMs: 20 }
      ];
      const requests = Array.from({ length: 18 }).map((_, idx) => {
        const t = targets[idx % targets.length];
        return api.invokeGateway(t);
      });
      await Promise.all(requests);
      await loadAnalytics();
      showToast('Dispatched 18 concurrent requests across 4 API tiers');
    } catch (err) {
      showToast(err.message || 'Burst simulation failed', 'error');
    } finally {
      setBurstLoading(false);
    }
  };

  const meta = TAB_META[activeTab];
  const totalBlocked =
    (summary?.blockedRateLimitRequests ?? 0) +
    (summary?.blockedConcurrencyRequests ?? 0) +
    (summary?.blockedSuspendedRequests ?? 0);

  return (
    <div className="min-h-screen flex bg-surface-950 text-slate-100 grid-bg">
      <Sidebar
        activeTab={activeTab}
        onSelectTab={setActiveTab}
        wsConnected={wsConnected}
        activeEngine={activeEngine}
        violationCount={totalBlocked}
      />

      <div className="flex-1 flex flex-col min-w-0">
        <TopBar
          title={meta.title}
          subtitle={meta.subtitle}
          wsConnected={wsConnected}
          liveRps={liveRps}
          inFlight={inFlight}
          streamPaused={streamPaused}
          onToggleStreamPause={() => setStreamPaused((p) => !p)}
          windowMinutes={windowMinutes}
          onChangeWindowMinutes={setWindowMinutes}
          onQuickBurst={handleQuickBurst}
          burstLoading={burstLoading}
          onRefresh={() => {
            loadAnalytics();
            loadRulesAndClients();
          }}
        />

        <main className="flex-1 p-6 space-y-6 max-w-[1600px] w-full mx-auto">
          {activeTab === 'monitor' && (
            <>
              <KpiGrid summary={summary} liveInFlight={inFlight} />
              <div className="grid grid-cols-1 xl:grid-cols-12 gap-6">
                <div className="xl:col-span-7">
                  <LiveTrafficChart liveSeries={liveSeries} historicalSeries={summary?.timeSeries} />
                </div>
                <div className="xl:col-span-5">
                  <LiveEventStream
                    events={liveEvents}
                    paused={streamPaused}
                    onViewAllLogs={() => setActiveTab('logs')}
                  />
                </div>
              </div>
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
                <EndpointBreakdown endpoints={summary?.endpointBreakdown} />
                <TopViolatorsCard topClients={summary?.topClients} />
              </div>
            </>
          )}

          {activeTab === 'simulator' && (
            <TrafficSimulator clients={clients} onTrafficGenerated={loadAnalytics} />
          )}

          {activeTab === 'logs' && <RequestLogsView />}

          {activeTab === 'rules' && (
            <RulesManagerView rules={rules} onReload={loadRulesAndClients} onNotify={showToast} />
          )}

          {activeTab === 'clients' && (
            <ClientsManagerView clients={clients} onReload={loadRulesAndClients} onNotify={showToast} />
          )}
        </main>
      </div>

      {toast && (
        <div
          className={`fixed bottom-5 right-5 z-50 px-4 py-2.5 rounded-xl border text-xs font-medium shadow-xl backdrop-blur-md ${
            toast.type === 'error'
              ? 'bg-rose-950/90 border-rose-500/40 text-rose-200'
              : 'bg-slate-900/95 border-cyan-500/40 text-cyan-200'
          }`}
        >
          {toast.message}
        </div>
      )}
    </div>
  );
}
