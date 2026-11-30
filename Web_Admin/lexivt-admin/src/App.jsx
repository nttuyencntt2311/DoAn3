import { Routes, Route, Navigate } from "react-router-dom";
import AdminLayout from "./layouts/AdminLayout";
import Dashboard from "./pages/Dashboard";
import Login from "./pages/Login";
import Vocabulary from "./pages/Vocabulary";
import Users from "./pages/Users";
import LearningAnalytics from "./pages/LearningAnalytics";
import XaiAnalytics from "./pages/XaiAnalytics";
import ModelPerformance from "./pages/ModelPerformance";
import Datasets from "./pages/Datasets";
import Notifications from "./pages/Notifications";

const ProtectedRoute = ({ children }) => {
  const isAuthenticated = localStorage.getItem("adminToken");
  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }
  return children;
};

function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route
        path="/"
        element={
          <ProtectedRoute>
            <AdminLayout />
          </ProtectedRoute>
        }
      >
        <Route index element={<Dashboard />} />
        <Route path="users" element={<Users />} />
        <Route path="vocabulary" element={<Vocabulary />} />
        <Route path="learning-analytics" element={<LearningAnalytics />} />
        <Route path="xai-analytics" element={<XaiAnalytics />} />
        <Route path="model-performance" element={<ModelPerformance />} />
        <Route path="datasets" element={<Datasets />} />
        <Route path="notifications" element={<Notifications />} />
      </Route>
    </Routes>
  );
}

export default App;
