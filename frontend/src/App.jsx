import { Routes, Route, Navigate } from 'react-router-dom';
import { useAuth } from './auth/AuthContext';
import ProtectedRoute from './auth/ProtectedRoute';
import LoginPage from './auth/LoginPage';
import Navbar from './components/Navbar';
import AdminDashboard from './pages/admin/AdminDashboard';
import UploadInventory from './pages/admin/UploadInventory';
import AssignRoles from './pages/admin/AssignRoles';
import ManageInventory from './pages/admin/ManageInventory';
import AdminReviewReport from './pages/admin/AdminReviewReport';
import CoordinatorDashboard from './pages/coordinator/CoordinatorDashboard';
import CreateCycle from './pages/coordinator/CreateCycle';
import ReviewBatch from './pages/coordinator/ReviewBatch';
import VerifierDashboard from './pages/verifier/VerifierDashboard';
import VerifyItem from './pages/verifier/VerifyItem';
import CustodianDashboard from './pages/custodian/CustodianDashboard';
import ReviewVerification from './pages/custodian/ReviewVerification';
import HodDashboard from './pages/hod/HodDashboard';
import ApproveReport from './pages/hod/ApproveReport';

const ROLE_HOME = {
  ADMIN: '/admin',
  COORDINATOR: '/coordinator',
  VERIFIER: '/verifier',
  CUSTODIAN: '/custodian',
  HOD: '/hod',
};

export default function App() {
  const { user } = useAuth();

  return (
    <>
      {user && <Navbar />}
      <Routes>
        <Route path="/login" element={<LoginPage />} />

        {/* Admin Routes */}
        <Route path="/admin" element={<ProtectedRoute roles={['ADMIN']}><AdminDashboard /></ProtectedRoute>} />
        <Route path="/admin/upload-inventory" element={<ProtectedRoute roles={['ADMIN']}><UploadInventory /></ProtectedRoute>} />
        <Route path="/admin/assign-roles" element={<ProtectedRoute roles={['ADMIN']}><AssignRoles /></ProtectedRoute>} />
        <Route path="/admin/manage-inventory" element={<ProtectedRoute roles={['ADMIN']}><ManageInventory /></ProtectedRoute>} />
        <Route path="/admin/review/:cycleId" element={<ProtectedRoute roles={['ADMIN']}><AdminReviewReport /></ProtectedRoute>} />

        {/* Coordinator Routes */}
        <Route path="/coordinator" element={<ProtectedRoute roles={['COORDINATOR']}><CoordinatorDashboard /></ProtectedRoute>} />
        <Route path="/coordinator/create-cycle" element={<ProtectedRoute roles={['COORDINATOR']}><CreateCycle /></ProtectedRoute>} />
        <Route path="/coordinator/review-batch/:cycleId" element={<ProtectedRoute roles={['COORDINATOR']}><ReviewBatch /></ProtectedRoute>} />

        {/* Verifier Routes */}
        <Route path="/verifier" element={<ProtectedRoute roles={['VERIFIER']}><VerifierDashboard /></ProtectedRoute>} />
        <Route path="/verifier/verify/:taskId" element={<ProtectedRoute roles={['VERIFIER']}><VerifyItem /></ProtectedRoute>} />

        {/* Custodian Routes */}
        <Route path="/custodian" element={<ProtectedRoute roles={['CUSTODIAN']}><CustodianDashboard /></ProtectedRoute>} />
        <Route path="/custodian/review/:taskId" element={<ProtectedRoute roles={['CUSTODIAN']}><ReviewVerification /></ProtectedRoute>} />

        {/* HOD Routes */}
        <Route path="/hod" element={<ProtectedRoute roles={['HOD']}><HodDashboard /></ProtectedRoute>} />
        <Route path="/hod/approve/:cycleId" element={<ProtectedRoute roles={['HOD']}><ApproveReport /></ProtectedRoute>} />

        {/* Default redirect */}
        <Route path="/" element={user ? <Navigate to={ROLE_HOME[user.role] || '/login'} replace /> : <Navigate to="/login" replace />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </>
  );
}
