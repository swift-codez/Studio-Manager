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

import QuotationsPage from '../pages/studio/QuotationsPage';
import InvoicesPage from '../pages/studio/InvoicesPage';
import ExpensesPage from '../pages/studio/ExpensesPage';
import RevenuePage from '../pages/studio/RevenuePage';
import OrdersPage from '../pages/studio/OrdersPage';

import MainLayout from '../components/layout/MainLayout';



/* ---------------------------------- */
/* PROTECTED ROUTE (PHOTOGRAPHER) */
/* ---------------------------------- */

const ProtectedRoute = ({ children }: { children: React.ReactNode }) => {

  const token = localStorage.getItem('token');

  if (!token) {
    return <Navigate to="/login" replace />;
  }

  return (
    <MainLayout>
      {children}
    </MainLayout>
  );

};



/* ---------------------------------- */
/* PUBLIC ROUTE LAYOUT (CLIENT) */
/* ---------------------------------- */

const PublicLayout = ({ children }: { children: React.ReactNode }) => {

  return (
    <MainLayout showSidebar={false}>
      {children}
    </MainLayout>
  );

};



/* ---------------------------------- */
/* ROUTES */
/* ---------------------------------- */

const AppRoutes: React.FC = () => {

  return (

    <Router>

      <Routes>

        {/* ---------------- AUTH ---------------- */}

        <Route path="/login" element={<LoginPage />} />
        <Route path="/signup" element={<SignupPage />} />


        {/* ---------------- DASHBOARD (PHOTOGRAPHER) ---------------- */}

        <Route
          path="/dashboard"
          element={
            <ProtectedRoute>
              <DashboardPage />
            </ProtectedRoute>
          }
        />

        <Route
          path="/client/:id"
          element={
            <ProtectedRoute>
              <ClientPage />
            </ProtectedRoute>
          }
        />

        <Route
          path="/event/:id"
          element={
            <ProtectedRoute>
              <EventPage />
            </ProtectedRoute>
          }
        />

        <Route
          path="/folder/:id"
          element={
            <ProtectedRoute>
              <FolderPage />
            </ProtectedRoute>
          }
        />


        {/* ---------------- STUDIO MANAGEMENT ---------------- */}

        <Route
          path="/studio/quotations"
          element={
            <ProtectedRoute>
              <QuotationsPage />
            </ProtectedRoute>
          }
        />

        <Route
          path="/studio/bills"
          element={
            <ProtectedRoute>
              <InvoicesPage />
            </ProtectedRoute>
          }
        />

        <Route
          path="/studio/expenses"
          element={
            <ProtectedRoute>
              <ExpensesPage />
            </ProtectedRoute>
          }
        />

        <Route
          path="/studio/revenue"
          element={
            <ProtectedRoute>
              <RevenuePage />
            </ProtectedRoute>
          }
        />

        <Route
          path="/studio/orders"
          element={
            <ProtectedRoute>
              <OrdersPage />
            </ProtectedRoute>
          }
        />


        {/* ---------------- CLIENT PUBLIC FLOW ---------------- */}

        {/* Step 1: Client Register */}
        <Route
          path="/public/:token"
          element={
            <PublicLayout>
              <ClientRegisterPage />
            </PublicLayout>
          }
        />

        {/* Step 2: Follow Instagram */}
        <Route
          path="/public/:token/follow"
          element={
            <PublicLayout>
              <FollowPage />
            </PublicLayout>
          }
        />

        {/* Step 3: Gallery */}
        <Route
          path="/public/:token/gallery"
          element={
            <PublicLayout>
              <PublicEventPage />
            </PublicLayout>
          }
        />

        {/* Step 4: Folder Photos */}
        <Route
          path="/public/:token/folder/:folderId"
          element={
            <PublicLayout>
              <PublicFolderPage />
            </PublicLayout>
          }
        />


        {/* ---------------- REDIRECTS ---------------- */}

        <Route path="/" element={<Navigate to="/dashboard" replace />} />

        <Route path="*" element={<Navigate to="/dashboard" replace />} />

      </Routes>

    </Router>

  );

};

export default AppRoutes;