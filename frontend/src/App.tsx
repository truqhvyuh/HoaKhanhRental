
import './App.css'
import { Routes, Route, useLocation } from 'react-router-dom'
import HomePage from './views/pages/listing/HomePage'
import RoomDetailPage from './views/pages/listing/RoomDetailPage'
import LoginPage from './views/pages/account/LoginPage'
import ProfilePage from './views/pages/account/ProfilePage'
import RegisterPage from './views/pages/account/RegisterPage'
import ProtectedRoute from './views/components/account/ProtectedRoute'
import LandlordDashboardPage from './views/pages/room/LandlordDashboardPage'
import CreateRoomPage from './views/pages/room/CreateRoomPage'
import LandlordRoomDetailPage from './views/pages/room/LandlordRoomDetailPage'
import EditRoomPage from './views/pages/room/EditRoomPage'
import AdminDashboardPage from './views/pages/listing/AdminDashboardPage'
import SiteHeader from './views/components/layout/SiteHeader'
import SiteFooter from './views/components/layout/SiteFooter'
import VerificationPage from './views/pages/account/VerificationPage'
import AdminVerificationsPage from './views/pages/account/AdminVerificationsPage'
import AdminUsersPage from './views/pages/account/AdminUsersPage'
import AreasPage from './views/pages/room/AreasPage'
import AdminAmenitiesPage from './views/pages/room/AdminAmenitiesPage'
import AdminReportsPage from './views/pages/listing/AdminReportsPage'
import StatisticsPage from './views/pages/listing/StatisticsPage'
import FavoritesPage from './views/pages/listing/FavoritesPage'
import ContactRequestsPage from './views/pages/listing/ContactRequestsPage'
import LandlordContactRequestsPage from './views/pages/listing/LandlordContactRequestsPage'
import NotificationsPage from './views/pages/account/NotificationsPage'
import BillingPage from './views/pages/billing/BillingPage'
import ReservationsPage from './views/pages/billing/ReservationsPage'
import RentalOperationsPage from './views/pages/billing/RentalOperationsPage'
import MessagesPage from './views/pages/listing/MessagesPage'
import ReviewsPage from './views/pages/listing/ReviewsPage'
import OperatingExpensesPage from './views/pages/listing/OperatingExpensesPage'
import AdminLoginLogsPage from './views/pages/account/AdminLoginLogsPage'

function App() {
  const location = useLocation()
  return (
    <>
      <SiteHeader />
      <div className="page-enter" key={location.pathname}>
      <Routes>
      <Route path="/" element={<HomePage />} />

      <Route
        path="/rooms/:id"
        element={<RoomDetailPage />}
      />

            
      <Route
        path="/admin"
        element={
          <ProtectedRoute allowedRoles={['ADMIN']}>
            <AdminDashboardPage />
          </ProtectedRoute>
        }
      />

      <Route
        path="/landlord"
        element={
          <ProtectedRoute allowedRoles={['LANDLORD']}>
            <LandlordDashboardPage />
          </ProtectedRoute>
        }
      />

            
      <Route
        path="/landlord/rooms/new"
        element={
          <ProtectedRoute allowedRoles={['LANDLORD']}>
            <CreateRoomPage />
          </ProtectedRoute>
        }
      />
      
      <Route
        path="/landlord/rooms/:id"
        element={
          <ProtectedRoute allowedRoles={['LANDLORD']}>
            <LandlordRoomDetailPage />
          </ProtectedRoute>
        }
      />

            
      <Route
        path="/landlord/rooms/:id/edit"
        element={
          <ProtectedRoute allowedRoles={['LANDLORD']}>
            <EditRoomPage />
          </ProtectedRoute>
        }
      />



      <Route path="/landlord/verification" element={
        <ProtectedRoute allowedRoles={['LANDLORD']}><VerificationPage /></ProtectedRoute>} />
      <Route path="/landlord/areas" element={
        <ProtectedRoute allowedRoles={['LANDLORD']}><AreasPage /></ProtectedRoute>} />
      <Route path="/admin/verifications" element={
        <ProtectedRoute allowedRoles={['ADMIN']}><AdminVerificationsPage /></ProtectedRoute>} />
      <Route path="/admin/users" element={
        <ProtectedRoute allowedRoles={['ADMIN']}><AdminUsersPage /></ProtectedRoute>} />
      <Route path="/admin/amenities" element={
        <ProtectedRoute allowedRoles={['ADMIN']}><AdminAmenitiesPage /></ProtectedRoute>} />
      <Route path="/admin/reports" element={
        <ProtectedRoute allowedRoles={['ADMIN']}><AdminReportsPage /></ProtectedRoute>} />
      <Route path="/statistics" element={
        <ProtectedRoute allowedRoles={['LANDLORD', 'ADMIN', 'MANAGER']}><StatisticsPage /></ProtectedRoute>} />
      <Route path="/favorites" element={
        <ProtectedRoute><FavoritesPage /></ProtectedRoute>} />
      <Route path="/contact-requests" element={
        <ProtectedRoute><ContactRequestsPage /></ProtectedRoute>} />
      <Route path="/landlord/contact-requests" element={
        <ProtectedRoute allowedRoles={['LANDLORD']}><LandlordContactRequestsPage /></ProtectedRoute>} />
      <Route path="/notifications" element={
        <ProtectedRoute><NotificationsPage /></ProtectedRoute>} />
      <Route path="/billing" element={
        <ProtectedRoute allowedRoles={['STUDENT', 'LANDLORD', 'ADMIN', 'MANAGER']}><BillingPage /></ProtectedRoute>} />
      <Route path="/reservations" element={
        <ProtectedRoute><ReservationsPage /></ProtectedRoute>} />
      <Route path="/rental-operations" element={
        <ProtectedRoute allowedRoles={['STUDENT', 'LANDLORD', 'ADMIN', 'MANAGER']}><RentalOperationsPage /></ProtectedRoute>} />
      <Route path="/messages" element={
        <ProtectedRoute><MessagesPage /></ProtectedRoute>} />
      <Route path="/reviews" element={
        <ProtectedRoute allowedRoles={['STUDENT']}><ReviewsPage /></ProtectedRoute>} />
      <Route path="/operating-expenses" element={
        <ProtectedRoute allowedRoles={['LANDLORD', 'MANAGER', 'ADMIN']}><OperatingExpensesPage /></ProtectedRoute>} />
      <Route path="/admin/login-logs" element={
        <ProtectedRoute allowedRoles={['ADMIN']}><AdminLoginLogsPage /></ProtectedRoute>} />

      <Route
        path="/login"
        element={<LoginPage />}
      />

      <Route path="/register" element={<RegisterPage />} />

      <Route
      path="/profile"
      element={
        <ProtectedRoute>
          <ProfilePage />
        </ProtectedRoute>
  }
/>
      </Routes>
      </div>
      <SiteFooter />
    </>
  )
}

export default App
