import React from 'react';
import { ArrowRight, CheckCircle2, Calendar, ClipboardList, DollarSign, Package, Users, BarChart3, Car, Shield, Wrench, HelpCircle, CreditCard, Facebook, Twitter, Linkedin } from 'lucide-react';

const features = [
  {
    icon: Calendar,
    title: 'Appointments',
    description: 'Schedule and manage service bookings with an easy calendar view.',
  },
  {
    icon: ClipboardList,
    title: 'Job Cards',
    description: 'Track every repair from intake to completion with detailed job cards.',
  },
  {
    icon: Car,
    title: 'Customers & Vehicles',
    description: 'Full customer records linked to vehicle history and service logs.',
  },
  {
    icon: DollarSign,
    title: 'Billing & Invoices',
    description: 'Generate invoices, track payments, and manage outstanding dues.',
  },
  {
    icon: Package,
    title: 'Inventory',
    description: 'Monitor parts stock levels and low-inventory alerts.',
  },
  {
    icon: BarChart3,
    title: 'Reports',
    description: 'Business insights on revenue, jobs, and staff performance.',
  },
];

const checklist = [
  'Set up in under 5 minutes',
  'Access from shop, home, or mobile',
  'Role-based access for mechanics, admin, and staff',
  'Automatic backups included',
];

const stats = [
  { value: '500+', label: 'Garages using GarageManager' },
  { value: '10K+', label: 'Jobs tracked monthly' },
  { value: '98%', label: 'Customer satisfaction' },
  { value: '24/7', label: 'Support available' },
];

const faqs = [
  {
    question: 'How long does it take to get started?',
    answer: 'Most shops are up and running in under 5 minutes. Just sign in, add your first customer or job card, and you\'re ready to go.',
  },
  {
    question: 'Is my data secure?',
    answer: 'Yes. We use industry-standard encryption, automatic backups, and role-based access to keep your data safe. Only authorized staff can access sensitive information.',
  },
  {
    question: 'Can I use it on multiple devices?',
    answer: 'Absolutely. Access your dashboard from any device — desktop, tablet, or mobile. Your data syncs automatically across all devices.',
  },
  {
    question: 'What happens to my data if I cancel?',
    answer: 'Your data belongs to you. You can export all your data at any time. We never hold your data hostage.',
  },
];

