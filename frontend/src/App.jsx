import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { ThemeProvider } from './context/ThemeContext';
import { ToastProvider } from './context/ToastContext';
import { AuthProvider } from './context/AuthContext';
import { ProtectedRoute, PublicOnlyRoute } from './routes/ProtectedRoute';
import AppLayout from './components/layout/AppLayout';
import LandingPage from './pages/LandingPage';
import LoginPage from './pages/LoginPage';
import RegisterPage from './pages/RegisterPage';
import ForgotPasswordPage from './pages/ForgotPasswordPage';
import ResetPasswordPage from './pages/ResetPasswordPage';
import DashboardPage from './pages/DashboardPage';
import ProfilePage from './pages/ProfilePage';
import SettingsPage from './pages/SettingsPage';
import GitHubAnalyticsPage from './pages/GitHubAnalyticsPage';
import CodingPlatformsPage from './pages/CodingPlatformsPage';
import SkillGapAnalyzerPage from './pages/SkillGapAnalyzerPage';
import CompareDevelopersPage from './pages/CompareDevelopersPage';
import JobAnalyzerPage from './pages/JobAnalyzerPage';
import RoadmapsPage from './pages/RoadmapsPage';
import AiAssistantPage from './pages/AiAssistantPage';
import JobTrackerPage from './pages/JobTrackerPage';
import GrowthTimelinePage from './pages/GrowthTimelinePage';

export default function App() {
  return (
    <ThemeProvider>
      <ToastProvider>
        <AuthProvider>
          <BrowserRouter>
            <Routes>
              {/* Public marketing & auth routes */}
              <Route path="/" element={<LandingPage />} />
              <Route element={<PublicOnlyRoute />}>
                <Route path="/login" element={<LoginPage />} />
                <Route path="/register" element={<RegisterPage />} />
                <Route path="/forgot-password" element={<ForgotPasswordPage />} />
                <Route path="/reset-password" element={<ResetPasswordPage />} />
              </Route>

              {/* Protected workspace routes */}
              <Route element={<ProtectedRoute />}>
                <Route element={<AppLayout />}>
                  <Route path="/dashboard" element={<DashboardPage />} />
                  <Route path="/profile" element={<ProfilePage />} />
                  <Route path="/settings" element={<SettingsPage />} />
                  <Route path="/github" element={<GitHubAnalyticsPage />} />
                  <Route path="/platforms" element={<CodingPlatformsPage />} />
                  <Route path="/skills" element={<SkillGapAnalyzerPage />} />
                  <Route path="/compare" element={<CompareDevelopersPage />} />
                  <Route path="/jobs/analyze" element={<JobAnalyzerPage />} />
                  <Route path="/roadmaps" element={<RoadmapsPage />} />
                  <Route path="/assistant" element={<AiAssistantPage />} />
                  <Route path="/applications" element={<JobTrackerPage />} />
                  <Route path="/timeline" element={<GrowthTimelinePage />} />
                </Route>
              </Route>

              <Route path="*" element={<Navigate to="/" replace />} />
            </Routes>
          </BrowserRouter>
        </AuthProvider>
      </ToastProvider>
    </ThemeProvider>
  );
}
