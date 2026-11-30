import React from 'react';
import { 
  Home, 
  Calendar, 
  BookOpen, 
  Library, 
  Dumbbell, 
  Tag, 
  Settings 
} from 'lucide-react';
import { NavTab } from '../types';

interface BottomNavProps {
  activeTab: NavTab;
  onTabChange: (tab: NavTab) => void;
  isDark: boolean;
}

export const BottomNav: React.FC<BottomNavProps> = ({
  activeTab,
  onTabChange,
  isDark
}) => {
  const tabs = [
    { id: 'home' as NavTab, label: 'الرئيسية', icon: Home },
    { id: 'schedule' as NavTab, label: 'الجدول', icon: Calendar },
    { id: 'quran' as NavTab, label: 'المصحف', icon: BookOpen },
    { id: 'books' as NavTab, label: 'الكتب', icon: Library },
    { id: 'exercises' as NavTab, label: 'التمارين', icon: Dumbbell },
    { id: 'prices' as NavTab, label: 'الأسعار', icon: Tag },
    { id: 'settings' as NavTab, label: 'الإعدادات', icon: Settings }
  ];

  return (
    <nav className="fixed bottom-0 left-0 right-0 z-40 bg-purple-950/90 dark:bg-slate-950/95 backdrop-blur-xl border-t border-purple-700/40 shadow-2xl safe-area-bottom">
      <div className="max-w-4xl mx-auto px-2 py-2 flex items-center justify-around">
        {tabs.map((tab) => {
          const Icon = tab.icon;
          const isActive = activeTab === tab.id;
          return (
            <button
              key={tab.id}
              onClick={() => onTabChange(tab.id)}
              className={`flex flex-col items-center justify-center py-1 px-1.5 rounded-2xl transition-all duration-300 relative group active:scale-95 ${
                isActive
                  ? 'text-white font-bold'
                  : 'text-purple-300/70 hover:text-purple-100'
              }`}
            >
              {/* Circular Icon Container */}
              <div
                className={`w-10 h-10 rounded-full flex items-center justify-center transition-all duration-300 ${
                  isActive
                    ? 'bg-gradient-to-tr from-purple-600 to-indigo-500 shadow-md shadow-purple-600/50 scale-105 border border-purple-300/40'
                    : 'bg-purple-900/30 group-hover:bg-purple-800/40'
                }`}
              >
                <Icon
                  className={`w-5 h-5 transition-transform ${
                    isActive ? 'text-white' : 'text-purple-300'
                  }`}
                />
              </div>

              {/* Label */}
              <span className="text-[11px] mt-1 font-medium tracking-tight">
                {tab.label}
              </span>

              {/* Active Indicator Dot */}
              {isActive && (
                <span className="w-1.5 h-1.5 rounded-full bg-emerald-400 mt-0.5 shadow-sm shadow-emerald-400/80" />
              )}
            </button>
          );
        })}
      </div>
    </nav>
  );
};
