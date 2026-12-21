import React, { useState, useEffect } from 'react';
import { useAuth } from '../../context/AuthContext';
import { api } from '../../utils/api';
import { formatETB } from '../../utils/format';
import {
  Shield,
  Users,
  ClipboardList,
  Car,
  Package,
  Phone,
  Mail,
  Rocket,
  Check,
  Crown,
  Edit2,
  Trash2,
  Save,
  X,
  Plus,
  AlertTriangle,
} from 'lucide-react';
import RegistrationModal from '../../components/RegistrationModal';

const getFeatureIcon = (feature) => {
  const iconMap = {
    'Up to 5 job cards': ClipboardList,
    'Up to 10 customers': Users,
    'Basic invoicing': Shield,
    'Email support': Mail,
    'Up to 25 job cards': ClipboardList,
    'Up to 50 customers': Users,
    'Advanced invoicing': Shield,
    'Inventory management': Package,
    'Priority email support': Phone,
    'Unlimited job cards': ClipboardList,
    'Unlimited customers': Users,
    'Full inventory': Package,
    'Phone & email support': Phone,
    'Multi-location': Rocket,
  };
  return iconMap[feature] || Check;
};

const EditPlanModal = ({ isOpen, onClose, plan, onSave }) => {
  const [formData, setFormData] = useState({
    name: plan?.name || '',
    description: plan?.description || '',
    price: plan?.price != null ? String(plan.price) : '',
    features: plan?.features ? plan.features.join('\n') : '',
    maxCustomers: plan?.limits?.maxCustomers != null ? String(plan.limits.maxCustomers) : '',
    maxJobCards: plan?.limits?.maxJobCards != null ? String(plan.limits.maxJobCards) : '',
    maxMechanics: plan?.limits?.maxMechanics != null ? String(plan.limits.maxMechanics) : '',
    maxVehicles: plan?.limits?.maxVehicles != null ? String(plan.limits.maxVehicles) : '',
    isActive: plan?.isActive ?? true,
    isPopular: plan?.isPopular ?? false,
  });
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSave = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const limits = {};
      if (formData.maxCustomers !== '') limits.maxCustomers = parseInt(formData.maxCustomers, 10) || -1;
      if (formData.maxJobCards !== '') limits.maxJobCards = parseInt(formData.maxJobCards, 10) || -1;
      if (formData.maxMechanics !== '') limits.maxMechanics = parseInt(formData.maxMechanics, 10) || -1;
      if (formData.maxVehicles !== '') limits.maxVehicles = parseInt(formData.maxVehicles, 10) || -1;

      const features = formData.features
        .split('\n')
        .map((f) => f.trim())
        .filter(Boolean);

      const updated = await api.put(`/api/v1/subscription-plans/${plan.id}`, {
        name: formData.name,
        description: formData.description,
        price: parseInt(formData.price, 10) || 0,
        currency: 'ETB',
        duration: 'monthly',
        features,
        limits,
        isActive: formData.isActive,
        isPopular: formData.isPopular,
      });

      onSave(updated);
      onClose();
    } catch (err) {
      setError(err.message || 'Failed to update plan');
    } finally {
      setLoading(false);
    }
  };

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center">
      <div className="fixed inset-0 bg-black/50 backdrop-blur-sm" onClick={onClose} />

      <div className="relative bg-white rounded-2xl shadow-2xl w-full max-w-lg max-h-[90vh] flex flex-col m-4">
        <div className="flex items-center justify-between p-6 border-b border-gray-200">
          <h2 className="text-xl font-bold text-gray-900">Edit Plan: {plan?.name}</h2>
          <button onClick={onClose} className="text-gray-400 hover:text-gray-600">
            <X className="w-6 h-6" />
          </button>
        </div>

        <div className="overflow-y-auto p-6">
          <form onSubmit={handleSave} className="space-y-5">
            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Plan Name</label>
              <input
                type="text"
                value={formData.name}
                onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                required
              />
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Description</label>
              <textarea
                value={formData.description}
                onChange={(e) => setFormData({ ...formData, description: e.target.value })}
                rows={3}
                className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                required
              />
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Price (ETB)</label>
              <input
                type="number"
                value={formData.price}
                onChange={(e) => setFormData({ ...formData, price: e.target.value })}
                className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                min="0"
                required
              />
              <p className="text-xs text-gray-500 mt-1">
                Set to {formData.name === 'Basic' ? '0 for free' : '0 to make free'}
              </p>
            </div>

            <div>
              <label className="block text-sm font-medium text-gray-700 mb-1">Features (one per line)</label>
              <textarea
                value={formData.features}
                onChange={(e) => setFormData({ ...formData, features: e.target.value })}
                rows={5}
                className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                placeholder="Up to 5 job cards\nUp to 10 customers"
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Max Customers</label>
                <input
                  type="number"
                  value={formData.maxCustomers}
                  onChange={(e) => setFormData({ ...formData, maxCustomers: e.target.value })}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                  min="-1"
                  placeholder="-1 for unlimited"
                />
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Max Job Cards</label>
                <input
                  type="number"
                  value={formData.maxJobCards}
                  onChange={(e) => setFormData({ ...formData, maxJobCards: e.target.value })}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                  min="-1"
                  placeholder="-1 for unlimited"
                />
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Max Mechanics</label>
                <input
                  type="number"
                  value={formData.maxMechanics}
                  onChange={(e) => setFormData({ ...formData, maxMechanics: e.target.value })}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                  min="-1"
                  placeholder="-1 for unlimited"
                />
              </div>
              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">Max Vehicles</label>
                <input
                  type="number"
                  value={formData.maxVehicles}
                  onChange={(e) => setFormData({ ...formData, maxVehicles: e.target.value })}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:ring-2 focus:ring-blue-500 focus:border-transparent outline-none"
                  min="-1"
                  placeholder="-1 for unlimited"
                />
              </div>
            </div>

            <div className="flex items-center gap-3">
              <input
                type="checkbox"
                checked={formData.isActive}
                onChange={(e) => setFormData({ ...formData, isActive: e.target.checked })}
                className="w-4 h-4 text-blue-600 border-gray-300 rounded focus:ring-blue-500"
              />
              <label className="text-sm text-gray-600">Active plan</label>
            </div>

            <div className="flex items-center gap-3">
              <input
                type="checkbox"
                checked={formData.isPopular}
                onChange={(e) => setFormData({ ...formData, isPopular: e.target.checked })}
                className="w-4 h-4 text-blue-600 border-gray-300 rounded focus:ring-blue-500"
              />
              <label className="text-sm text-gray-600">Mark as popular</label>
            </div>

            {error && (
              <div className="p-3 bg-red-50 border border-red-200 rounded-lg flex items-start gap-2">
                <AlertTriangle className="w-4 h-4 text-red-500 shrink-0 mt-0.5" />
                <span className="text-sm text-red-700">{error}</span>
              </div>
            )}

            <div className="flex space-x-3 pt-4">
              <button
                type="submit"
                disabled={loading}
                className="flex-1 px-4 py-2.5 bg-blue-600 text-white rounded-lg font-medium hover:bg-blue-700 disabled:opacity-50 disabled:cursor-not-allowed transition"
              >
                {loading ? <Save className="w-4 h-4 animate-spin" /> : 'Save Changes'}
              </button>
              <button
                type="button"
                onClick={onClose}
                className="px-4 py-2.5 bg-gray-100 text-gray-700 rounded-lg font-medium hover:bg-gray-200 transition"
              >
                Cancel
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
};

