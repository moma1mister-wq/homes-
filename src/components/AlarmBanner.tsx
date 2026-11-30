import React from 'react';
import { VolumeX, ArrowLeft } from 'lucide-react';
import { ActiveAlarm } from '../utils/notificationService';

interface AlarmBannerProps {
  alarm: ActiveAlarm | null;
  onDismiss: () => void;
  onNavigate: () => void;
}

export const AlarmBanner: React.FC<AlarmBannerProps> = ({
  alarm,
  onDismiss,
  onNavigate
}) => {
  if (!alarm) return null;

  return (
    <div className="fixed inset-x-0 top-0 z-50 p-4 animate-in slide-in-from-top duration-300">
      <div 
        onClick={onNavigate}
        className="max-w-md mx-auto bg-gradient-to-r from-purple-900 via-indigo-900 to-purple-950 text-white p-4 rounded-3xl shadow-2xl border-2 border-emerald-400/80 backdrop-blur-xl flex items-center justify-between cursor-pointer hover:border-emerald-300 transition"
      >
        {/* Short Text Only - No clutter, no emojis, no section number */}
        <div className="flex-1 pr-2">
          <h2 className="text-lg font-bold text-white tracking-wide">
            {alarm.title}
          </h2>
        </div>

        {/* Single "إيقاف" Button to Silence Sound & Dismiss */}
        <button
          onClick={(e) => {
            e.stopPropagation();
            onDismiss();
          }}
          className="px-5 py-2.5 rounded-full bg-emerald-500 hover:bg-emerald-600 active:scale-95 text-white font-bold text-sm shadow-lg shadow-emerald-500/40 transition flex items-center gap-1.5 shrink-0"
        >
          <VolumeX className="w-4 h-4" />
          <span>إيقاف</span>
        </button>
      </div>
    </div>
  );
};
