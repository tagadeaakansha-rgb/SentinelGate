import { Client } from '@stomp/stompjs';

export function createTelemetrySocket({ onConnect, onDisconnect, onTrafficEvent, onMetricsSnapshot }) {
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
  const brokerURL = `${protocol}//${window.location.host}/ws-native`;

  const client = new Client({
    brokerURL,
    reconnectDelay: 2500,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      onConnect?.();
      client.subscribe('/topic/traffic', (msg) => {
        try {
          onTrafficEvent?.(JSON.parse(msg.body));
        } catch {
          // ignore malformed frame
        }
      });
      client.subscribe('/topic/metrics', (msg) => {
        try {
          onMetricsSnapshot?.(JSON.parse(msg.body));
        } catch {
          // ignore malformed frame
        }
      });
    },
    onWebSocketClose: () => {
      onDisconnect?.();
    },
    onStompError: () => {
      onDisconnect?.();
    }
  });

  client.activate();
  return () => {
    client.deactivate();
  };
}
