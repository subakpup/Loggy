import { BrowserRouter, Routes, Route, useLocation, Navigate } from 'react-router-dom';
// Pages
import {
  Login,
  Signup,
  Home,
  Team,
  Meeting,
  MeetingRecord,
  Issue,
  Branch,
  Decision,
  DirectMessage,
  Search,
  FindPassword,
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
        <Route path="/" element={<Home />} />
        <Route path="/login" element={<Login />} />
        <Route path="/signup" element={<Signup />} />
        <Route path="/find-password" element={<FindPassword />} />

        {/* Redirect /main to / */}
        <Route path="/main" element={<Navigate to="/" replace />} />
        <Route path="/search" element={<ProtectedRoute><Search /></ProtectedRoute>} />

        <Route path="/team/:teamId" element={<ProtectedRoute><Team /></ProtectedRoute>} />
        <Route path="/team/:teamId/meeting/:meetingId" element={<ProtectedRoute><Meeting /></ProtectedRoute>} />
        <Route path="/team/:teamId/meeting/:meetingId/record" element={<ProtectedRoute><MeetingRecord /></ProtectedRoute>} />
        <Route path="/team/:teamId/meeting/:meetingId/issue/:issueId" element={<ProtectedRoute><Issue /></ProtectedRoute>} />
        <Route path="/team/:teamId/meeting/:meetingId/issue/:issueId/branch/:branchId" element={<ProtectedRoute><Branch /></ProtectedRoute>} />
        <Route path="/team/:teamId/meeting/:meetingId/decision/:decisionId" element={<ProtectedRoute><Decision /></ProtectedRoute>} />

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
