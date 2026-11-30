import React, { useState } from 'react';
import { 
  Settings, 
  Volume2, 
  Bell, 
  ShieldCheck, 
  Database, 
  Upload, 
  Download, 
  Play, 
  Square, 
  Check, 
  Sparkles, 
  Clock, 
  FileText,
  Trash2
} from 'lucide-react';
import { INITIAL_RINGTONES, RingtoneItem } from '../data/audioRingtones';
import { ANDROID_PERMISSIONS, PermissionItem } from '../data/permissionsData';
import { PrayerAdjustment } from '../data/prayerTimesEngine';
import { UserProfile, NotificationLogItem } from '../types';
import { notificationService } from '../utils/notificationService';
import { audioPlayer } from '../utils/audioPlayer';
import { storageService } from '../utils/storageService';

interface SettingsViewProps {
  user: UserProfile;
  prayerAdjustments: PrayerAdjustment;
  onUpdateUser: (newUser: UserProfile) => void;
  onUpdateAdjustments: (newAdj: PrayerAdjustment) => void;
}

export const SettingsView: React.FC<SettingsViewProps> = ({
  user,
  prayerAdjustments,
  onUpdateUser,
  onUpdateAdjustments
}) => {
  const [ringtones, setRingtones] = useState<RingtoneItem[]>(() => {
    return storageService.get<RingtoneItem[]>('ringtones_list', INITIAL_RINGTONES);
  });

  const [notificationHistory, setNotificationHistory] = useState<NotificationLogItem[]>(() => {
    return notificationService.getHistory();
  });

  const [testCountdown, setTestCountdown] = useState<number | null>(null);
  const [activeSection, setActiveSection] = useState<'general' | 'ringtones' | 'prayer_calc' | 'permissions' | 'diagnostics' | 'backup'>('general');

  // Ringtone Preview & Change
  const [playingId, setPlayingId] = useState<string | null>(null);

  const handleTestSound = (item: RingtoneItem) => {
    if (playingId === item.id) {
      audioPlayer.stopSound();
      setPlayingId(null);
    } else {
      audioPlayer.playSound(item.url);
      setPlayingId(item.id);
    }
  };

  const handleChangeRingtone = (id: string, newUrl: string, newName: string) => {
    const updated = ringtones.map(r => {
      if (r.id === id) {
        return { ...r, url: newUrl, name: newName };
      }
      return r;
    });
    setRingtones(updated);
    storageService.set('ringtones_list', updated);
  };

  // Test Notification in 10 seconds
  const handleStartTestAlarm = () => {
    setTestCountdown(10);
    const timer = setInterval(() => {
      setTestCountdown(prev => {
        if (prev === null || prev <= 1) {
          clearInterval(timer);
          return null;
        }
        return prev - 1;
      });
    }, 1000);

    notificationService.scheduleTestAlarm(10);
  };

  // Backup & Restore
  const handleExportBackup = () => {
    const json = storageService.exportBackup();
    const blob = new Blob([json], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `manara_study_backup_${Date.now()}.json`;
    a.click();
  };

  const handleImportBackup = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) {
      const reader = new FileReader();
      reader.onload = (event) => {
        const text = event.target?.result as string;
        if (text && storageService.importBackup(text)) {
          alert('تم استرجاع النسخة الاحتياطية بنجاح!');
          window.location.reload();
        } else {
          alert('فشل استيراد الملف، تأكد من صحة النسخة الاحتياطية.');
        }
      };
      reader.readAsText(file);
    }
  };

  return (
    <div className="space-y-4 pb-20 animate-in fade-in duration-300">
      
      {/* Header */}
      <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-5 shadow-lg border border-purple-100 dark:border-purple-900/60 flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className="w-12 h-12 rounded-full bg-purple-500/15 border border-purple-500/30 flex items-center justify-center text-purple-600 dark:text-purple-300">
            <Settings className="w-6 h-6" />
          </div>
          <div>
            <h2 className="text-xl font-bold text-slate-800 dark:text-white">
              الإعدادات والتحكم
            </h2>
            <p className="text-xs text-purple-600 dark:text-purple-300">
              تخصيص السكشن، النغمات، الصلاحيات، والنسخ الاحتياطي
            </p>
          </div>
        </div>
      </div>

      {/* Sub-navigation Menu Chips */}
      <div className="flex gap-2 overflow-x-auto pb-1 scrollbar-none">
        {[
          { id: 'general', label: 'العامة والسكشن' },
          { id: 'ringtones', label: 'إدارة النغمات' },
          { id: 'prayer_calc', label: 'مواقيت الصلاة' },
          { id: 'permissions', label: 'صلاحيات أندرويد' },
          { id: 'diagnostics', label: 'سجل التنبيهات' },
          { id: 'backup', label: 'النسخ الاحتياطي' }
        ].map(tab => (
          <button
            key={tab.id}
            onClick={() => setActiveSection(tab.id as any)}
            className={`px-4 py-2 rounded-full text-xs font-bold whitespace-nowrap transition active:scale-95 ${
              activeSection === tab.id
                ? 'bg-purple-700 text-white shadow-md'
                : 'bg-white dark:bg-purple-900/40 text-slate-700 dark:text-purple-200 border border-slate-200 dark:border-purple-800'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {/* 1. GENERAL & SECTION SETTINGS */}
      {activeSection === 'general' && (
        <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-6 shadow-lg border border-purple-100 dark:border-purple-900/60 space-y-6">
          <div>
            <h3 className="text-base font-bold text-slate-900 dark:text-white mb-1">
              اختيار رقم السكشن
            </h3>
            <p className="text-xs text-slate-500 dark:text-purple-300 mb-3">
              تحديد سكشنك الدراسي لعرض محاضراتك وسكاشنك فقط في الجدول الدراسي والتنبيهات
            </p>

            <div className="grid grid-cols-2 gap-3">
              <button
                type="button"
                onClick={() => onUpdateUser({ ...user, section: 1 })}
                className={`py-3 rounded-2xl font-bold text-sm border transition flex items-center justify-center gap-2 ${
                  user.section === 1
                    ? 'bg-purple-700 text-white border-purple-700 shadow-md'
                    : 'bg-slate-50 dark:bg-purple-900/40 text-slate-700 dark:text-purple-300 border-slate-200 dark:border-purple-800'
                }`}
              >
                {user.section === 1 && <Check className="w-4 h-4" />}
                <span>سكشن 1</span>
              </button>

              <button
                type="button"
                onClick={() => onUpdateUser({ ...user, section: 2 })}
                className={`py-3 rounded-2xl font-bold text-sm border transition flex items-center justify-center gap-2 ${
                  user.section === 2
                    ? 'bg-purple-700 text-white border-purple-700 shadow-md'
                    : 'bg-slate-50 dark:bg-purple-900/40 text-slate-700 dark:text-purple-300 border-slate-200 dark:border-purple-800'
                }`}
              >
                {user.section === 2 && <Check className="w-4 h-4" />}
                <span>سكشن 2</span>
              </button>
            </div>
          </div>

          <div className="pt-4 border-t border-slate-100 dark:border-purple-900/50">
            <h3 className="text-base font-bold text-slate-900 dark:text-white mb-2">
              اختبار الإشعارات والتنبيهات
            </h3>
            <p className="text-xs text-slate-500 dark:text-purple-300 mb-4">
              إطلاق إشعار تجريبي فوري مع نغمة التنبيه والاهتزاز وبانر الإيقاف بعد 10 ثوانٍ
            </p>

            <button
              onClick={handleStartTestAlarm}
              disabled={testCountdown !== null}
              className="w-full py-3 rounded-full bg-gradient-to-r from-emerald-600 to-teal-600 text-white font-bold text-sm shadow-lg shadow-emerald-600/30 active:scale-95 transition disabled:opacity-50 flex items-center justify-center gap-2"
            >
              <Bell className="w-4 h-4" />
              <span>
                {testCountdown !== null
                  ? `جاري الإطلاق بعد ${testCountdown} ثوانٍ...`
                  : 'بدء اختبار الإشعارات (10 ثواني)'}
              </span>
            </button>
          </div>
        </div>
      )}

      {/* 2. RINGTONES SCREEN (شاشة النغمات) */}
      {activeSection === 'ringtones' && (
        <div className="space-y-3">
          <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-5 shadow-lg border border-purple-100 dark:border-purple-900/60">
            <h3 className="text-base font-bold text-slate-900 dark:text-white mb-1">
              ربط النغمات بالأقسام
            </h3>
            <p className="text-xs text-slate-500 dark:text-purple-300">
              تم ربط كل ملف صوتي تلقائياً بقسمه. التغيير اليدوي له الأولوية دائماً.
            </p>
          </div>

          <div className="space-y-3">
            {ringtones.map((item) => (
              <div
                key={item.id}
                className="bg-white dark:bg-purple-950/80 rounded-3xl p-4 shadow-lg border border-purple-100 dark:border-purple-900/60 flex items-center justify-between"
              >
                <div>
                  <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-purple-100 dark:bg-purple-900 text-purple-700 dark:text-purple-300">
                    {item.section}
                  </span>
                  <h4 className="font-bold text-sm text-slate-800 dark:text-white mt-1">
                    {item.name}
                  </h4>
                  <span className="text-xs font-mono text-slate-400 dark:text-purple-300/70">
                    {item.filename}
                  </span>
                </div>

                <div className="flex items-center gap-2">
                  <button
                    onClick={() => handleTestSound(item)}
                    className={`w-9 h-9 rounded-full flex items-center justify-center transition active:scale-95 ${
                      playingId === item.id
                        ? 'bg-rose-500 text-white'
                        : 'bg-emerald-100 dark:bg-emerald-950 text-emerald-600 dark:text-emerald-400 hover:bg-emerald-200'
                    }`}
                    title="تجربة النغمة"
                  >
                    {playingId === item.id ? <Square className="w-4 h-4" /> : <Play className="w-4 h-4 ml-0.5" />}
                  </button>

                  <select
                    value={item.url}
                    onChange={(e) => {
                      const sel = ringtones.find(r => r.url === e.target.value);
                      handleChangeRingtone(item.id, e.target.value, sel?.name || item.name);
                    }}
                    className="text-xs font-bold bg-slate-100 dark:bg-purple-900 text-slate-700 dark:text-purple-200 px-3 py-1.5 rounded-full border border-slate-200 dark:border-purple-800"
                  >
                    <option value="/audio/الاذان.Mp3">أذان الصلوات (صوت المؤذن)</option>
                    <option value="/audio/الاذكار.mp3">نغمة الأذكار</option>
                    <option value="/audio/التمارين.mp3">تنبيه التمارين</option>
                    <option value="/audio/المذاكره.mp3">نغمة المذاكرة</option>
                    <option value="/audio/القران.mp3">نغمة القرآن</option>
                    <option value="/audio/القراءه.m4a">نغمة القراءة</option>
                  </select>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* 3. PRAYER TIMES CALCULATION ADJUSTMENTS */}
      {activeSection === 'prayer_calc' && (
        <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-6 shadow-lg border border-purple-100 dark:border-purple-900/60 space-y-5">
          <div>
            <h3 className="text-base font-bold text-slate-900 dark:text-white mb-1">
              طريقة الحساب: الهيئة المصرية العامة للمساحة
            </h3>
            <p className="text-xs text-slate-500 dark:text-purple-300 mb-4">
              زاوية الفجر 19.5°، زاوية العشاء 17.5°، والعصر شافعي/قياسي. يمكنك تعديل الدقائق يدوياً لكل صلاة:
            </p>

            <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
              {(['fajr', 'sunrise', 'dhuhr', 'asr', 'maghrib', 'isha'] as const).map(pKey => {
                const names: Record<string, string> = {
                  fajr: 'الفجر',
                  sunrise: 'الشروق',
                  dhuhr: 'الظهر',
                  asr: 'العصر',
                  maghrib: 'المغرب',
                  isha: 'العشاء'
                };
                return (
                  <div key={pKey} className="p-3 rounded-2xl bg-slate-50 dark:bg-purple-900/30 border border-slate-200 dark:border-purple-800 text-center">
                    <span className="text-xs font-bold block mb-1 text-slate-700 dark:text-purple-200">
                      صلاة {names[pKey]}
                    </span>
                    <div className="flex items-center justify-center gap-2">
                      <button
                        onClick={() => onUpdateAdjustments({ ...prayerAdjustments, [pKey]: prayerAdjustments[pKey] - 1 })}
                        className="w-7 h-7 rounded-full bg-slate-200 dark:bg-purple-800 text-xs font-bold"
                      >
                        -
                      </button>
                      <span className="font-mono font-bold text-sm w-8">
                        {prayerAdjustments[pKey] > 0 ? `+${prayerAdjustments[pKey]}` : prayerAdjustments[pKey]} د
                      </span>
                      <button
                        onClick={() => onUpdateAdjustments({ ...prayerAdjustments, [pKey]: prayerAdjustments[pKey] + 1 })}
                        className="w-7 h-7 rounded-full bg-slate-200 dark:bg-purple-800 text-xs font-bold"
                      >
                        +
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* 4. ANDROID PERMISSIONS GUIDE */}
      {activeSection === 'permissions' && (
        <div className="space-y-3">
          <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-5 shadow-lg border border-purple-100 dark:border-purple-900/60">
            <h3 className="text-base font-bold text-slate-900 dark:text-white mb-1">
              صلاحيات نظام أندرويد
            </h3>
            <p className="text-xs text-slate-500 dark:text-purple-300">
              توضيح سبب احتياج كل إذن لضمان عمل التنبيهات الدقيقة بدون توقف
            </p>
          </div>

          <div className="space-y-2.5">
            {ANDROID_PERMISSIONS.map((perm) => (
              <div
                key={perm.id}
                className="bg-white dark:bg-purple-950/80 rounded-3xl p-4 shadow-lg border border-purple-100 dark:border-purple-900/60 flex items-start gap-3"
              >
                <div className="w-9 h-9 rounded-full bg-emerald-100 dark:bg-emerald-950/80 text-emerald-600 dark:text-emerald-400 flex items-center justify-center shrink-0 mt-0.5">
                  <ShieldCheck className="w-5 h-5" />
                </div>
                <div>
                  <h4 className="font-bold text-sm text-slate-800 dark:text-white">
                    {perm.title}
                  </h4>
                  <p className="text-xs text-slate-600 dark:text-purple-300/80 mt-1 leading-relaxed">
                    {perm.description}
                  </p>
                  <span className="text-[10px] font-mono text-purple-600 dark:text-purple-400 block mt-1">
                    {perm.permissionName}
                  </span>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* 5. DIAGNOSTICS & NOTIFICATION LOG */}
      {activeSection === 'diagnostics' && (
        <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-5 shadow-lg border border-purple-100 dark:border-purple-900/60 space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-base font-bold text-slate-900 dark:text-white">
                سجل الإشعارات والتشخيص
              </h3>
              <p className="text-xs text-slate-500 dark:text-purple-300">
                سجل زمني لجميع التنبيهات التي تم إطلاقها
              </p>
            </div>

            <button
              onClick={() => {
                notificationService.clearHistory();
                setNotificationHistory([]);
              }}
              className="text-xs text-rose-500 hover:text-rose-700 font-bold flex items-center gap-1"
            >
              <Trash2 className="w-3.5 h-3.5" />
              <span>مسح السجل</span>
            </button>
          </div>

          <div className="space-y-2 max-h-80 overflow-y-auto pr-1">
            {notificationHistory.length === 0 ? (
              <div className="py-8 text-center text-xs text-slate-400 dark:text-purple-300/60">
                لم يتم إطلاق إشعارات بعد
              </div>
            ) : (
              notificationHistory.map((item) => (
                <div
                  key={item.id}
                  className="p-3 rounded-2xl bg-slate-50 dark:bg-purple-900/30 border border-slate-100 dark:border-purple-800/40 flex items-center justify-between text-xs"
                >
                  <div>
                    <h5 className="font-bold text-slate-800 dark:text-white">
                      {item.title}
                    </h5>
                    <span className="text-[10px] text-slate-400 dark:text-purple-300/70">
                      النغمة: {item.soundName}
                    </span>
                  </div>
                  <span className="font-mono font-bold text-purple-700 dark:text-purple-300 bg-purple-100 dark:bg-purple-900/60 px-2.5 py-1 rounded-full">
                    {item.timestamp}
                  </span>
                </div>
              ))
            )}
          </div>
        </div>
      )}

      {/* 6. BACKUP & RESTORE */}
      {activeSection === 'backup' && (
        <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-6 shadow-lg border border-purple-100 dark:border-purple-900/60 space-y-4">
          <div>
            <h3 className="text-base font-bold text-slate-900 dark:text-white mb-1">
              النسخ الاحتياطي والاستيراد
            </h3>
            <p className="text-xs text-slate-500 dark:text-purple-300 mb-4">
              حفظ وتصدير كافة بيانات الجدول، الأسعار، العلامات المرجعية، والتقييمات كملف JSON واستعادتها في أي وقت
            </p>

            <div className="grid grid-cols-2 gap-3">
              <button
                onClick={handleExportBackup}
                className="py-3 px-4 rounded-2xl bg-purple-700 text-white font-bold text-xs flex items-center justify-center gap-2 shadow-md hover:bg-purple-800 active:scale-95 transition"
              >
                <Download className="w-4 h-4" />
                <span>تصدير نسخة احتياطية</span>
              </button>

              <label className="py-3 px-4 rounded-2xl bg-slate-100 dark:bg-purple-900 text-slate-700 dark:text-purple-200 font-bold text-xs flex items-center justify-center gap-2 border border-slate-200 dark:border-purple-800 hover:bg-slate-200 cursor-pointer active:scale-95 transition">
                <Upload className="w-4 h-4" />
                <span>استيراد نسخة سابقة</span>
                <input
                  type="file"
                  accept=".json"
                  onChange={handleImportBackup}
                  className="hidden"
                />
              </label>
            </div>
          </div>
        </div>
      )}

    </div>
  );
};
