import db from '../database/db.js';

export const logAudit = async ({ actor, action, targetType, targetId, details, ip }) => {
  await db.create('audit_logs', {
    actorId: actor?.id,
    actorName: actor?.name || actor?.username || 'system',
    actorRole: actor?.role || 'system',
    action,
    targetType,
    targetId: targetId ? String(targetId) : null,
    details: details || {},
    ip: ip || null,
    createdAt: new Date().toISOString(),
  });
};

export const getAuditLogs = async () => {
  return db.getAll('audit_logs').sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
};
