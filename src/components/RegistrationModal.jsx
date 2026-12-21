import React, { useState, useEffect } from 'react';
import { api } from '../utils/api';
import { formatETB } from '../utils/format';
import { X, Mail, Shield, AlertTriangle, Loader2, Phone, CreditCard, FileText, Clock } from 'lucide-react';
import ReceiptParser from './ReceiptParser';

const RegistrationModal = ({ isOpen, onClose, onSuccess, preselectedPlanId }) => {
  const [formData, setFormData] = useState({
    organizationName: '',
    fullName: '',
    email: '',
    phoneNumber: '',
    planId: preselectedPlanId || '',
    additionalInfo: '',
    receiptLink: '',
    agreeToTerms: false,
  });
  const [plan, setPlan] = useState(null);
  const [availablePlans, setAvailablePlans] = useState([]);
  const [loading, setLoading] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [planId, setPlanId] = useState(preselectedPlanId || '');

  const config = {
    recipientName: process.env.TELEBIRR_RECIPIENT_NAME || 'Fraol Eshetu',
    recipientPhone: process.env.TELEBIRR_RECIPIENT_PHONE || '+251 913885322',
  };

  useEffect(() => {
    if (isOpen) {
      loadAvailablePlans();
      if (preselectedPlanId) {
        setPlanId(preselectedPlanId);
        loadPlan(preselectedPlanId);
      }
    }
  }, [isOpen, preselectedPlanId]);

  const loadAvailablePlans = async () => {
    try {
      const data = await api.get('/subscription-plans');
      setAvailablePlans(Array.isArray(data) ? data : []);
    } catch {
      setAvailablePlans([]);
    }
  };

  const loadPlan = async (id) => {
    try {
      const data = await api.get(`/subscription-plans/${id}`);
      setPlan(data);
      setFormData((prev) => ({ ...prev, planId: String(data.id) }));
    } catch {
      setError('Failed to load plan details');
    }
  };

  const handlePlanChange = (e) => {
    const id = e.target.value;
    setPlanId(id);
    setFormData((prev) => ({ ...prev, planId: id }));
    const selected = availablePlans.find((p) => String(p.id) === id);
    if (selected) {
      setPlan(selected);
    }
  };

  const handleChange = (field, value) => {
    setFormData((prev) => ({ ...prev, [field]: value }));
    setError('');
  };

  const validate = () => {
    const errors = {};
    if (!formData.organizationName.trim()) errors.organizationName = 'Organization name is required';
    if (!formData.fullName.trim()) errors.fullName = 'Full name is required';
    if (!formData.email.trim()) errors.email = 'Email is required';
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(formData.email)) errors.email = 'Invalid email address';
    if (!formData.phoneNumber.trim()) errors.phoneNumber = 'Phone number is required';
    if (!formData.planId) errors.planId = 'Please select a subscription plan';
    if (!formData.receiptLink.trim()) errors.receiptLink = 'Please paste your Telebirr receipt link or SMS';
    if (!formData.agreeToTerms) errors.agreeToTerms = 'You must agree to the terms';
    return errors;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const errors = validate();
    if (Object.keys(errors).length > 0) {
      setError('Please fill in all required fields correctly');
      return;
    }

    setLoading(true);
    setError('');
    setSuccess('');

    try {
      const registration = await api.post('/registrations', {
        organizationName: formData.organizationName.trim(),
        fullName: formData.fullName.trim(),
        email: formData.email.trim(),
        phoneNumber: formData.phoneNumber.trim(),
        planId: formData.planId,
        additionalInfo: formData.additionalInfo.trim(),
        receiptLink: formData.receiptLink.trim(),
      });

      setSubmitted(true);
      setSuccess('Application submitted successfully!');
      onSuccess?.(registration);
    } catch (err) {
      setError(err.message || 'Failed to submit application');
    } finally {
      setLoading(false);
    }
  };

  if (!isOpen) return null;

  const amount = plan ? plan.price : 0;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center">
      <div className="fixed inset-0 bg-black/50 backdrop-blur-sm" onClick={onClose} />

      <div className="relative bg-white rounded-2xl shadow-2xl w-full max-w-2xl max-h-[90vh] flex flex-col m-4">
        <div className="flex items-center justify-between p-6 border-b border-gray-200">
          <h2 className="text-xl font-bold text-gray-900">
            {submitted ? 'Application Submitted' : 'New Subscription'}
          </h2>
          <button onClick={onClose} className="text-gray-400 hover:text-gray-600">
            <X className="w-6 h-6" />
          </button>
        </div>

        <div className="overflow-y-auto p-6">
          {submitted ? (
            <div className="text-center py-10">
              <Shield className="w-16 h-16 text-green-500 mx-auto mb-4" />
              <h3 className="text-xl font-bold text-gray-900 mb-2">Thank you!</h3>
              <p className="text-gray-600 mb-6">
                Your subscription application has been submitted and is pending review. You will receive an email with your account credentials once approved.
              </p>
              {plan && (
                <div className="bg-blue-50 rounded-xl p-4 mb-6 text-left">
                  <p className="text-sm font-medium text-gray-900 mb-1">Selected Plan</p>
                  <p className="text-sm text-gray-600">{plan.name}</p>
                  <p className="text-sm text-gray-600">{formatETB(plan.price)} / month</p>
                </div>
              )}
              <button onClick={onClose} className="px-6 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition">
                Done
              </button>
            </div>
          ) : (
            <>
              <form onSubmit={handleSubmit} className="space-y-5">
                {/* Plan Selection */}
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Initial Plan</label>
                  <select
                    value={formData.planId}
                    onChange={handlePlanChange}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                  >
                    <option value="">Select a plan</option>
                    {availablePlans.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.name} — {formatETB(p.price)} / month
                      </option>
                    ))}
                  </select>
                </div>

                {plan && (
                  <div className="bg-slate-50 border border-slate-200 rounded-xl p-5">
                    <div className="flex items-start gap-3">
                      <CreditCard className="w-5 h-5 text-blue-600 shrink-0 mt-0.5" />
                      <div>
                        <p className="text-sm font-medium text-gray-900">{plan.name}</p>
                        <p className="text-sm text-gray-600">{formatETB(plan.price)} / month</p>
                        <p className="text-xs text-gray-500 mt-1">
                          Your application will be reviewed after payment verification. No account is created until approved.
                        </p>
                      </div>
                    </div>
                  </div>
                )}

                {/* Business Details */}
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Pharmacy / Organization Name</label>
                  <input
                    type="text"
                    value={formData.organizationName}
                    onChange={(e) => handleChange('organizationName', e.target.value)}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                    placeholder="e.g. Piassa Central Pharmacy"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">Owner Full Name</label>
                  <input
                    type="text"
                    value={formData.fullName}
                    onChange={(e) => handleChange('fullName', e.target.value)}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                    placeholder="Dr. Samuel Tadesse"
                  />
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div>
                    <label className="block text-sm font-medium text-gray-700 mb-1">Phone Number</label>
                    <input
                      type="tel"
                      value={formData.phoneNumber}
                      onChange={(e) => handleChange('phoneNumber', e.target.value)}
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                      placeholder="0911223344"
                    />
                  </div>
                  <div>
                    <label className="block text-sm font-medium text-gray-700 mb-1">Email</label>
                    <input
                      type="email"
                      value={formData.email}
                      onChange={(e) => handleChange('email', e.target.value)}
                      className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                      placeholder="owner@pharmacy.et"
                    />
                    <p className="text-xs text-gray-500 mt-1">Fresh credentials will be sent here</p>
                  </div>
                </div>

                {/* Payment */}
                <div className="bg-amber-50 border border-amber-100 rounded-xl p-5">
                  <div className="flex items-start gap-3 mb-4">
                    <Phone className="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
                    <div>
                      <p className="text-sm font-medium text-gray-900">Initial Payment</p>
                      <p className="text-sm text-gray-600">{formatETB(amount)}</p>
                    </div>
                  </div>
                  <div className="flex items-start gap-3 mb-4">
                    <FileText className="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
                    <div>
                      <p className="text-sm font-medium text-gray-900">Deposit to</p>
                      <p className="text-sm text-gray-600">{config.recipientName}</p>
                      <p className="text-sm font-mono text-gray-900">{config.recipientPhone}</p>
                      <p className="text-xs text-amber-600 mt-1">Telebirr</p>
                    </div>
                  </div>
                  <div>
                    <label className="block text-sm font-medium text-gray-700 mb-1">Telebirr Receipt Link or SMS</label>
                    <ReceiptParser
                      initialValue={formData.receiptLink}
                      onReceiptParsed={(parsed) => {
                        setFormData((prev) => ({
                          ...prev,
                          receiptLink: parsed.receiptUrl || parsed.transactionReference || '',
                        }));
                        if (!parsed.receiptUrl) {
                          setError(
                            'Receipt parsed from SMS. Our team will verify against the official Ethio Telecom service.'
                          );
                        }
                      }}
                    />
                    <p className="text-xs text-amber-600 mt-1">
                      Only the official Ethio Telecom receipt link is verified — edited SMS text is never confirmed.
                    </p>
                  </div>
                </div>

                <div className="flex items-start gap-2">
                  <input
                    type="checkbox"
                    checked={formData.agreeToTerms}
                    onChange={(e) => handleChange('agreeToTerms', e.target.checked)}
                    className="w-4 h-4 text-blue-600 border-gray-300 rounded focus:ring-blue-500"
                  />
                  <label className="text-sm text-gray-600 leading-relaxed">
                    I agree to the <a href="#" className="text-blue-600 hover:underline">Terms of Service</a> and{' '}
                    <a href="#" className="text-blue-600 hover:underline">Privacy Policy</a>
                  </label>
                </div>

                {error && (
                  <div className="p-3 bg-red-50 border border-red-200 rounded-lg flex items-start gap-2">
                    <AlertTriangle className="w-4 h-4 text-red-500 shrink-0 mt-0.5" />
                    <span className="text-sm text-red-700">{error}</span>
                  </div>
                )}

                <button
                  type="submit"
                  disabled={loading}
                  className="w-full py-3 bg-blue-600 text-white font-semibold rounded-lg hover:bg-blue-700 disabled:opacity-50 disabled:cursor-not-allowed transition flex items-center justify-center gap-2"
                >
                  {loading ? (
                    <>
                      <Loader2 className="w-4 h-4 animate-spin" />
                      Submitting...
                    </>
                  ) : (
                    'Submit Application'
                  )}
                </button>
              </form>
            </>
          )}
        </div>

        {!submitted && plan && (
          <div className="bg-blue-50 rounded-xl p-5 border border-blue-100">
            <div className="flex items-start gap-3">
              <Shield className="w-5 h-5 text-blue-600 shrink-0 mt-0.5" />
              <div>
                <p className="text-sm font-medium text-gray-900">Selected Plan: {plan.name}</p>
                <p className="text-sm text-gray-600">{plan.price === 0 ? 'Free' : formatETB(plan.price)} per month</p>
                <p className="text-xs text-gray-500 mt-1">
                  Your application will be reviewed after payment verification. No account is created until approved.
                </p>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
};

export default RegistrationModal;