const Landing = ({ onSignIn, onRegister }) => {
  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      {/* Nav */}
      <header className="sticky top-0 z-50 bg-white/80 backdrop-blur-md border-b border-slate-200">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <div className="w-8 h-8 bg-blue-600 rounded-lg flex items-center justify-center">
              <Car className="w-5 h-5 text-white" />
            </div>
            <span className="text-lg font-bold text-slate-900 tracking-tight">GarageManager</span>
          </div>
          <div className="flex items-center gap-4">
            <button
              onClick={onSignIn}
              className="flex items-center gap-2 bg-blue-600 hover:bg-blue-700 text-white text-sm font-semibold px-5 py-2.5 rounded-lg transition min-h-[44px]"
            >
              Sign in
              <ArrowRight className="w-4 h-4" />
            </button>
          </div>
        </div>
      </header>

      {/* Hero */}
      <section className="px-4 pt-12 sm:pt-24 pb-16 sm:pb-24">
        <div className="max-w-7xl mx-auto">
          <div className="grid lg:grid-cols-2 gap-8 sm:gap-12 items-center">
            <div className="space-y-6">
              <div className="inline-flex items-center gap-2 bg-blue-50 text-blue-700 text-xs font-semibold px-3 py-1.5 rounded-full mb-2">
                <Shield className="w-3 h-3" />
                Trusted by auto repair shops
              </div>
              <h1 className="text-3xl sm:text-4xl md:text-5xl font-extrabold tracking-tight leading-[1.1] text-slate-900">
                Save 10+ hours weekly with <span className="text-blue-600">smart garage management</span>
              </h1>
              <p className="text-lg sm:text-xl text-slate-600 leading-relaxed">
                Appointments, job cards, billing, inventory, and staff — manage
                the whole operation without spreadsheets. Focus on repairs, not paperwork.
              </p>

              <div className="mt-8 flex flex-col sm:flex-row items-center gap-4">
                <button
                  onClick={onSignIn}
                  className="w-full sm:w-auto inline-flex items-center justify-center gap-2 bg-blue-600 hover:bg-blue-700 text-white font-semibold px-8 py-4 rounded-xl transition shadow-lg shadow-blue-200 min-h-[48px]"
                >
                  Get started free
                  <ArrowRight className="w-5 h-5" />
                </button>
                {onRegister && (
                  <button
                    onClick={onRegister}
                    className="w-full sm:w-auto inline-flex items-center justify-center gap-2 bg-white hover:bg-slate-50 text-slate-700 font-semibold px-8 py-4 rounded-xl transition border border-slate-200 shadow-sm min-h-[48px]"
                  >
                    Create account
                    <ArrowRight className="w-5 h-5" />
                  </button>
                )}
              </div>

              <ul className="mt-8 flex flex-col gap-3 text-sm text-slate-600">
                {checklist.map((item) => (
                  <li key={item} className="flex items-center gap-2.5">
                    <CheckCircle2 className="w-4 h-4 text-green-600 shrink-0" />
                    {item}
                  </li>
                ))}
              </ul>
            </div>

            {/* Hero visual - garage image */}
            <div className="relative">
              <div className="absolute inset-0 bg-gradient-to-br from-blue-50 to-indigo-100 rounded-3xl blur-2xl"></div>
              <div className="relative bg-white border border-slate-200 rounded-2xl shadow-xl overflow-hidden">
                <img
                  src="/garage.jpg"
                  alt="Auto repair garage with workbenches and cars on lifts"
                  className="w-full h-auto object-cover"
                />
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Stats */}
      <section className="bg-white border-y border-slate-200 px-4 py-12 sm:px-6 sm:py-16">
        <div className="max-w-7xl mx-auto">
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-8">
            {stats.map((stat) => (
              <div key={stat.label} className="text-center">
                <div className="text-3xl sm:text-4xl font-bold text-blue-600 mb-2">{stat.value}</div>
                <div className="text-sm text-slate-600">{stat.label}</div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Features */}
      <section className="bg-slate-50 px-4 py-16 sm:px-6 sm:py-20">
        <div className="max-w-7xl mx-auto">
          <div className="text-center mb-12">
            <h2 className="text-2xl sm:text-3xl font-bold text-slate-900 mb-3">Everything your shop needs</h2>
            <p className="text-slate-600 max-w-2xl mx-auto">
              From the front desk to the service bay, manage the whole operation without spreadsheets.
            </p>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
            {features.map(({ icon: Icon, title, description }) => (
              <div
                key={title}
                className="bg-white border border-slate-200 rounded-2xl p-5 sm:p-6 hover:shadow-lg hover:border-blue-200 transition group"
              >
                <div className="w-10 h-10 bg-blue-50 rounded-xl flex items-center justify-center text-blue-600 mb-4 group-hover:bg-blue-600 group-hover:text-white transition">
                  <Icon className="w-5 h-5" />
                </div>
                <h3 className="text-base sm:text-lg font-semibold text-slate-900 mb-2">{title}</h3>
                <p className="text-sm text-slate-600 leading-relaxed">{description}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* FAQ */}
      <section className="bg-slate-50 px-4 py-16 sm:px-6 sm:py-20">
        <div className="max-w-3xl mx-auto">
          <div className="text-center mb-12">
            <div className="inline-flex items-center gap-2 bg-blue-50 text-blue-700 text-xs font-semibold px-3 py-1.5 rounded-full mb-4">
              <HelpCircle className="w-3 h-3" />
              FAQ
            </div>
            <h2 className="text-2xl sm:text-3xl font-bold text-slate-900 mb-3">Common questions</h2>
            <p className="text-slate-600">
              Everything you need to know about GarageManager.
            </p>
          </div>
          <div className="space-y-4">
            {faqs.map((faq, index) => (
              <div
                key={index}
                className="bg-white border border-slate-200 rounded-xl p-5 hover:shadow-md transition"
              >
                <h3 className="font-semibold text-slate-900 mb-2">{faq.question}</h3>
                <p className="text-slate-600 text-sm leading-relaxed">{faq.answer}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Pricing */}
      <section className="bg-white px-4 py-16 sm:px-6 sm:py-20">
        <div className="max-w-7xl mx-auto">
          <div className="text-center mb-12">
            <div className="inline-flex items-center gap-2 bg-green-50 text-green-700 text-xs font-semibold px-3 py-1.5 rounded-full mb-4">
              <CreditCard className="w-3 h-3" />
              Simple pricing
            </div>
            <h2 className="text-2xl sm:text-3xl font-bold text-slate-900 mb-3">Start free, scale as you grow</h2>
            <p className="text-slate-600 max-w-2xl mx-auto">
              No credit card required. Upgrade when you're ready.
            </p>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6 max-w-5xl mx-auto">
            <div className="bg-slate-50 border border-slate-200 rounded-2xl p-6 hover:shadow-lg transition">
              <div className="text-sm font-semibold text-slate-600 mb-2">Starter</div>
              <div className="text-3xl font-bold text-slate-900 mb-1">Free</div>
              <div className="text-sm text-slate-500 mb-6">Forever</div>
              <ul className="space-y-3 mb-6">
                <li className="flex items-center gap-2 text-sm text-slate-600">
                  <CheckCircle2 className="w-4 h-4 text-green-600 shrink-0" />
                  Up to 50 job cards/month
                </li>
                <li className="flex items-center gap-2 text-sm text-slate-600">
                  <CheckCircle2 className="w-4 h-4 text-green-600 shrink-0" />
                  2 team members
                </li>
                <li className="flex items-center gap-2 text-sm text-slate-600">
                  <CheckCircle2 className="w-4 h-4 text-green-600 shrink-0" />
                  Basic inventory tracking
                </li>
              </ul>
              <button
                onClick={onSignIn}
                className="w-full bg-white border border-slate-200 text-slate-700 font-semibold px-6 py-3 rounded-xl hover:bg-slate-100 transition"
              >
                Get started
              </button>
            </div>
            <div className="bg-blue-600 border-2 border-blue-600 rounded-2xl p-6 relative shadow-xl">
              <div className="absolute -top-3 left-1/2 -translate-x-1/2 bg-blue-500 text-white text-xs font-semibold px-3 py-1 rounded-full">
                Most popular
              </div>
              <div className="text-sm font-semibold text-blue-100 mb-2">Professional</div>
              <div className="text-3xl font-bold text-white mb-1">$49</div>
              <div className="text-sm text-blue-200 mb-6">/month</div>
              <ul className="space-y-3 mb-6">
                <li className="flex items-center gap-2 text-sm text-white">
                  <CheckCircle2 className="w-4 h-4 text-blue-200 shrink-0" />
                  Unlimited job cards
                </li>
                <li className="flex items-center gap-2 text-sm text-white">
                  <CheckCircle2 className="w-4 h-4 text-blue-200 shrink-0" />
                  Up to 10 team members
                </li>
                <li className="flex items-center gap-2 text-sm text-white">
                  <CheckCircle2 className="w-4 h-4 text-blue-200 shrink-0" />
                  Advanced inventory & alerts
                </li>
                <li className="flex items-center gap-2 text-sm text-white">
                  <CheckCircle2 className="w-4 h-4 text-blue-200 shrink-0" />
                  Priority support
                </li>
              </ul>
              <button
                onClick={onSignIn}
                className="w-full bg-white text-blue-700 font-semibold px-6 py-3 rounded-xl hover:bg-blue-50 transition"
              >
                Start trial
              </button>
            </div>
            <div className="bg-slate-50 border border-slate-200 rounded-2xl p-6 hover:shadow-lg transition">
              <div className="text-sm font-semibold text-slate-600 mb-2">Enterprise</div>
              <div className="text-3xl font-bold text-slate-900 mb-1">Custom</div>
              <div className="text-sm text-slate-500 mb-6">Contact us</div>
              <ul className="space-y-3 mb-6">
                <li className="flex items-center gap-2 text-sm text-slate-600">
                  <CheckCircle2 className="w-4 h-4 text-green-600 shrink-0" />
                  Everything in Pro
                </li>
                <li className="flex items-center gap-2 text-sm text-slate-600">
                  <CheckCircle2 className="w-4 h-4 text-green-600 shrink-0" />
                  Unlimited team members
                </li>
                <li className="flex items-center gap-2 text-sm text-slate-600">
                  <CheckCircle2 className="w-4 h-4 text-green-600 shrink-0" />
                  Custom integrations
                </li>
                <li className="flex items-center gap-2 text-sm text-slate-600">
                  <CheckCircle2 className="w-4 h-4 text-green-600 shrink-0" />
                  Dedicated account manager
                </li>
              </ul>
              <button className="w-full bg-white border border-slate-200 text-slate-700 font-semibold px-6 py-3 rounded-xl hover:bg-slate-100 transition">
                Contact sales
              </button>
            </div>
          </div>
        </div>
      </section>

      {/* CTA */}
      <section className="px-4 py-16 sm:px-6 sm:py-20">
        <div className="max-w-2xl mx-auto bg-blue-600 rounded-2xl p-6 sm:p-10 text-center relative overflow-hidden">
          <div className="absolute inset-0 bg-blue-500/10"></div>
          <h2 className="text-2xl sm:text-3xl font-bold text-white mb-3 relative z-10">Ready to streamline your garage?</h2>
          <p className="text-blue-100 mb-6 relative z-10 max-w-md mx-auto sm:max-w-lg">
            Sign in to access your dashboard and start managing jobs, customers, and billing today.
          </p>
          <button
            onClick={onSignIn}
            className="w-full sm:w-auto inline-flex items-center justify-center gap-2 bg-white text-blue-700 font-semibold px-8 py-4 rounded-xl hover:bg-blue-50 transition shadow-lg min-h-[48px] relative z-10"
          >
            Sign in to dashboard
            <ArrowRight className="w-5 h-5" />
          </button>
        </div>
      </section>

      {/* Footer */}
      <footer className="border-t border-slate-200 bg-white px-4 py-12 sm:px-6 sm:py-16">
        <div className="max-w-7xl mx-auto">
          <div className="grid grid-cols-1 md:grid-cols-4 gap-8 mb-8">
            <div className="space-y-4">
              <div className="flex items-center gap-2">
                <div className="w-8 h-8 bg-blue-600 rounded-lg flex items-center justify-center">
                  <Car className="w-5 h-5 text-white" />
                </div>
                <span className="text-lg font-bold text-slate-900 tracking-tight">GarageManager</span>
              </div>
              <p className="text-sm text-slate-600">The complete management solution for auto repair shops.</p>
              <div className="flex items-center gap-3">
                <a href="#" className="text-slate-400 hover:text-blue-600 transition">
                  <Facebook className="w-5 h-5" />
                </a>
                <a href="#" className="text-slate-400 hover:text-blue-600 transition">
                  <Twitter className="w-5 h-5" />
                </a>
                <a href="#" className="text-slate-400 hover:text-blue-600 transition">
                  <Linkedin className="w-5 h-5" />
                </a>
              </div>
            </div>
            <div>
              <h4 className="font-semibold text-slate-900 mb-4">Product</h4>
              <ul className="space-y-3 text-sm text-slate-600">
                <li><a href="#" className="hover:text-blue-600 transition">Features</a></li>
                <li><a href="#" className="hover:text-blue-600 transition">Pricing</a></li>
                <li><a href="#" className="hover:text-blue-600 transition">Updates</a></li>
              </ul>
            </div>
            <div>
              <h4 className="font-semibold text-slate-900 mb-4">Support</h4>
              <ul className="space-y-3 text-sm text-slate-600">
                <li><a href="#" className="hover:text-blue-600 transition">Help Center</a></li>
                <li><a href="#" className="hover:text-blue-600 transition">Contact Us</a></li>
                <li><a href="#" className="hover:text-blue-600 transition">Status</a></li>
              </ul>
            </div>
            <div>
              <h4 className="font-semibold text-slate-900 mb-4">Legal</h4>
              <ul className="space-y-3 text-sm text-slate-600">
                <li><a href="#" className="hover:text-blue-600 transition">Privacy Policy</a></li>
                <li><a href="#" className="hover:text-blue-600 transition">Terms of Service</a></li>
              </ul>
            </div>
          </div>
          <div className="border-t border-slate-200 pt-8 flex flex-col sm:flex-row items-center justify-between gap-4 text-sm text-slate-500">
            <span>© {new Date().getFullYear()} GarageManager. All rights reserved.</span>
            <span className="font-medium">Built for auto repair shops</span>
          </div>
        </div>
      </footer>
    </div>
  );
};

export default Landing;
