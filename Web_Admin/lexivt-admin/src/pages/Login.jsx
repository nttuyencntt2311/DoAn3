import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { Lock, Mail, Eye, EyeOff, GraduationCap, BrainCircuit, ShieldCheck } from "lucide-react";

const API_BASE_URL = import.meta.env.VITE_API_URL || "http://localhost:8080";

export default function Login() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [errorMsg, setErrorMsg] = useState("");
  const [isLoading, setIsLoading] = useState(false);
  const navigate = useNavigate();

  const handleLogin = async (e) => {
    e.preventDefault();
    setErrorMsg("");
    setIsLoading(true);
    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/admin-login`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email: email.trim(), password }),
      });
      const data = await response.json();
      if (!response.ok) {
        setErrorMsg(data.error || "Đăng nhập thất bại. Vui lòng kiểm tra lại!");
        return;
      }
      if (!data.token || data.user?.role !== "admin") {
        setErrorMsg("Tài khoản không có quyền truy cập trang quản trị.");
        return;
      }
      localStorage.setItem("adminToken", data.token);
      if (data.refreshToken) localStorage.setItem("adminRefreshToken", data.refreshToken);
      localStorage.setItem("adminUser", JSON.stringify(data.user));
      navigate("/");
    } catch {
      setErrorMsg("Không thể kết nối đến máy chủ Backend!");
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#F8FAFC] flex items-center justify-center p-4 sm:p-8">
      <div className="w-full max-w-4xl grid grid-cols-1 lg:grid-cols-2 bg-white rounded-[20px] border border-[#E2E8F0] shadow-[0_20px_50px_-15px_rgba(37,99,235,0.16)] overflow-hidden">
        {/* Cột trái: Primary Blue Gradient */}
        <div className="hidden lg:flex flex-col justify-between p-10 primary-gradient text-white relative overflow-hidden">
          <div className="flex items-center gap-3 relative z-10">
            <div className="w-10 h-10 rounded-[10px] bg-white/20 backdrop-blur-md flex items-center justify-center border border-white/30">
              <GraduationCap size={22} />
            </div>
            <div>
              <div className="text-lg font-extrabold leading-tight">LexiVT AI</div>
              <div className="text-[11px] text-blue-100 uppercase tracking-wider font-semibold">EdTech XAI Platform</div>
            </div>
          </div>

          <div className="space-y-4 relative z-10">
            <h1 className="text-3xl font-extrabold leading-tight">
              Quản trị học tập minh bạch với Explainable AI
            </h1>
            <p className="text-sm text-blue-100 leading-relaxed">
              Giám sát tiến độ học viên, quản lý kho từ vựng TOEIC và phát hiện sớm nguy cơ sa sút nhờ XGBoost &amp; SHAP.
            </p>
            <div className="space-y-2.5 pt-2 text-xs">
              <div className="flex items-center gap-2.5 bg-white/15 backdrop-blur-md px-3.5 py-2.5 rounded-[10px] border border-white/20">
                <BrainCircuit size={16} className="shrink-0" />
                <span>Global XGBoost Gain &amp; Phân tích rủi ro SHAP</span>
              </div>
              <div className="flex items-center gap-2.5 bg-white/15 backdrop-blur-md px-3.5 py-2.5 rounded-[10px] border border-white/20">
                <ShieldCheck size={16} className="shrink-0" />
                <span>Xác thực Admin phân quyền JWT &amp; tự động gia hạn phiên</span>
              </div>
            </div>
          </div>

          <p className="text-[11px] text-blue-100/80 relative z-10">
            Đồ án 4 — Hệ thống Phân tích Hành vi Người học &amp; Gợi ý Lộ trình Học
          </p>
        </div>

        {/* Cột phải: Form đăng nhập */}
        <div className="p-8 sm:p-10 flex flex-col justify-center">
          <div className="mb-7">
            <h2 className="text-2xl font-extrabold text-[#0F172A]">Đăng nhập Admin</h2>
            <p className="text-sm text-[#64748B] mt-1">Nhập tài khoản quản trị để truy cập Dashboard</p>
          </div>

          {errorMsg && (
            <div className="mb-5 p-3 rounded-[10px] bg-red-50 border border-red-200 text-[#EF4444] text-xs font-medium">
              {errorMsg}
            </div>
          )}

          <form onSubmit={handleLogin} className="space-y-4">
            <div>
              <label className="block text-xs font-semibold text-[#0F172A] mb-1.5">Email quản trị</label>
              <div className="relative">
                <Mail className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#64748B]" size={16} />
                <input
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="admin@lexivt.com"
                  required
                  className="w-full pl-10 pr-4 py-2.5 text-sm rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] focus:bg-white focus:outline-none focus:border-[#2563EB] transition-colors"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-[#0F172A] mb-1.5">Mật khẩu</label>
              <div className="relative">
                <Lock className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[#64748B]" size={16} />
                <input
                  type={showPassword ? "text" : "password"}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="••••••••"
                  required
                  className="w-full pl-10 pr-10 py-2.5 text-sm rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] focus:bg-white focus:outline-none focus:border-[#2563EB] transition-colors"
                />
                <button
                  type="button"
                  onClick={() => setShowPassword((p) => !p)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-[#64748B] hover:text-[#2563EB]"
                >
                  {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                </button>
              </div>
            </div>

            <button
              type="submit"
              disabled={isLoading}
              className="w-full py-3 mt-2 rounded-[10px] bg-[#2563EB] hover:bg-blue-700 disabled:opacity-60 text-white text-sm font-semibold shadow-[0_8px_20px_-4px_rgba(37,99,235,0.4)] transition-all"
            >
              {isLoading ? "Đang xác thực..." : "Đăng nhập hệ thống"}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
