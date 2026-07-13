import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { AuthProvider, useAuth } from './hooks/useAuth'
import { useHouseholdSSE } from './hooks/useHouseholdSSE'
import Layout from './components/ui/Layout'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import JoinPage from './pages/JoinPage'
import PlannerPage from './pages/PlannerPage'
import LibraryPage from './pages/LibraryPage'
import PantryPage from './pages/PantryPage'
import SuggestionsPage from './pages/SuggestionsPage'
import HouseholdPage from './pages/HouseholdPage'

function AppInner() {
  const { isAuthenticated } = useAuth()
  useHouseholdSSE()

  // /join is always accessible — handles both auth states internally
  return (
    <Routes>
      <Route path="/join" element={<JoinPage />} />
      {isAuthenticated ? (
        <>
          <Route path="/login" element={<Navigate to="/" replace />} />
          <Route path="/register" element={<Navigate to="/" replace />} />
          <Route path="/" element={<Layout><PlannerPage /></Layout>} />
          <Route path="/library" element={<Layout><LibraryPage /></Layout>} />
          <Route path="/pantry" element={<Layout><PantryPage /></Layout>} />
          <Route path="/suggestions" element={<Layout><SuggestionsPage /></Layout>} />
          <Route path="/household" element={<Layout><HouseholdPage /></Layout>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </>
      ) : (
        <>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="*" element={<Navigate to="/login" replace />} />
        </>
      )}
    </Routes>
  )
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <AppInner />
      </BrowserRouter>
    </AuthProvider>
  )
}
