import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import { useGarage } from '../../context/GarageContext';
import {
  AlertTriangle,
  CheckCircle2,
  Clock,
  Copy,
  RefreshCw,
  Search,
  ShieldAlert,
  Trash2,
  User,
  Plus,
  Mail,
  Phone,
  CreditCard,
} from 'lucide-react';

const STATUS_COLORS = {
  pending_verification: 'bg-amber-100 text-amber-700',
  payment_verified: 'bg-blue-100 text-blue-700',
  pending_admin_approval: 'bg-purple-100 text-purple-700',
  approved: 'bg-green-100 text-green-700',
  rejected: 'bg-red-100 text-red-700',
  verification_failed: 'bg-red-100 text-red-700',
  active: 'bg-green-100 text-green-700',
  suspended: 'bg-orange-100 text-orange-700',
  expired: 'bg-gray-100 text-gray-700',
};

const AdminApprovals = () => {
  const { currentUser, hasRole } = useAuth();
  const {
    registrations: apiRegistrations = [],
    setRegistrations,
  } = useGarage();

  const canManage = hasRole('admin');

  const [registrations, setRegistrationsLocal] = useState(apiRegistrations);
  const [filterStatus, setFilterStatus] = useState('all');
  const [searchQuery, setSearchQuery] = useState('');
  const [loadingAction, setLoadingAction] = useState(null);

  useEffect(() => {
    setRegistrationsLocal(apiRegistrations);
  }, [apiRegistrations]);

  const filtered = registrations.filter((reg) => {
    const matchStatus = filterStatus === 'all' || reg.status === filterStatus;
    const matchSearch =
      !searchQuery ||
      reg.organizationName.toLowerCase().includes(searchQuery.toLowerCase()) ||
      reg.fullName.toLowerCase().includes(searchQuery.toLowerCase()) ||
      reg.email.toLowerCase().includes(searchQuery.toLowerCase()) ||
      (reg.transactionReference || '').toLowerCase().includes(searchQuery.toLowerCase());
    return matchStatus && matchSearch;
  });

  const stats = {
    total: registrations.length,
    pending_verification: registrations.filter((r) => r.status === 'pending_verification').length,
    payment_verified: registrations.filter((r) => r.status === 'payment_verified').length,
    pending_admin_approval: registrations.filter((r) => r.status === 'pending_admin_approval').length,
    approved: registrations.filter((r) => r.status === 'approved').length,
    rejected: registrations.filter((r) => r.status === 'rejected').length,
  };

  if (!canManage) {
    return (
      <div className="space-y-6">
        <h2 className="text-3xl font-bold text-gray-800">Registration Approvals</h2>
        <div className="bg-white rounded-xl shadow-sm p-8 border border-gray-100 text-center">
          <Shield className="w-16 h-16 text-gray-300 mx-auto mb-4" />
          <p className="text-gray-500">You don&apos;t have permission to manage registrations.</p>
        </div>
      </div>
    );
  }

  const handleVerifyPayment = async (id) => {
    setLoadingAction(id);
    try {
      const res = await fetch(`/api/v1/registrations/${id}/verify-payment`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
      });
      if (!res.ok) throw new Error('Verification failed');
      const updated = await res.json();
      setRegistrationsLocal((prev) => prev.map((r) => (r.id === id ? updated : r)));
    } catch (err) {
      alert(err.message || 'Failed to verify payment');
    } finally {
      setLoadingAction(null);
    }
  };

  const handleApprove = async (id) => {
    if (!window.confirm('Approve this registration and create the customer account?')) return;
    setLoadingAction(id);
    try {
      const res = await fetch(`/api/v1/registrations/${id}/status`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status: 'approved' }),
      });
      if (!res.ok) throw new Error('Approval failed');
      const updated = await res.json();
      setRegistrationsLocal((prev) => prev.map((r) => (r.id === id ? updated : r)));
    } catch (err) {
      alert(err.message || 'Failed to approve registration');
    } finally {
      setLoadingAction(null);
    }
  };

  const handleApproveAndSend = async (id) => {
    if (!window.confirm('Approve this registration, create the customer account, and send temporary login credentials via email?')) return;
    setLoadingAction(id);
    try {
      const res = await fetch(`/api/v1/registrations/${id}/approve-and-send`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
      });
      if (!res.ok) throw new Error('Approve and send failed');
      const result = await res.json();
      setRegistrationsLocal((prev) => prev.map((r) => (r.id === id ? result.registration : r)));
      alert(result.emailSent ? 'Approved! Temporary credentials sent via email.' : 'Approved! No pending email found to send.');
    } catch (err) {
      alert(err.message || 'Failed to approve and send credentials');
    } finally {
      setLoadingAction(null);
    }
  };

  const handleReject = async (id) => {
    const reason = window.prompt('Enter rejection reason:');
    if (reason === null) return;
    setLoadingAction(id);
    try {
      const res = await fetch(`/api/v1/registrations/${id}/status`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status: 'rejected', rejectionReason: reason }),
      });
      if (!res.ok) throw new Error('Rejection failed');
      const updated = await res.json();
      setRegistrationsLocal((prev) => prev.map((r) => (r.id === id ? updated : r)));
    } catch (err) {
      alert(err.message || 'Failed to reject registration');
    } finally {
      setLoadingAction(null);
    }
  };

  const statusLabel = (s) => {
    const labels = {
      pending_verification: 'Pending Verification',
      payment_verified: 'Payment Verified',
      pending_admin_approval: 'Pending Approval',
      approved: 'Approved',
      rejected: 'Rejected',
      verification_failed: 'Verification Failed',
      active: 'Active',
      suspended: 'Suspended',
      expired: 'Expired',
    };
    return labels[s] || s;
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-3xl font-bold text-gray-800">Registration Approvals</h2>
          <p className="text-gray-500 mt-1">
            Review and approve new subscription applications. Accounts are created only after approval.
          </p>
        </div>
        <button
          onClick={() => setLoadingAction('refresh')}
          disabled={loadingAction === 'refresh'}
          className="flex items-center space-x-2 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition disabled:opacity-60"
        >
          <RefreshCw className={`w-4 h-4 ${loadingAction === 'refresh' ? 'animate-spin' : ''}`} />
          <span>Refresh</span>
        </button>
      </div>

      <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <StatCard
          label="Pending Verification"
          value={stats.pending_verification}
          color="amber"
          icon={<Clock className="w-5 h-5" />}
        />
        <StatCard
          label="Payment Verified"
          value={stats.payment_verified}
          color="blue"
          icon={<CheckCircle2 className="w-5 h-5" />}
        />
        <StatCard
          label="Pending Approval"
          value={stats.pending_admin_approval}
          color="purple"
          icon={<ShieldAlert className="w-5 h-5" />}
        />
        <StatCard
          label="Approved"
          value={stats.approved}
          color="green"
          icon={<CheckCircle2 className="w-5 h-5" />}
        />
        <StatCard
          label="Rejected"
          value={stats.rejected}
          color="red"
          icon={<AlertTriangle className="w-5 h-5" />}
        />
        <StatCard
          label="Total Applications"
          value={stats.total}
          color="gray"
          icon={<User className="w-5 h-5" />}
        />
      </div>

      <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
        <div className="p-4 border-b border-gray-100 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div className="relative w-full sm:w-64">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search organization, name, email, or reference..."
              className="w-full pl-9 pr-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
            />
          </div>
          <div className="flex gap-2">
            {['all', 'pending_verification', 'payment_verified', 'pending_admin_approval', 'approved', 'rejected'].map((status) => (
              <button
                key={status}
                onClick={() => setFilterStatus(status)}
                className={`px-3 py-1.5 text-xs font-medium rounded-md transition ${
                  filterStatus === status
                    ? 'bg-blue-600 text-white'
                    : 'bg-gray-100 text-gray-600 hover:bg-gray-200'
                }`}
              >
                {statusLabel(status)}
              </button>
            ))}
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full">
            <thead className="bg-gray-50">
              <tr>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Organization</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Contact</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Plan</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Amount</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Status</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Receipt</th>
                <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {filtered.map((reg) => (
                <tr key={reg.id} className="hover:bg-gray-50">
                  <td className="px-6 py-4 whitespace-nowrap font-medium text-gray-800">
                    {reg.organizationName}
                  </td>
                  <td className="px-6 py-4 text-sm text-gray-600">
                    <div>{reg.fullName}</div>
                    <div className="text-xs text-gray-400">{reg.email}</div>
                    <div className="text-xs text-gray-400">{reg.phoneNumber}</div>
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-600">
                    {reg.planName}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap text-sm text-gray-600">
                    {reg.planPrice != null ? `ETB ${reg.planPrice} / month` : '—'}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap">
                    <span className={`px-3 py-1 rounded-full text-xs font-medium ${STATUS_COLORS[reg.status] || 'bg-gray-100 text-gray-700'}`}>
                      {statusLabel(reg.status)}
                    </span>
                    {reg.paymentVerified && (
                      <span className="ml-2 px-2 py-0.5 rounded text-xs bg-green-100 text-green-700">Paid</span>
                    )}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap">
                    {reg.receiptLink ? (
                      <div className="flex items-center gap-2">
                        <a
                          href={reg.receiptLink}
                          target="_blank"
                          rel="noopener noreferrer"
                          className="text-xs text-blue-600 hover:underline truncate max-w-[120px] block"
                          title={reg.receiptLink}
                        >
                          View receipt
                        </a>
                        <button
                          onClick={() => navigator.clipboard.writeText(reg.receiptLink)}
                          className="p-1 text-gray-400 hover:text-blue-600 rounded hover:bg-blue-50"
                          title="Copy receipt link"
                        >
                          <Copy className="w-3 h-3" />
                        </button>
                      </div>
                    ) : (
                      <span className="text-xs text-gray-400">None</span>
                    )}
                  </td>
                  <td className="px-6 py-4 whitespace-nowrap">
                    <div className="flex items-center gap-2">
                      {reg.status === 'pending_verification' && (
                        <button
                          onClick={() => handleVerifyPayment(reg.id)}
                          disabled={loadingAction === reg.id}
                          className="px-2 py-1 text-xs text-blue-600 hover:bg-blue-50 rounded-lg transition disabled:opacity-50"
                          title="Verify with Ethio Telecom"
                        >
                          {loadingAction === reg.id ? (
                            <Clock className="w-3 h-3 animate-spin" />
                          ) : (
                            <CheckCircle2 className="w-3 h-3" />
                          )}
                        </button>
                      )}
                      {(reg.status === 'payment_verified' || reg.status === 'pending_admin_approval') && (
                        <>
                          <button
                            onClick={() => handleApprove(reg.id)}
                            disabled={loadingAction === reg.id}
                            className="px-2 py-1 text-xs text-green-600 hover:bg-green-50 rounded-lg transition disabled:opacity-50"
                            title="Approve"
                          >
                            Approve
                          </button>
                          {!reg.customerUserId && !reg.accountCreated && (
                            <button
                              onClick={() => handleApproveAndSend(reg.id)}
                              disabled={loadingAction === reg.id}
                              className="px-2 py-1 text-xs text-blue-600 hover:bg-blue-50 rounded-lg transition disabled:opacity-50"
                              title="Approve & Send Credentials"
                            >
                              Approve & Send
                            </button>
                          )}
                        </>
                      )}
                      {(reg.status === 'pending_verification' || reg.status === 'payment_verified' || reg.status === 'pending_admin_approval' || reg.status === 'verification_failed') && (
                        <button
                          onClick={() => handleReject(reg.id)}
                          disabled={loadingAction === reg.id}
                          className="px-2 py-1 text-xs text-red-600 hover:bg-red-50 rounded-lg transition disabled:opacity-50"
                          title="Reject"
                        >
                          Reject
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
              {filtered.length === 0 && (
                <tr>
                  <td colSpan="7" className="px-6 py-12 text-center text-gray-500">
                    No registrations found.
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

const StatCard = ({ label, value, color, icon }) => {
  const colorClasses = {
    amber: 'bg-amber-50 text-amber-700 border-amber-100',
    blue: 'bg-blue-50 text-blue-700 border-blue-100',
    purple: 'bg-purple-50 text-purple-700 border-purple-100',
    green: 'bg-green-50 text-green-700 border-green-100',
    red: 'bg-red-50 text-red-700 border-red-100',
    gray: 'bg-gray-50 text-gray-700 border-gray-100',
  };
  return (
    <div className={`p-5 rounded-xl border flex items-center gap-4 ${colorClasses[color]}`}>
      <div className="p-2 rounded-lg bg-white/50">{icon}</div>
      <div>
        <p className="text-xs font-medium text-gray-500 uppercase tracking-wider">{label}</p>
        <p className="text-2xl font-bold text-gray-900">{value}</p>
      </div>
    </div>
  );
};

export default AdminApprovals;
