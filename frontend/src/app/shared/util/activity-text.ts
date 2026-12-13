import { Activity } from '../../core/models';

const text = (activity: Activity, key: string): string => String(activity.payload[key] ?? '');

const SENTENCES: Record<string, (activity: Activity) => string> = {
  BOARD_CREATED: () => 'a créé le tableau',
  BOARD_UPDATED: () => 'a modifié le tableau',
  BOARD_ARCHIVED: () => 'a archivé le tableau',
  BOARD_RESTORED: () => 'a restauré le tableau',
  LIST_CREATED: (a) => `a ajouté la colonne « ${text(a, 'title')} »`,
  LIST_UPDATED: (a) => `a renommé la colonne « ${text(a, 'title')} »`,
  LIST_MOVED: (a) => `a déplacé la colonne « ${text(a, 'title')} »`,
  LIST_DELETED: (a) => `a supprimé la colonne « ${text(a, 'title')} »`,
  CARD_CREATED: (a) => `a créé « ${text(a, 'title')} »`,
  CARD_UPDATED: (a) => `a modifié « ${text(a, 'title')} »`,
  CARD_ASSIGNED: (a) => `a assigné « ${text(a, 'title')} » à ${text(a, 'assignee')}`,
  CARD_MOVED: (a) =>
    text(a, 'from') === text(a, 'to')
      ? `a réordonné « ${text(a, 'title')} »`
      : `a déplacé « ${text(a, 'title')} » de ${text(a, 'from')} vers ${text(a, 'to')}`,
  CARD_ARCHIVED: (a) => `a archivé « ${text(a, 'title')} »`,
  CARD_RESTORED: (a) => `a restauré « ${text(a, 'title')} »`,
  CARD_DELETED: (a) => `a supprimé « ${text(a, 'title')} »`,
  CARD_LABEL_ADDED: (a) => `a étiqueté « ${text(a, 'title')} » : ${text(a, 'label')}`,
  CARD_LABEL_REMOVED: (a) => `a retiré l'étiquette ${text(a, 'label')} de « ${text(a, 'title')} »`,
  LABEL_CREATED: (a) => `a créé l'étiquette ${text(a, 'name')}`,
  LABEL_UPDATED: (a) => `a modifié l'étiquette ${text(a, 'name')}`,
  LABEL_DELETED: (a) => `a supprimé l'étiquette ${text(a, 'name')}`,
  CHECKLIST_ITEM_ADDED: (a) => `a ajouté « ${text(a, 'item')} » à la checklist`,
  CHECKLIST_ITEM_UPDATED: (a) =>
    `${a.payload['done'] ? 'a coché' : 'a modifié'} « ${text(a, 'item')} »`,
  CHECKLIST_ITEM_REMOVED: (a) => `a retiré « ${text(a, 'item')} » de la checklist`,
  COMMENT_ADDED: (a) => `a commenté « ${text(a, 'title')} »`,
  COMMENT_UPDATED: (a) => `a modifié un commentaire sur « ${text(a, 'title')} »`,
  COMMENT_DELETED: (a) => `a supprimé un commentaire sur « ${text(a, 'title')} »`,
};

export function describeActivity(activity: Activity): string {
  return SENTENCES[activity.type]?.(activity) ?? 'a fait une modification';
}
