import { AppNotification } from '../models';

export function describeNotification({ type, payload }: AppNotification): string {
  const actor = payload.actor ?? "Quelqu'un";
  switch (type) {
    case 'ASSIGNED':
      return `${actor} vous a assigné « ${payload.cardTitle} »`;
    case 'MENTIONED':
      return `${actor} vous a mentionné sur « ${payload.cardTitle} »`;
    case 'DUE_SOON':
      return `« ${payload.cardTitle} » arrive à échéance dans moins de 24 h`;
  }
}