const Pricing = () => {
  const { currentUser, hasRole } = useAuth();
  const [plans, setPlans] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [selectedPlan, setSelectedPlan] = useState(null);
  const [editModalOpen, setEditModalOpen] = useState(false);
  const [editingPlan, setEditingPlan] = useState(null);

  const isAdmin = hasRole('admin') || hasRole('owner');

  useEffect(() => {
    const loadPlans = async () => {
      try {
        const data = await api.get('/subscription-plans');
        setPlans(Array.isArray(data) ? data : []);
      } catch (err) {
        setError(err.message || 'Failed to load plans');
      } finally {
        setLoading(false);
      }
    };

    loadPlans();
  }, []);

  const safePrice = (price) => {
    try {
      return price != null ? formatETB(price) : 'ETB 0.00';
    } catch {
      return 'ETB 0.00';
    }
  };

  const handleSelectPlan = (plan) => {
    setSelectedPlan(plan);
    setModalOpen(true);
  };

  const handleEditPlan = (plan) => {
    setEditingPlan(plan);
    setEditModalOpen(true);
  };

  const handleSavePlan = async (updated) => {
    setPlans((prev) => prev.map((p) => (p.id === updated.id ? updated : p)));
    setEditingPlan(null);
  };

  if (loading) {
    return (
      <div className="min-h-screen bg-gray-100 flex items-center justify-center">
        <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-blue-600"></div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="min-h-screen bg-gray-100 flex items-center justify-center p-4">
        <div className="bg-white rounded-xl shadow-sm p-8 max-w-md w-full text-center">
          <Shield className="w-12 h-12 text-red-500 mx-auto mb-4" />
          <h2 className="text-xl font-bold text-gray-800 mb-2">Failed to load plans</h2>
          <p className="text-gray-600 mb-6">{error}</p>
          <button
            onClick={() => window.location.reload()}
            className="px-6 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition"
          >
            Retry
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-white text-gray-900">
      <section className="px-4 py-12 sm:px-6 sm:py-20">
        <div className="max-w-7xl mx-auto">
          <div className="text-center mb-12">
            <div className="inline-flex items-center gap-2 bg-blue-50 text-blue-600 text-xs font-semibold px-3 py-1.5 rounded-full mb-6">
              Choose your plan
            </div>
            <h1 className="text-3xl sm:text-4xl font-bold text-gray-900 mb-3">Simple, transparent pricing</h1>
            <p className="text-lg text-gray-600 max-w-2xl mx-auto leading-relaxed">
              All prices are in Ethiopian Birr (ETB). No hidden fees. Cancel anytime.
            </p>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {plans.map((plan) => {
              const isPopular = plan.isPopular;
              const limits = plan.limits || {};
              const features = plan.features || [];

              return (
                <div
                  key={plan.id}
                  className={`bg-white border border-gray-200 rounded-2xl p-6 sm:p-8 relative ${
                    isPopular
                      ? 'border-blue-600 shadow-lg ring-2 ring-blue-500'
                      : 'hover:shadow-md hover:border-blue-200 transition'
                  }`}
                >
                  {isPopular && (
                    <div className="absolute -top-4 left-1/2 -translate-x-1/2 bg-blue-600 text-white text-xs font-bold px-3 py-1 rounded-full">
                      Most Popular
                    </div>
                  )}

                  {isAdmin && (
                    <div className="absolute top-4 right-4 flex gap-1">
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          handleEditPlan(plan);
                        }}
                        className="p-2 text-gray-400 hover:text-blue-600 hover:bg-blue-50 rounded-lg transition"
                        title="Edit plan"
                      >
                        <Edit2 className="w-4 h-4" />
                      </button>
                    </div>
                  )}

                  <div className="mb-6">
                    <h3 className="text-xl font-bold text-gray-900">{plan.name}</h3>
                    <p className="text-gray-500 text-sm mt-1">{plan.description}</p>
                    <div className="mt-4 flex items-baseline gap-1">
                      <span className="text-3xl font-extrabold text-gray-900">{safePrice(plan.price)}</span>
                      <span className="text-gray-500">/month</span>
                    </div>
                  </div>

                  <div className="space-y-3 mb-8">
                    {features.map((feature, idx) => {
                      const Icon = getFeatureIcon(feature);
                      return (
                        <div key={idx} className="flex items-start gap-3">
                          <div className="w-5 h-5 bg-green-100 text-green-600 rounded-lg flex items-center justify-center shrink-0 mt-0.5">
                            <Icon className="w-3 h-3" />
                          </div>
                          <span className="text-sm text-gray-700">{feature}</span>
                        </div>
                      );
                    })}
                  </div>

                  <div className="bg-gray-50 rounded-xl p-5 mb-8 border border-gray-100">
                    <h4 className="text-xs font-bold text-gray-500 uppercase tracking-wider mb-3">Included limits</h4>
                    <div className="space-y-2">
                      {limits.maxCustomers !== -1 && (
                        <div className="text-sm text-gray-600 flex justify-between">
                          <span>Customers</span>
                          <span className="font-medium">{limits.maxCustomers}</span>
                        </div>
                      )}
                      {limits.maxJobCards !== -1 && (
                        <div className="text-sm text-gray-600 flex justify-between">
                          <span>Job cards</span>
                          <span className="font-medium">{limits.maxJobCards}</span>
                        </div>
                      )}
                      {limits.maxMechanics !== -1 && (
                        <div className="text-sm text-gray-600 flex justify-between">
                          <span>Mechanics</span>
                          <span className="font-medium">{limits.maxMechanics}</span>
                        </div>
                      )}
                      {limits.maxVehicles !== -1 && (
                        <div className="text-sm text-gray-600 flex justify-between">
                          <span>Vehicles</span>
                          <span className="font-medium">{limits.maxVehicles}</span>
                        </div>
                      )}
                    </div>
                  </div>

                  <button
                    onClick={() => handleSelectPlan(plan)}
                    className={`w-full py-3.5 rounded-xl font-semibold transition ${
                      isPopular
                        ? 'bg-blue-600 text-white hover:bg-blue-700 shadow-lg shadow-blue-200'
                        : 'bg-white text-gray-900 border border-gray-200 hover:bg-gray-50'
                    }`}
                  >
                    {isPopular ? 'Start Free Trial' : 'Choose Plan'}
                  </button>
                </div>
              );
            })}
          </div>

          {isAdmin && (
            <div className="mt-8 flex justify-end">
              <button
                onClick={() => {
                  setEditingPlan(null);
                  setEditModalOpen(true);
                }}
                className="flex items-center space-x-2 px-4 py-2 bg-blue-600 text-white rounded-lg hover:bg-blue-700 transition"
              >
                <Plus className="w-4 h-4" />
                <span>Add New Plan</span>
              </button>
            </div>
          )}

          <div className="mt-12 text-center text-gray-500 text-sm">
            Already have an account?{' '}
            <a href="/login" className="text-blue-600 hover:text-blue-700 font-medium">
              Sign in
            </a>
          </div>
        </div>
      </section>

      <RegistrationModal
        isOpen={modalOpen}
        onClose={() => setModalOpen(false)}
        preselectedPlanId={selectedPlan?.id}
        onSuccess={() => {
          setModalOpen(false);
          setSelectedPlan(null);
        }}
      />

      <EditPlanModal
        isOpen={editModalOpen}
        onClose={() => setEditModalOpen(false)}
        plan={editingPlan}
        onSave={handleSavePlan}
      />
    </div>
  );
};

export default Pricing;
