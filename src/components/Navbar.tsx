import React from 'react';
import { Moon, Sun, Bell, Volume2, ShieldCheck } from 'lucide-react';
import { UserProfile } from '../types';

interface NavbarProps {
  user: UserProfile;
  onToggleTheme: () => void;
  onOpenNotifications: () => void;
  onOpenPermissions: () => void;
}

export const Navbar: React.FC<NavbarProps> = ({
  user,
  onToggleTheme,
  onOpenNotifications,
  onOpenPermissions
}) => {
  return (
    <header className="sticky top-0 z-40 bg-gradient-to-r from-purple-900 via-purple-800 to-indigo-900 text-white shadow-lg border-b border-purple-700/50 backdrop-blur-md">
      <div className="max-w-4xl mx-auto px-4 py-3 flex items-center justify-between">
        
        {/* App Title & Identity */}
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-full bg-emerald-500/20 border border-emerald-400/40 flex items-center justify-center shadow-inner">
            <span className="text-xl font-bold text-emerald-300">م</span>
          </div>
          <div>
            <h1 className="text-lg font-bold tracking-tight text-white flex items-center gap-2">
              تطبيق تنظيم دراسي
              <span className="text-xs bg-purple-700/60 text-purple-200 px-2 py-0.5 rounded-full border border-purple-500/30 font-normal">
                سكشن {user.section}
              </span>
            </h1>
            <p className="text-xs text-purple-200/80">
              ذكاء اصطناعي • حاسبات الأزهر • Fall 2026
            </p>
          </div>
        </div>

        {/* Action Buttons */}
        <div className="flex items-center gap-1.5">
          <button
            onClick={onOpenPermissions}
            className="w-9 h-9 rounded-full bg-purple-700/50 hover:bg-purple-600/70 border border-purple-500/40 flex items-center justify-center transition active:scale-95 text-purple-200"
            title="الصلاحيات"
          >
            <ShieldCheck className="w-4 h-4 text-emerald-400" />
          </button>

          <button
            onClick={onOpenNotifications}
            className="w-9 h-9 rounded-full bg-purple-700/50 hover:bg-purple-600/70 border border-purple-500/40 flex items-center justify-center transition active:scale-95 text-purple-200"
            title="سجل التنبيهات"
          >
            <Bell className="w-4 h-4" />
          </button>

          <button
            onClick={onToggleTheme}
            className="w-9 h-9 rounded-full bg-purple-700/50 hover:bg-purple-600/70 border border-purple-500/40 flex items-center justify-center transition active:scale-95 text-purple-200"
            title="الوضع الليلي / النهاري"
          >
            {user.theme === 'dark' ? (
              <Sun className="w-4 h-4 text-amber-300" />
            ) : (
              <Moon className="w-4 h-4 text-purple-200" />
            )}
          </button>
        </div>

      </div>
    </header>
  );
};
