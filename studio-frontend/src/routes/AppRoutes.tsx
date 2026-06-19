import React from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';

import LoginPage from '../pages/auth/LoginPage';
import SignupPage from '../pages/auth/SignupPage';

import DashboardPage from '../pages/studio/DashboardPage';
import ClientPage from '../pages/studio/ClientPage';
import EventPage from '../pages/studio/EventPage';
import FolderPage from '../pages/studio/FolderPage';

import PublicEventPage from '../pages/public/PublicEventPage';
import PublicFolderPage from '../pages/public/PublicFolderPage';

import ClientRegisterPage from '../pages/public/ClientRegisterPage';
import FollowPage from '../pages/public/FollowPage';
import GuestOtpPage from '../pages/public/GuestOtpPage';

import QuotationsPage from '../pages/studio/QuotationsPage';
import InvoicesPage from '../pages/studio/InvoicesPage';
import ExpensesPage from '../pages/studio/ExpensesPage';
import RevenuePage from '../pages/studio/RevenuePage';
import OrdersPage from '../pages/studio/OrdersPage';
import ProfilePage from '../pages/studio/ProfilePage';

import MainLayout from '../components/layout/MainLayout';
import { getAccessToken, getGuestAccessToken } from '../services/api';

// Guard for studio (photographer) routes
const PhotographerRoute = ({ children }: { children: React.ReactNode }) => {
  const token = getAccessToken();
  if (!token) return <Navigate to="/login" replace />;
  return <MainLayout>{children}</MainLayout>;
};

// Guard for gallery (guest) routes — redirects to OTP page if no guest token
const GuestRoute = ({ children, eventId }: { children: React.ReactNode; eventId?: string }) => {
  const token = getGuestAccessToken();
  if (!token) {
    return eventId
      ? <Navigate to={`/guest/${eventId}`} replace />
      : <Navigate to="/login" replace />;
  }
  return <>{children}</>;
};

const PublicLayout = ({ children }: { children: React.ReactNode }) => {
  return <MainLayout showSidebar={false}>{children}</MainLayout>;
};

const AppRoutes: React.FC = () => {
  return (
    <Router>
      <Routes>

        {/* AUTH — Photographer */}
        <Route path="/login" element={<LoginPage />} />
        <Route path="/signup" element={<SignupPage />} />

        {/* AUTH — Gallery Guest OTP */}
        <Route path="/guest/:eventId" element={<GuestOtpPage />} />

        {/* STUDIO — Photographer protected */}
        <Route path="/dashboard" element={<PhotographerRoute><DashboardPage /></PhotographerRoute>} />
        <Route path="/client/:id" element={<PhotographerRoute><ClientPage /></PhotographerRoute>} />
        <Route path="/event/:id" element={<PhotographerRoute><EventPage /></PhotographerRoute>} />
        <Route path="/folder/:id" element={<PhotographerRoute><FolderPage /></PhotographerRoute>} />

        <Route path="/studio/quotations" element={<PhotographerRoute><QuotationsPage /></PhotographerRoute>} />
        <Route path="/studio/bills" element={<PhotographerRoute><InvoicesPage /></PhotographerRoute>} />
        <Route path="/studio/expenses" element={<PhotographerRoute><ExpensesPage /></PhotographerRoute>} />
        <Route path="/studio/revenue" element={<PhotographerRoute><RevenuePage /></PhotographerRoute>} />
        <Route path="/studio/orders" element={<PhotographerRoute><OrdersPage /></PhotographerRoute>} />
        <Route path="/profile/:id" element={<PhotographerRoute><ProfilePage /></PhotographerRoute>} />

        {/* PUBLIC — Legacy access-token flow (unchanged) */}
        <Route path="/public/:token" element={<PublicLayout><ClientRegisterPage /></PublicLayout>} />
        <Route path="/public/:token/follow" element={<PublicLayout><FollowPage /></PublicLayout>} />
        <Route path="/public/:token/gallery" element={<PublicLayout><PublicEventPage /></PublicLayout>} />
        <Route path="/public/:token/folder/:folderId" element={<PublicLayout><PublicFolderPage /></PublicLayout>} />

        {/* GALLERY — Guest OTP-protected */}
        <Route path="/public/gallery/:eventId" element={<PublicLayout><PublicEventPage /></PublicLayout>} />

        {/* REDIRECTS */}
        <Route path="/" element={<Navigate to="/dashboard" replace />} />
        <Route path="*" element={<Navigate to="/dashboard" replace />} />

      </Routes>
    </Router>
  );
};

export default AppRoutes;
