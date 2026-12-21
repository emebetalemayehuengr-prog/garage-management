import React, { useEffect, useState } from 'react';
import { Toaster } from 'react-hot-toast';
import { useAuthStore } from './stores/authStore';
import Dashboard from './components/Dashboard';
import Login from './components/Login';
import Landing from './components/Landing';
import RegistrationModal from './components/RegistrationModal';
import ChangePassword from './components/pages/ChangePassword';
import { ErrorBoundary } from './components/ErrorBoundary';

const AppContent = () => {
  const { currentUser, logout, forcePasswordChange } = useAuthStore();
  const [showLogin, setShowLogin] = useState(false);
  const [showRegister, setShowRegister] = useState(false);

  if (currentUser && forcePasswordChange) {
    return <ChangePassword onComplete={() => useAuthStore.getState().setForcePasswordChange(false)} />;
  }

  if (currentUser) {
    return <Dashboard currentUser={currentUser} onLogout={logout} />;
  }

  return (
    <>
      {showRegister ? (
        <RegistrationModal
          isOpen={showRegister}
          onClose={() => {
            setShowRegister(false);
            setShowLogin(true);
          }}
          onSuccess={() => {
            // Keep modal open to show registration confirmation.
            // User dismisses via the Done button (onClose above).
          }}
        />
      ) : showLogin ? (
        <Login onBack={() => setShowLogin(false)} />
      ) : (
        <Landing onSignIn={() => setShowLogin(true)} onRegister={() => setShowRegister(true)} />
      )}
    </>
  );
};

function App() {
  const { darkMode, toggleDarkMode } = useAuthStore();

  useEffect(() => {
    if (darkMode) {
      document.documentElement.classList.add('dark');
    } else {
      document.documentElement.classList.remove('dark');
    }
  }, [darkMode]);

  return (
    <>
      <ErrorBoundary>
        <AppContent />
      </ErrorBoundary>
      <Toaster position="top-right" toastOptions={{ duration: 4000 }} />
    </>
  );
}

export default App;
