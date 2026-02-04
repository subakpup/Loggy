import { BrowserRouter, Routes, Route, useLocation, Navigate } from 'react-router-dom';
// Pages
import {
  Welcome,
  Login,
  Signup,
  Main,
  Team,
  Meeting,
  MeetingRecord,
  Issue,
  Branch,
  Decision,
  DirectMessage,
  Search,
  History,
} from './pages';
// Components
import { DirectMessagePopup } from './components/chat';
import { ProtectedRoute } from './components/common';
import { AuthProvider } from './contexts/AuthContext';
import { TeamProvider } from './contexts/TeamContext';
import { UIProvider, useUI } from './contexts/UIContext';
import { DmWebSocketProvider } from './contexts/DmWebSocketContext';
import { NotificationProvider } from './contexts/NotificationContext';
import { DmSessionProvider } from './contexts/DmSessionContext';
// Hooks
import { useAuth } from './hooks';

function AppContent() {
  const { isAuthenticated } = useAuth();
  const { isBranchChatOpen } = useUI();
  const location = useLocation();
  const isDmPage = location.pathname.startsWith('/dm');

  return (
    <>
      <Routes>
        <Route path="/" element={<Welcome />} />
        <Route path="/login" element={<Login />} />
        <Route path="/signup" element={<Signup />} />

        {/* Protected Routes */}
        <Route path="/main" element={<ProtectedRoute><Main /></ProtectedRoute>} />
        <Route path="/search" element={<ProtectedRoute><Search /></ProtectedRoute>} />

        <Route path="/team/:teamId" element={<ProtectedRoute><Team /></ProtectedRoute>} />
        <Route path="/team/:teamId/meeting/:meetingId" element={<ProtectedRoute><Meeting /></ProtectedRoute>} />
        <Route path="/team/:teamId/meeting/:meetingId/record" element={<ProtectedRoute><MeetingRecord /></ProtectedRoute>} />
        <Route path="/team/:teamId/meeting/:meetingId/issue/:issueId" element={<ProtectedRoute><Issue /></ProtectedRoute>} />
        <Route path="/team/:teamId/meeting/:meetingId/issue/:issueId/branch/:branchId" element={<ProtectedRoute><Branch /></ProtectedRoute>} />
        <Route path="/team/:teamId/meeting/:meetingId/decision/:decisionId" element={<ProtectedRoute><Decision /></ProtectedRoute>} />
        <Route path="/team/:teamId/meeting/:meetingId/history" element={<ProtectedRoute><History /></ProtectedRoute>} />

        <Route path="/dm" element={<ProtectedRoute><DirectMessage /></ProtectedRoute>} />
        <Route path="/dm/:friendId" element={<ProtectedRoute><DirectMessage /></ProtectedRoute>} />

        {/* Catch-all: Redirect unknown routes to Main (which redirects to Login if not auth) */}
        <Route path="*" element={<Navigate to="/main" replace />} />
      </Routes>

      {isAuthenticated && !isDmPage && !isBranchChatOpen && <DirectMessagePopup />}
    </>
  );
}

function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <DmWebSocketProvider>
          <NotificationProvider>
            <DmSessionProvider>
              <TeamProvider>
                <UIProvider>
                  <AppContent />
                </UIProvider>
              </TeamProvider>
            </DmSessionProvider>
          </NotificationProvider>
        </DmWebSocketProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}

export default App;
