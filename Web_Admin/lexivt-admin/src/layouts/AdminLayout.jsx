import { useState, useEffect } from "react";
import { NavLink, Outlet, useNavigate, useLocation } from "react-router-dom";
import {
  LayoutDashboard,
  Users,
  BookOpen,
  BarChart3,
  BrainCircuit,
  Activity,
  Database,
  LogOut,
  Bell,
  PanelLeftClose,
  PanelLeftOpen,
  GraduationCap,
  Search,
  Menu,
  X,
} from "lucide-react";

const PAGE_META = {
  "/": { group: "Tổng quan", title: "Dashboard" },
  "/users": { group: "Quản lý học tập", title: "Học viên" },
  "/vocabulary": { group: "Quản lý học tập", title: "Kho từ vựng" },
  "/learning-analytics": { group: "Phân tích & Trí tuệ AI", title: "Learning Analytics" },
  "/xai-analytics": { group: "Phân tích & Trí tuệ AI", title: "Explainable AI (XAI)" },
  "/model-performance": { group: "Phân tích & Trí tuệ AI", title: "Hiệu suất Model" },
  "/datasets": { group: "Dữ liệu & Hệ thống", title: "Kho Dataset" },
  "/notifications": { group: "Dữ liệu & Hệ thống", title: "Thông báo & Hỗ trợ" },
};

