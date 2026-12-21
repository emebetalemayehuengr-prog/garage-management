import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import { useGarage } from '../../context/GarageContext';
import { RefreshCw, Mail, Send, Clock, CheckCircle2, AlertCircle, Trash2 } from 'lucide-react';

const STATUS_COLORS = {
  pending: 'bg-amber-100 text-amber-700',
  sent: 'bg-green-100 text-green-700',
  failed: 'bg-red-100 text-red-700',
};

const EmailOutbox = () => {
  const { hasRole } = useAuth();
  const {
    emails: apiEmails = [],
    setEmails,
  } = useGarage();

  const canManage = hasRole('admin') || hasRole('owner');

  const [emails, setEmailsLocal] = useState(apiEmails);
  const [filterStatus, setFilterStatus] = useState('all');
  const [sending, setSending] = new Set();

  useEffect(() => {
    setEmailsLocal(apiEmails);
  }, [apiEmails]);

  const filtered = emails.filter(
    (e) => filterStatus === 'all' || e.status === filterStatus
  );

  if (!canManage) {
    return (
      <div className="space-y-6">
        <h2 className="text-3xl font-bold text-gray-800">Email Outbox</h2>
        <div className="bg-white rounded-xl shadow-sm p-8 border border-gray-100 text-center">
          <Mail className="w-16 h-16 text-gray-300 mx-auto mb-4" />
          <p className="text-gray-500">You don&apos;t have permission to manage emails.</p>
        </div>
      </div>
    );
  }

  const handleSendAll = async () => {
    setSending((prev) => new Set([...prev, 'all']));
    try {
      const res = await fetch('/api/v1/email-outbox/send-all', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
      });
      if (!res.ok) throw new Error('Failed to send emails');
      const { results } = await res.json();
      setEmailsLocal((prev) =>
        prev.map((e) => {
          const r = results.find((x) => x.id === e.id);
          return r ? { ...e, status: r.status } : e;
        })
      );
    } catch (err) {
      alert(err.message || 'Failed to send emails');
    } finally {
      setSending((prev) => {
        const next = new Set(prev);
        next.delete('all');
        return next;
      });
    }
  };

  const handleSend = async (id) => {
    setSending((prev) => new Set([...prev, id]));
    try {
      const res = await fetch(`/api/v1/email-outbox/${id}/send`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
      });
      if (!res.ok) throw new Error('Failed to send email');
      const updated = await res.json();
      setEmailsLocal((prev) => prev.map((e) => (e.id === id ? updated : e)));
      setEmails((prev) => prev.map((e) => (e.id === id ? updated : e)));
    } catch (err) {
      alert(err.message || 'Failed to send email');
    } finally {
      setSending((prev) => {
        const next = new Set(prev);
        next.delete(id);
        return next;
      });
    }
  };

  const handleRetry = async (id) => {
    setSending((prev) => new Set([...prev, id]));
    try {
      const res = await fetch(`/api/v1/email-outbox/${id}/retry`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
      });
      if (!res.ok) throw new Error('Failed to retry email');
      const updated = await res.json();
      setEmailsLocal((prev) => prev.map((e) => (e.id === id ? updated : e)));
      setEmails((prev) => prev.map((e) => (e.id === id ? updated : e)));
    } catch (err) {
      alert(err.message || 'Failed to retry email');
    } finally {
      setSending((prev) => {
        const next = new Set(prev);
        next.delete(id);
        return next;
      });
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-3xl font-bold text-gray-800">Email Outbox</h2>
          <p className="text-gray-500 mt-1">
            View and manage outgoing emails. Customer credentials are delivered here after registration approval.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <button
            onClick={handleSendAll}
            disabled={sending.has('all') || filtered.every((e) => e.status !== 'pending')}
            className="flex items-center space-x-2 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition disabled:opacity-60 disabled:cursor-not-allowed"
          >
            {sending.has('all') ? (
              <RefreshCw className="w-4 h-4 animate-spin" />
            ) : (
              <Send className="w-4 h-4" />
            )}
            <span>Send Pending</span>
          </button>
        </div>
      </div>

      <div className="flex gap-2">
        {['all', 'pending', 'sent', 'failed'].map((status) => (
          <button
            key={status}
            onClick={() => setFilterStatus(status)}
            className={`px-3 py-1.5 text-xs font-medium rounded-md transition ${
              filterStatus === status
                ? 'bg-blue-600 text-white'
                : 'bg-gray-100 text-gray-600 hover:bg-gray-200'
            }`}
          >
            {status}
          </button>
        ))}
      </div>

      <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">To</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Subject</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Status</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Created</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {filtered.map((email) => (
                <tr key={email.id} className="hover:bg-gray-50">
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-600">
                    {email.to}
                  </td>
                  <td className="px-6 py-4 text-sm text-gray-600 truncate max-w-xs">
                    {email.subject}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap">
                    <span className={`px-3 py-1 rounded-full text-xs font-medium ${STATUS_COLORS[email.status]}`}>
                      {email.status}
                    </span>
                  </td>
                  <td className="px-6 py-4 text-sm text-gray-600 whitespace-nowrap">
                    {new Date(email.createdAt).toLocaleString()}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap">
                    <div className="flex items-center gap-2">
                      {email.status === 'pending' && (
                        <button
                          onClick={() => handleSend(email.id)}
                          disabled={sending.has(email.id)}
                          className="px-2 py-1 text-xs text-blue-600 hover:bg-blue-50 rounded-lg transition disabled:opacity-50"
                        >
                          {sending.has(email.id) ? (
                            <RefreshCw className="w-3 h-3 animate-spin" />
                          ) : (
                            <Send className="w-3 h-3" />
                          )}
                        </button>
                      )}
                      {email.status === 'failed' && (
                        <button
                          onClick={() => handleRetry(email.id)}
                          disabled={sending.has(email.id)}
                          className="px-2 py-1 text-xs text-amber-600 hover:bg-amber-50 rounded-lg transition disabled:opacity-50"
                        >
                          Retry
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
              {filtered.length === 0 && (
                <tr>
                  <td colSpan="5" className="px-6 py-12 text-center text-gray-500">
                    No emails found.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};

export default EmailOutbox;
