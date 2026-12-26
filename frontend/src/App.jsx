import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { AuthProvider } from './context/AuthContext.jsx'
import AppShell from './components/AppShell.jsx'
import ProtectedRoute from './components/ProtectedRoute.jsx'
import AskMatchPage from './pages/AskMatchPage.jsx'
import ChatPage from './pages/ChatPage.jsx'
import HomePage from './pages/HomePage.jsx'
import LeaderboardPage from './pages/LeaderboardPage.jsx'
import LiveMatchPage from './pages/LiveMatchPage.jsx'
import LoginPage from './pages/LoginPage.jsx'
import NotFoundPage from './pages/NotFoundPage.jsx'
import PredictionsPage from './pages/PredictionsPage.jsx'
import SignupPage from './pages/SignupPage.jsx'
import AdminPage from './pages/AdminPage.jsx'
import './App.css'
import './pages/pages.css'
import './pages/auth.css'

function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/signup" element={<SignupPage />} />
          <Route element={<AppShell />}>
            <Route index element={<HomePage />} />
            <Route path="/matches/:id" element={<LiveMatchPage />} />
            <Route path="/matches/:id/leaderboard" element={<LeaderboardPage />} />
            <Route
              path="/matches/:id/predictions"
              element={
                <ProtectedRoute requiredRole="FAN">
                  <PredictionsPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/matches/:id/chat"
              element={
                <ProtectedRoute requiredRole="FAN">
                  <ChatPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/matches/:id/ask"
              element={
                <ProtectedRoute>
                  <AskMatchPage />
                </ProtectedRoute>
              }
            />
            <Route
              path="/admin"
              element={
                <ProtectedRoute requiredRole="ADMIN">
                  <AdminPage />
                </ProtectedRoute>
              }
            />
            <Route path="/404" element={<NotFoundPage />} />
            <Route path="*" element={<Navigate to="/404" replace />} />
          </Route>
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  )
}

export default App