export default function AdminLayout() {
  const navigate = useNavigate();
  const location = useLocation();
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem("adminSidebarCollapsed") === "true");
  const [mobileOpen, setMobileOpen] = useState(false);
  const [showNotifMenu, setShowNotifMenu] = useState(false);
  const [quickSearch, setQuickSearch] = useState("");

  useEffect(() => {
    localStorage.setItem("adminSidebarCollapsed", String(collapsed));
  }, [collapsed]);

  const adminUser = (() => {
    try { return JSON.parse(localStorage.getItem("adminUser") || "null"); } catch { return null; }
  })();
  const displayName = adminUser?.name || "LexiVT Admin";
  const displayInitial = displayName.charAt(0).toUpperCase();
  const currentMeta = PAGE_META[location.pathname] || PAGE_META["/"];

  const navGroups = [
    {
      label: "TỔNG QUAN",
      items: [{ name: "Dashboard", path: "/", icon: LayoutDashboard }],
    },
    {
      label: "QUẢN LÝ HỌC TẬP",
      items: [
        { name: "Học viên", path: "/users", icon: Users },
        { name: "Kho từ vựng", path: "/vocabulary", icon: BookOpen },
      ],
    },
    {
      label: "PHÂN TÍCH & TRÍ TUỆ AI",
      items: [
        { name: "Learning Analytics", path: "/learning-analytics", icon: BarChart3 },
        { name: "Explainable AI (XAI)", path: "/xai-analytics", icon: BrainCircuit },
        { name: "Hiệu suất Model", path: "/model-performance", icon: Activity },
      ],
    },
    {
      label: "DỮ LIỆU & HỆ THỐNG",
      items: [
        { name: "Kho Dataset", path: "/datasets", icon: Database },
        { name: "Thông báo & Hỗ trợ", path: "/notifications", icon: Bell },
      ],
    },
  ];

  const handleLogout = () => {
    localStorage.removeItem("adminToken");
    localStorage.removeItem("adminRefreshToken");
    localStorage.removeItem("adminUser");
    navigate("/login");
  };

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    if (!quickSearch.trim()) return;
    navigate(`/users?q=${encodeURIComponent(quickSearch.trim())}`);
  };

  return (
    <div className="flex h-screen overflow-hidden bg-[#F8FAFC] text-[#0F172A]">
      {mobileOpen && (
        <div onClick={() => setMobileOpen(false)} className="fixed inset-0 bg-slate-900/35 backdrop-blur-xs z-30 lg:hidden" />
      )}

      <aside
        className={`fixed lg:relative z-40 h-full bg-white border-r border-[#E2E8F0] flex flex-col transition-all duration-200 shrink-0 ${
          collapsed ? "lg:w-[76px]" : "lg:w-64"
        } w-64 ${mobileOpen ? "translate-x-0" : "-translate-x-full lg:translate-x-0"}`}
      >
        <div className={`h-16 px-4 border-b border-[#E2E8F0] flex items-center ${collapsed ? "lg:justify-center" : "justify-between"}`}>
          <div className="flex items-center gap-3 overflow-hidden">
            <div className="w-9 h-9 rounded-[10px] primary-gradient text-white flex items-center justify-center shrink-0 shadow-[0_8px_20px_-4px_rgba(37,99,235,0.45)]">
              <GraduationCap size={20} />
            </div>
            {!collapsed && (
              <div className="truncate">
                <div className="font-bold text-[15px] leading-tight text-[#0F172A]">LexiVT AI</div>
                <div className="text-[11px] font-semibold tracking-wider text-[#2563EB] uppercase">AI PLATFORM</div>
              </div>
            )}
          </div>
          {!collapsed && (
            <button onClick={() => setCollapsed(true)} title="Thu gọn thanh bên" className="hidden lg:flex p-1.5 rounded-lg text-[#64748B] hover:bg-[#EFF6FF] hover:text-[#2563EB]">
              <PanelLeftClose size={17} />
            </button>
          )}
          <button onClick={() => setMobileOpen(false)} className="lg:hidden p-1.5 rounded-lg text-[#64748B]">
            <X size={18} />
          </button>
        </div>

        <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-5">
          {navGroups.map((group) => (
            <div key={group.label}>
              {!collapsed && (
                <div className="px-3 mb-2 text-[11px] font-semibold tracking-wider text-[#64748B] uppercase">
                  {group.label}
                </div>
              )}
              <div className="space-y-1">
                {group.items.map((item) => {
                  const Icon = item.icon;
                  return (
                    <NavLink
                      key={item.path}
                      to={item.path}
                      end={item.path === "/"}
                      onClick={() => setMobileOpen(false)}
                      title={collapsed ? item.name : undefined}
                      className={({ isActive }) =>
                        `flex items-center ${collapsed ? "lg:justify-center px-2.5" : "px-3"} py-2.5 rounded-[10px] text-sm transition-colors ${
                          isActive
                            ? "bg-[#EFF6FF] text-[#2563EB] font-semibold"
                            : "text-[#64748B] hover:bg-[#F8FAFC] hover:text-[#0F172A] font-medium"
                        }`
                      }
                    >
                      <Icon size={17} className="shrink-0" />
                      {!collapsed && <span className="ml-3 truncate">{item.name}</span>}
                    </NavLink>
                  );
                })}
              </div>
            </div>
          ))}
        </nav>

        <div className="p-3 border-t border-[#E2E8F0] space-y-1.5">
          {collapsed && (
            <button onClick={() => setCollapsed(false)} title="Mở rộng thanh bên" className="hidden lg:flex items-center justify-center w-full py-2 rounded-[10px] text-[#64748B] hover:bg-[#EFF6FF] hover:text-[#2563EB]">
              <PanelLeftOpen size={18} />
            </button>
          )}
          <div className={`flex items-center ${collapsed ? "lg:justify-center" : "justify-between"} p-2 rounded-[10px] bg-[#F8FAFC]`}>
            <div className="flex items-center gap-2.5 min-w-0">
              <div className="w-8 h-8 rounded-full bg-[#EFF6FF] text-[#2563EB] font-bold text-xs flex items-center justify-center shrink-0 border border-blue-200">
                {displayInitial}
              </div>
              {!collapsed && (
                <div className="min-w-0">
                  <div className="text-xs font-semibold text-[#0F172A] truncate">{displayName}</div>
                  <div className="text-[11px] text-[#64748B] truncate">Quản trị viên</div>
                </div>
              )}
            </div>
            {!collapsed && (
              <button onClick={handleLogout} title="Đăng xuất" className="p-1.5 rounded-lg text-[#64748B] hover:text-[#EF4444] hover:bg-red-50">
                <LogOut size={16} />
              </button>
            )}
          </div>
        </div>
      </aside>

      <div className="flex-1 flex flex-col min-w-0 overflow-hidden">
        <header className="h-16 bg-white/90 backdrop-blur-md border-b border-[#E2E8F0] px-4 lg:px-8 flex items-center justify-between gap-3 shrink-0 z-20">
          <div className="flex items-center gap-3 min-w-0">
            <button onClick={() => setMobileOpen(true)} className="lg:hidden p-2 rounded-[10px] border border-[#E2E8F0] text-[#64748B]">
              <Menu size={18} />
            </button>
            <div className="text-sm text-[#64748B] truncate">
              <span>{currentMeta.group}</span>
              <span className="mx-1.5 text-slate-300">/</span>
              <span className="font-semibold text-[#0F172A]">{currentMeta.title}</span>
            </div>
          </div>

          <div className="flex items-center gap-2.5">
            <form onSubmit={handleSearchSubmit} className="relative hidden md:block">
              <Search size={15} className="text-[#64748B] absolute left-3 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={quickSearch}
                onChange={(e) => setQuickSearch(e.target.value)}
                placeholder="Tìm học viên, email..."
                className="w-56 lg:w-64 pl-9 pr-3 py-2 text-xs rounded-[10px] bg-[#F8FAFC] border border-[#E2E8F0] focus:bg-white focus:outline-none focus:border-[#2563EB]"
              />
            </form>

            <div className="relative">
              <button
                onClick={() => setShowNotifMenu((p) => !p)}
                className="relative p-2 rounded-[10px] border border-[#E2E8F0] bg-white hover:bg-[#EFF6FF] text-[#64748B] hover:text-[#2563EB]"
                title="Cảnh báo sớm XAI"
              >
                <Bell size={16} />
                <span className="absolute top-1.5 right-1.5 w-2 h-2 rounded-full bg-[#EF4444]" />
              </button>
              {showNotifMenu && (
                <div className="absolute right-0 mt-2 w-80 bg-white border border-[#E2E8F0] rounded-[16px] shadow-xl p-4 z-50">
                  <div className="flex items-center justify-between mb-2.5">
                    <span className="text-xs font-bold text-[#0F172A]">Cảnh báo sớm XAI</span>
                    <span className="text-[11px] font-semibold text-[#2563EB] bg-[#EFF6FF] px-2 py-0.5 rounded-full">SHAP</span>
                  </div>
                  <p className="text-xs text-[#64748B] mb-3 leading-relaxed">
                    Mở trang Explainable AI để xem danh sách học viên rủi ro cao, SHAP Waterfall và mô phỏng What-If.
                  </p>
                  <button
                    onClick={() => { setShowNotifMenu(false); navigate("/notifications"); }}
                    className="w-full py-2 rounded-[10px] bg-[#2563EB] hover:bg-blue-700 text-white text-xs font-semibold"
                  >
                    Mở Trung tâm Thông báo & Hỗ trợ →
                  </button>
                </div>
              )}
            </div>

            <div className="w-8 h-8 rounded-full bg-[#EFF6FF] text-[#2563EB] font-bold text-xs flex items-center justify-center border border-blue-200">
              {displayInitial}
            </div>
          </div>
        </header>

        <main className="flex-1 overflow-y-auto p-4 lg:p-8">
          <div className="max-w-[1440px] mx-auto">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  );
}
