import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import AuthPage from './pages/AuthPage';
import Dashboard from './pages/Dashboard';
import TripGenerator from './pages/TripGenerator';
import TripView from './pages/TripView';
import TransitAdvisor from './pages/TransitAdvisor';
import Navbar from './components/Navbar';

/**
 * ProtectedRoute wrapper — redirects to login if no JWT token exists.
 * Checks localStorage for the token to determine authentication status.
 */
function ProtectedRoute({ children }) {
  const token = localStorage.getItem('token');
  if (!token) {
    return <Navigate to="/" replace />;
  }
  return children;
}

/**
 * Main App component with React Router setup.
 * 
 * Route Structure:
 *   /              -> AuthPage (login/register)
 *   /dashboard     -> Dashboard (protected)
 *   /create-trip   -> TripGenerator (protected)
 *   /trip/:id      -> TripView (protected)
 *   /transit       -> TransitAdvisor (protected)
 */
function App() {
  return (
    <Router>
      <Routes>
        {/* Public route */}
        <Route path="/" element={<AuthPage />} />

        {/* Protected routes — wrapped with Navbar */}
        <Route
          path="/dashboard"
          element={
            <ProtectedRoute>
              <Navbar />
              <Dashboard />
            </ProtectedRoute>
          }
        />
        <Route
          path="/create-trip"
          element={
            <ProtectedRoute>
              <Navbar />
              <TripGenerator />
            </ProtectedRoute>
          }
        />
        <Route
          path="/trip/:id"
          element={
            <ProtectedRoute>
              <Navbar />
              <TripView />
            </ProtectedRoute>
          }
        />
        <Route
          path="/transit"
          element={
            <ProtectedRoute>
              <Navbar />
              <TransitAdvisor />
            </ProtectedRoute>
          }
        />

        {/* Catch-all redirect */}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Router>
  );
}

export default App;
