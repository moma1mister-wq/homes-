import React, { useState } from 'react';
import { User, Lock, ArrowRight, Sparkles, BookOpen } from 'lucide-react';
import { UserProfile } from '../types';

interface LoginViewProps {
  onLogin: (profile: UserProfile) => void;
}

export const LoginView: React.FC<LoginViewProps> = ({ onLogin }) => {
  const [isRegister, setIsRegister] = useState(false);
  const [username, setUsername] = useState('طالب الأزهر');
  const [password, setPassword] = useState('••••••••');
  const [section, setSection] = useState<1 | 2>(1);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onLogin({
      username: username || 'طالب الأزهر',
      isLoggedIn: true,
      section: section,
      level: 'Level-2',
      college: 'كلية الحاسبات والذكاء الاصطناعي - جامعة الأزهر',
      theme: 'light'
    });
  };

  const handleGuestLogin = () => {
    onLogin({
      username: 'طالب ذكاء اصطناعي',
      isLoggedIn: true,
      section: 1,
      level: 'Level-2',
      college: 'كلية الحاسبات والذكاء الاصطناعي - جامعة الأزهر',
      theme: 'light'
    });
  };

  return (
    <div className="min-h-screen bg-gradient-to-br from-purple-950 via-purple-900 to-indigo-950 flex items-center justify-center p-4 relative overflow-hidden">
      
      {/* Ambient Wave Graphics Background */}
      <div className="absolute inset-0 pointer-events-none opacity-20">
        <svg className="w-full h-full" viewBox="0 0 1440 800" fill="none" preserveAspectRatio="none">
          <path
            d="M0,256L48,229.3C96,203,192,149,288,154.7C384,160,480,224,576,218.7C672,213,768,139,864,128C960,117,1056,171,1152,197.3C1248,224,1344,224,1392,224L1440,224L1440,800L1392,800C1344,800,1248,800,1152,800C1056,800,960,800,864,800C768,800,672,800,576,800C480,800,384,800,288,800C192,800,96,800,48,800L0,800Z"
            fill="url(#waveGrad)"
          />
          <defs>
            <linearGradient id="waveGrad" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stopColor="#A855F7" />
              <stop offset="100%" stopColor="#3B82F6" />
            </linearGradient>
          </defs>
        </svg>
      </div>

      {/* Main White Rounded Card */}
      <div className="w-full max-w-md bg-white text-slate-800 rounded-3xl p-8 shadow-2xl border border-purple-100 relative z-10">
        
        {/* App Logo & Header */}
        <div className="text-center mb-6">
          <div className="w-16 h-16 mx-auto mb-3 rounded-full bg-gradient-to-tr from-purple-600 to-indigo-600 flex items-center justify-center text-white shadow-lg shadow-purple-600/30">
            <BookOpen className="w-8 h-8 text-white" />
          </div>
          <h2 className="text-2xl font-bold text-slate-900 tracking-tight">
            تطبيق تنظيم دراسي
          </h2>
          <p className="text-xs text-purple-700 font-medium mt-1">
            جامعة الأزهر • كلية الحاسبات والذكاء الاصطناعي
          </p>
        </div>

        {/* Tab Switcher: Login / Create Account */}
        <div className="flex bg-slate-100 p-1 rounded-full mb-6">
          <button
            type="button"
            onClick={() => setIsRegister(false)}
            className={`flex-1 py-2 text-sm font-bold rounded-full transition ${
              !isRegister
                ? 'bg-purple-700 text-white shadow-md'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            Log In
          </button>
          <button
            type="button"
            onClick={() => setIsRegister(true)}
            className={`flex-1 py-2 text-sm font-bold rounded-full transition ${
              isRegister
                ? 'bg-purple-700 text-white shadow-md'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            Create account
          </button>
        </div>

        {/* Form */}
        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-bold text-slate-600 mb-1.5 mr-1">
              Username
            </label>
            <div className="relative">
              <input
                type="text"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                required
                className="w-full px-4 py-3 pr-10 rounded-full bg-slate-50 border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-purple-600 transition"
                placeholder="اسم المستخدم"
              />
              <User className="w-4 h-4 text-purple-600 absolute right-3.5 top-3.5" />
            </div>
          </div>

          <div>
            <label className="block text-xs font-bold text-slate-600 mb-1.5 mr-1">
              Password
            </label>
            <div className="relative">
              <input
                type="password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
                className="w-full px-4 py-3 pr-10 rounded-full bg-slate-50 border border-slate-200 text-sm focus:outline-none focus:ring-2 focus:ring-purple-600 transition"
                placeholder="كلمة المرور"
              />
              <Lock className="w-4 h-4 text-purple-600 absolute right-3.5 top-3.5" />
            </div>
          </div>

          {/* Section Selector */}
          <div>
            <label className="block text-xs font-bold text-slate-600 mb-1.5 mr-1">
              رقم السكشن
            </label>
            <div className="grid grid-cols-2 gap-3">
              <button
                type="button"
                onClick={() => setSection(1)}
                className={`py-2.5 rounded-full font-bold text-sm border transition ${
                  section === 1
                    ? 'bg-purple-100 text-purple-800 border-purple-500 shadow-sm'
                    : 'bg-slate-50 text-slate-600 border-slate-200'
                }`}
              >
                سكشن 1
              </button>
              <button
                type="button"
                onClick={() => setSection(2)}
                className={`py-2.5 rounded-full font-bold text-sm border transition ${
                  section === 2
                    ? 'bg-purple-100 text-purple-800 border-purple-500 shadow-sm'
                    : 'bg-slate-50 text-slate-600 border-slate-200'
                }`}
              >
                سكشن 2
              </button>
            </div>
          </div>

          {/* Submit Button */}
          <button
            type="submit"
            className="w-full mt-4 py-3.5 rounded-full bg-gradient-to-r from-purple-700 to-indigo-700 text-white font-bold text-sm shadow-lg shadow-purple-600/30 hover:opacity-95 active:scale-98 transition flex items-center justify-center gap-2"
          >
            <span>{isRegister ? 'Create account' : 'Log In'}</span>
            <ArrowRight className="w-4 h-4" />
          </button>
        </form>

        {/* Offline Quick Guest Entry */}
        <div className="mt-5 text-center">
          <button
            type="button"
            onClick={handleGuestLogin}
            className="text-xs text-purple-600 hover:text-purple-800 font-bold underline transition"
          >
            دخول مباشر أوفلاين بدون تسجيل
          </button>
        </div>

      </div>

    </div>
  );
};
