import { useCallback, useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight, Download, Search, X } from 'lucide-react';
import { api } from '../../services/api';
import { decisionBadgeMeta, formatDateTime } from '../../utils/formatters';

export default function RequestLogsView() {
  const [logsPage, setLogsPage] = useState(null);
  const [decision, setDecision] = useState('');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(false);
  const [selectedLog, setSelectedLog] = useState(null);

  const loadLogs = useCallback(async () => {
    setLoading(true);
    try {
      const res = await api.getLogs({ decision, search, page, size: 15 });
      setLogsPage(res);
    } finally {
      setLoading(false);
    }
  }, [decision, search, page]);

  useEffect(() => {
    loadLogs();
  }, [loadLogs]);

  const rows = logsPage?.content || [];
  const totalPages = logsPage?.totalPages || 1;
  const totalElements = logsPage?.totalElements || 0;

  return (
    <div className="space-y-4">
      {/* Filter Bar */}
      <div className="panel-glass rounded-xl p-4 flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-3 flex-1">
          <div className="relative flex-1 min-w-[220px] max-w-md">
            <Search className="h-4 w-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
              placeholder="Search client ID, endpoint, rule, or request ID..."
              className="w-full pl-9 pr-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-xs text-slate-100 placeholder-slate-500 focus:outline-none focus:border-cyan-500"
            />
          </div>

          <select
            value={decision}
            onChange={(e) => {
              setDecision(e.target.value);
              setPage(0);
            }}
            className="px-3 py-2 rounded-lg bg-surface-950 border border-slate-800 text-xs text-slate-200 focus:outline-none focus:border-cyan-500"
          >
            <option value="">All Decisions</option>
            <option value="ALLOWED">Allowed (2xx)</option>
            <option value="BLOCKED_RATE_LIMIT">429 Token Bucket Exhausted</option>
            <option value="BLOCKED_CONCURRENCY">429 Concurrency Exceeded</option>
            <option value="BLOCKED_SUSPENDED">403 Client Suspended</option>
          </select>
        </div>

        <div className="flex items-center gap-2">
          <span className="text-xs text-slate-400 font-mono">{totalElements} records</span>
          <a
            href={api.getExportLogsUrl({ decision, search })}
            className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg bg-surface-950 hover:bg-slate-800 border border-slate-800 text-xs font-medium text-slate-200 transition"
          >
            <Download className="h-3.5 w-3.5 text-cyan-400" /> Export CSV
          </a>
        </div>
      </div>

      {/* Table */}
      <div className="panel-glass rounded-xl overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse text-xs">
            <thead>
              <tr className="border-b border-slate-800 bg-surface-950/60 text-slate-400">
                <th className="py-3 px-4 font-medium">Timestamp</th>
                <th className="py-3 px-4 font-medium">Decision</th>
                <th className="py-3 px-4 font-medium">Client ID</th>
                <th className="py-3 px-4 font-medium">Endpoint</th>
                <th className="py-3 px-4 font-medium">Tokens</th>
                <th className="py-3 px-4 font-medium">Concurrency</th>
                <th className="py-3 px-4 font-medium">Rule Applied</th>
                <th className="py-3 px-4 font-medium text-right">Latency</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800/60">
              {loading && rows.length === 0 ? (
                <tr>
                  <td colSpan={8} className="py-12 text-center text-slate-500">
                    Loading MySQL request logs...
                  </td>
                </tr>
              ) : rows.length === 0 ? (
                <tr>
                  <td colSpan={8} className="py-12 text-center text-slate-500">
                    No matching logs found.
                  </td>
                </tr>
              ) : (
                rows.map((row) => {
                  const badge = decisionBadgeMeta(row.decision);
                  return (
                    <tr
                      key={row.id}
                      onClick={() => setSelectedLog(row)}
                      className="hover:bg-slate-800/35 cursor-pointer transition"
                    >
                      <td className="py-2.5 px-4 font-mono text-slate-400 whitespace-nowrap">
                        {formatDateTime(row.createdAt)}
                      </td>
                      <td className="py-2.5 px-4 whitespace-nowrap">
                        <span className={`inline-flex items-center gap-1.5 px-2 py-0.5 rounded text-[10px] font-semibold border ${badge.bg}`}>
                          <span className={`h-1.5 w-1.5 rounded-full ${badge.dot}`} />
                          {badge.label}
                        </span>
                      </td>
                      <td className="py-2.5 px-4 font-mono text-slate-200">{row.clientId}</td>
                      <td className="py-2.5 px-4 font-mono">
                        <span className="text-cyan-400 mr-1.5">{row.httpMethod}</span>
                        <span className="text-slate-200">{row.endpoint}</span>
                      </td>
                      <td className="py-2.5 px-4 font-mono text-slate-300">
                        {row.tokensRemaining}/{row.bucketCapacity}
                      </td>
                      <td className="py-2.5 px-4 font-mono text-indigo-300">
                        {row.activeConcurrent}/{row.maxConcurrent}
                      </td>
                      <td className="py-2.5 px-4 text-slate-300">{row.ruleName}</td>
                      <td className="py-2.5 px-4 font-mono text-right text-slate-300">{row.latencyMs} ms</td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>

        {/* Pagination */}
        <div className="px-4 py-3 border-t border-slate-800 flex items-center justify-between text-xs text-slate-400">
          <span>
            Page <strong className="text-slate-200">{page + 1}</strong> of{' '}
            <strong className="text-slate-200">{Math.max(1, totalPages)}</strong>
          </span>
          <div className="flex items-center gap-2">
            <button
              disabled={page <= 0}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="inline-flex items-center gap-1 px-2.5 py-1 rounded bg-surface-950 border border-slate-800 hover:border-slate-700 disabled:opacity-40"
            >
              <ChevronLeft className="h-3.5 w-3.5" /> Prev
            </button>
            <button
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="inline-flex items-center gap-1 px-2.5 py-1 rounded bg-surface-950 border border-slate-800 hover:border-slate-700 disabled:opacity-40"
            >
              Next <ChevronRight className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>
      </div>

      {/* Inspection Modal */}
      {selectedLog && (
        <div className="fixed inset-0 z-50 bg-black/70 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="panel-glass rounded-2xl max-w-lg w-full p-6 space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-sm font-semibold text-white">Request Audit Detail</h3>
                <p className="text-xs font-mono text-slate-400">{selectedLog.requestId}</p>
              </div>
              <button onClick={() => setSelectedLog(null)} className="text-slate-400 hover:text-white">
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-3 text-xs bg-surface-950/80 p-4 rounded-xl border border-slate-800">
              <div>
                <div className="text-slate-500">Client ID</div>
                <div className="font-mono text-slate-200 mt-0.5">{selectedLog.clientId}</div>
              </div>
              <div>
                <div className="text-slate-500">Tier / IP</div>
                <div className="font-mono text-slate-200 mt-0.5">
                  {selectedLog.clientTier || 'FREE'} • {selectedLog.ipAddress}
                </div>
              </div>
              <div className="col-span-2">
                <div className="text-slate-500">Endpoint</div>
                <div className="font-mono text-cyan-300 mt-0.5">
                  {selectedLog.httpMethod} {selectedLog.endpoint}
                </div>
              </div>
              <div>
                <div className="text-slate-500">Decision / HTTP</div>
                <div className="font-mono text-slate-200 mt-0.5">
                  {selectedLog.decision} ({selectedLog.httpStatus})
                </div>
              </div>
              <div>
                <div className="text-slate-500">Latency</div>
                <div className="font-mono text-slate-200 mt-0.5">{selectedLog.latencyMs} ms</div>
              </div>
              <div>
                <div className="text-slate-500">Token Bucket</div>
                <div className="font-mono text-emerald-300 mt-0.5">
                  {selectedLog.tokensRemaining} / {selectedLog.bucketCapacity} remaining
                </div>
              </div>
              <div>
                <div className="text-slate-500">Concurrency</div>
                <div className="font-mono text-indigo-300 mt-0.5">
                  {selectedLog.activeConcurrent} / {selectedLog.maxConcurrent} active
                </div>
              </div>
              <div className="col-span-2">
                <div className="text-slate-500">Rule & Reason</div>
                <div className="text-slate-200 mt-0.5">
                  {selectedLog.ruleName} — {selectedLog.reason}
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
