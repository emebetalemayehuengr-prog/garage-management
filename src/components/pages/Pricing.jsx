import React, { useState, useEffect } from 'react';
import { api } from '../../utils/api';
import { formatETB } from '../../utils/format';
import { Shield, Users, ClipboardList, Car, Package, Phone, Mail, Rocket, Check, Crown } from 'lucide-react';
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

const Pricing = () => {
  const [plans, setPlans] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [selectedPlan, setSelectedPlan] = useState(null);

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
        onSuccess={() => {
          setModalOpen(false);
          setSelectedPlan(null);
        }}
      />
    </div>
  );
};

export default Pricing;
