import { lazy, Suspense } from 'react';
import { Navigate, Route, Routes } from 'react-router';
import { AppLayout, RequireAuth } from './components/layouts';
import { Loading } from './components/ui';
import { ForgotPasswordPage, LoginPage, RegisterPage, ResetPasswordPage, VerifyEmailPage } from './pages/AuthPages';
import { LandingPage } from './pages/LandingPage';
import { NotFoundPage } from './pages/NotFoundPage';

const PublicInvitePage = lazy(() => import('./pages/PublicInvitePage'));
const WeddingsPage = lazy(() => import('./pages/WeddingsPage'));
const AccountPage = lazy(() => import('./pages/AccountPage'));
const NotificationsPage = lazy(() => import('./pages/NotificationsPage'));
const AcceptTeamInvitePage = lazy(() => import('./pages/AcceptTeamInvitePage'));
const WeddingPage = lazy(() => import('./pages/wedding/WeddingPage'));
const OverviewTab = lazy(() => import('./pages/wedding/OverviewTab'));
const GuestsTab = lazy(() => import('./pages/wedding/GuestsTab'));
const ScheduleTab = lazy(() => import('./pages/wedding/ScheduleTab'));
const TeamTab = lazy(() => import('./pages/wedding/TeamTab'));
const SettingsTab = lazy(() => import('./pages/wedding/SettingsTab'));

export function App() {
  return (
    <Suspense fallback={<Loading />}>
      <Routes>
        <Route path="/" element={<LandingPage />} />
        <Route path="/entrar" element={<LoginPage />} />
        <Route path="/criar-conta" element={<RegisterPage />} />
        <Route path="/confirmar-email" element={<VerifyEmailPage />} />
        <Route path="/esqueci-senha" element={<ForgotPasswordPage />} />
        <Route path="/redefinir-senha" element={<ResetPasswordPage />} />
        <Route path="/convite" element={<PublicInvitePage />} />
        <Route element={<RequireAuth />}>
          <Route path="/convite-equipe" element={<AcceptTeamInvitePage />} />
          <Route path="/app" element={<AppLayout />}>
            <Route index element={<WeddingsPage />} />
            <Route path="avisos" element={<NotificationsPage />} />
            <Route path="conta" element={<AccountPage />} />
            <Route path="casamentos/:weddingId" element={<WeddingPage />}>
              <Route index element={<OverviewTab />} />
              <Route path="convidados" element={<GuestsTab />} />
              <Route path="programacao" element={<ScheduleTab />} />
              <Route path="equipe" element={<TeamTab />} />
              <Route path="dados" element={<SettingsTab />} />
            </Route>
            <Route path="*" element={<Navigate to="/app" replace />} />
          </Route>
        </Route>
        <Route path="*" element={<NotFoundPage />} />
      </Routes>
    </Suspense>
  );
}
