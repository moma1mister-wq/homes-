import React, { useState, useEffect } from 'react';
import { 
  Calendar, 
  Clock, 
  BookOpen, 
  Play, 
  Pause, 
  RotateCcw, 
  CheckCircle2, 
  Bell, 
  Volume2, 
  ChevronLeft,
  Dumbbell,
  HeartHandshake
} from 'lucide-react';
import { ScheduleItem } from '../data/scheduleData';
import { calculateEgyptianPrayerTimes, PrayerAdjustment } from '../data/prayerTimesEngine';
import { audioPlayer } from '../utils/audioPlayer';
import { notificationService } from '../utils/notificationService';
import { NavTab, UserProfile } from '../types';

interface HomeViewProps {
  user: UserProfile;
  schedule: ScheduleItem[];
  prayerAdjustments: PrayerAdjustment;
  onNavigateTab: (tab: NavTab) => void;
  onTriggerEvaluation: (type: 'study' | 'exercise', title: string) => void;
}

export const HomeView: React.FC<HomeViewProps> = ({
  user,
  schedule,
  prayerAdjustments,
  onNavigateTab,
  onTriggerEvaluation
}) => {
  // Study Timer State (25 min default pomodoro)
  const [timerSeconds, setTimerSeconds] = useState<number>(25 * 60);
  const [isTimerRunning, setIsTimerRunning] = useState<boolean>(false);
  const [selectedSubject, setSelectedSubject] = useState<string>('Data Structures');

  // Prayer Times State
  const [prayerData, setPrayerData] = useState(() => 
    calculateEgyptianPrayerTimes(new Date(), 30.0444, 31.2357, prayerAdjustments)
  );

  useEffect(() => {
    const interval = setInterval(() => {
      setPrayerData(calculateEgyptianPrayerTimes(new Date(), 30.0444, 31.2357, prayerAdjustments));
    }, 30000);
    return () => clearInterval(interval);
  }, [prayerAdjustments]);

  // Study Timer Interval
  useEffect(() => {
    let interval: any = null;
    if (isTimerRunning && timerSeconds > 0) {
      interval = setInterval(() => {
        setTimerSeconds(prev => prev - 1);
      }, 1000);
    } else if (timerSeconds === 0 && isTimerRunning) {
      setIsTimerRunning(false);
      // Play study sound & trigger notification
      notificationService.triggerAlarm(
        `مذاكرة ${selectedSubject}`,
        'schedule',
        '/audio/المذاكره.mp3'
      );
      // Trigger Evaluation Dialog
      onTriggerEvaluation('study', selectedSubject);
      setTimerSeconds(25 * 60);
    }
    return () => clearInterval(interval);
  }, [isTimerRunning, timerSeconds, selectedSubject]);

  const toggleTimer = () => setIsTimerRunning(!isTimerRunning);
  const resetTimer = () => {
    setIsTimerRunning(false);
    setTimerSeconds(25 * 60);
  };

  const formatTimer = (totalSec: number) => {
    const mins = Math.floor(totalSec / 60);
    const secs = totalSec % 60;
    return `${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}`;
  };

  // Determine today in Arabic
  const daysMap = ['الأحد', 'الاثنين', 'الثلاثاء', 'الأربعاء', 'الخميس', 'الجمعة', 'السبت'];
  const todayArabic = daysMap[new Date().getDay()] as any;

  // Filter today's schedule for current section
  const todayClasses = schedule.filter(item => {
    if (item.day !== todayArabic) return false;
    if (item.section && item.section !== user.section) return false;
    return true;
  });

  return (
    <div className="space-y-5 pb-20 animate-in fade-in duration-300">
      
      {/* 1. Next Prayer Card (الصلاة القادمة) */}
      <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-6 shadow-xl border border-purple-100 dark:border-purple-900/60 transition relative overflow-hidden">
        <div className="flex items-center justify-between mb-4">
          <div className="flex items-center gap-3">
            <div className="w-12 h-12 rounded-full bg-emerald-500/15 border border-emerald-500/30 flex items-center justify-center text-emerald-600 dark:text-emerald-400">
              <Clock className="w-6 h-6" />
            </div>
            <div>
              <span className="text-xs font-bold text-emerald-600 dark:text-emerald-400">
                الصلاة القادمة
              </span>
              <h3 className="text-xl font-bold text-slate-800 dark:text-white">
                صلاة {prayerData.nextPrayer}
              </h3>
            </div>
          </div>
          <div className="text-left">
            <span className="text-2xl font-black text-purple-700 dark:text-purple-300 font-mono">
              {prayerData.nextPrayerTime}
            </span>
            <p className="text-[11px] text-slate-500 dark:text-purple-300/70 font-medium">
              متبقي {prayerData.timeRemaining}
            </p>
          </div>
        </div>

        {/* Five Prayers Horizontal Strip */}
        <div className="grid grid-cols-5 gap-1.5 pt-3 border-t border-slate-100 dark:border-purple-900/40 text-center">
          {[
            { name: 'الفجر', time: prayerData.fajr },
            { name: 'الظهر', time: prayerData.dhuhr },
            { name: 'العصر', time: prayerData.asr },
            { name: 'المغرب', time: prayerData.maghrib },
            { name: 'العشاء', time: prayerData.isha },
          ].map((p) => {
            const isNext = p.name === prayerData.nextPrayer;
            return (
              <div
                key={p.name}
                className={`p-2 rounded-2xl transition ${
                  isNext
                    ? 'bg-purple-700 text-white shadow-md'
                    : 'bg-slate-50 dark:bg-purple-900/40 text-slate-700 dark:text-purple-200'
                }`}
              >
                <div className="text-[11px] font-bold">{p.name}</div>
                <div className="text-xs font-semibold mt-0.5">{p.time}</div>
              </div>
            );
          })}
        </div>

        {/* Adhan Audio Test Button */}
        <div className="mt-3 flex justify-end">
          <button
            onClick={() => audioPlayer.playSound('/audio/الاذان.Mp3')}
            className="text-xs text-purple-600 dark:text-purple-300 hover:text-purple-800 flex items-center gap-1 font-bold px-3 py-1.5 rounded-full bg-purple-50 dark:bg-purple-900/50"
          >
            <Volume2 className="w-3.5 h-3.5 text-emerald-500" />
            <span>تجربة صوت الأذان</span>
          </button>
        </div>
      </div>

      {/* 2. Today's Schedule Card (جدول اليوم) */}
      <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-6 shadow-xl border border-purple-100 dark:border-purple-900/60 transition">
        <div className="flex items-center justify-between mb-4">
          <div className="flex items-center gap-3">
            <div className="w-12 h-12 rounded-full bg-purple-500/15 border border-purple-500/30 flex items-center justify-center text-purple-600 dark:text-purple-300">
              <Calendar className="w-6 h-6" />
            </div>
            <div>
              <span className="text-xs font-bold text-purple-600 dark:text-purple-400">
                جدول اليوم ({todayArabic})
              </span>
              <h3 className="text-lg font-bold text-slate-800 dark:text-white">
                محاضرات وسكاشن سكشن {user.section}
              </h3>
            </div>
          </div>
          <button
            onClick={() => onNavigateTab('schedule')}
            className="w-9 h-9 rounded-full bg-slate-100 dark:bg-purple-900 flex items-center justify-center text-slate-600 dark:text-purple-300 hover:bg-slate-200"
          >
            <ChevronLeft className="w-5 h-5" />
          </button>
        </div>

        {todayClasses.length === 0 ? (
          <div className="py-8 text-center text-slate-400 dark:text-purple-300/60 text-sm">
            لا توجد محاضرات مجدولة لهذا اليوم
          </div>
        ) : (
          <div className="space-y-2.5">
            {todayClasses.map((item) => (
              <div
                key={item.id}
                className="p-3.5 rounded-2xl bg-slate-50 dark:bg-purple-900/30 border border-slate-100 dark:border-purple-800/40 flex items-center justify-between"
              >
                <div>
                  <h4 className="font-bold text-sm text-slate-800 dark:text-white">
                    {item.title}
                  </h4>
                  <div className="flex items-center gap-2 mt-1 text-xs text-slate-500 dark:text-purple-300/70">
                    <span>{item.location}</span>
                    <span>•</span>
                    <span className="text-purple-600 dark:text-purple-300 font-medium">
                      {item.type}
                    </span>
                  </div>
                </div>
                <div className="text-left font-mono font-bold text-xs text-purple-700 dark:text-purple-300 bg-purple-100 dark:bg-purple-900/60 px-3 py-1.5 rounded-full">
                  {item.startTime} - {item.endTime}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* 3. Current Study Session Card (المذاكرة الحالية) */}
      <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-6 shadow-xl border border-purple-100 dark:border-purple-900/60 transition">
        <div className="flex items-center justify-between mb-4">
          <div className="flex items-center gap-3">
            <div className="w-12 h-12 rounded-full bg-indigo-500/15 border border-indigo-500/30 flex items-center justify-center text-indigo-600 dark:text-indigo-400">
              <BookOpen className="w-6 h-6" />
            </div>
            <div>
              <span className="text-xs font-bold text-indigo-600 dark:text-indigo-400">
                المذاكرة الحالية
              </span>
              <h3 className="text-lg font-bold text-slate-800 dark:text-white">
                تايمر الجلسة الدراسية
              </h3>
            </div>
          </div>
          <select
            value={selectedSubject}
            onChange={(e) => setSelectedSubject(e.target.value)}
            className="text-xs font-bold bg-slate-100 dark:bg-purple-900 text-slate-800 dark:text-white px-3 py-1.5 rounded-full border border-slate-200 dark:border-purple-700 focus:outline-none"
          >
            <option value="Data Structures">Data Structures</option>
            <option value="Algorithm Analysis">Algorithm Analysis</option>
            <option value="Computer Networks">Computer Networks</option>
            <option value="Linear Algebra">Linear Algebra</option>
            <option value="English II">English II</option>
          </select>
        </div>

        {/* Timer Display */}
        <div className="py-6 text-center">
          <div className="text-5xl font-black font-mono tracking-wider text-slate-800 dark:text-white">
            {formatTimer(timerSeconds)}
          </div>
          <p className="text-xs text-slate-400 dark:text-purple-300/70 mt-2 font-medium">
            جلسة مذاكرة لمادة: {selectedSubject}
          </p>
        </div>

        {/* Timer Control Buttons */}
        <div className="flex items-center justify-center gap-3">
          <button
            onClick={toggleTimer}
            className={`px-8 py-3 rounded-full font-bold text-sm text-white shadow-lg flex items-center gap-2 transition active:scale-95 ${
              isTimerRunning
                ? 'bg-amber-500 shadow-amber-500/30'
                : 'bg-gradient-to-r from-purple-600 to-indigo-600 shadow-purple-600/30'
            }`}
          >
            {isTimerRunning ? (
              <>
                <Pause className="w-4 h-4" />
                <span>إيقاف مؤقت</span>
              </>
            ) : (
              <>
                <Play className="w-4 h-4" />
                <span>بدء المذاكرة</span>
              </>
            )}
          </button>

          <button
            onClick={resetTimer}
            className="w-11 h-11 rounded-full bg-slate-100 dark:bg-purple-900 text-slate-600 dark:text-purple-300 flex items-center justify-center hover:bg-slate-200 active:scale-95 transition"
            title="إعادة التعيين"
          >
            <RotateCcw className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* Quick Access Badges for Athkar & Exercise */}
      <div className="grid grid-cols-2 gap-3">
        <button
          onClick={() => onNavigateTab('prices')}
          className="p-4 rounded-3xl bg-white dark:bg-purple-950/80 border border-purple-100 dark:border-purple-900/60 shadow-lg text-right flex items-center justify-between hover:border-purple-300 transition group"
        >
          <div>
            <span className="text-[11px] font-bold text-emerald-600 dark:text-emerald-400 block">
              أذكار اليوم
            </span>
            <h4 className="font-bold text-sm text-slate-800 dark:text-white mt-0.5">
              حصن المسلم
            </h4>
          </div>
          <div className="w-10 h-10 rounded-full bg-emerald-500/10 flex items-center justify-center text-emerald-600 dark:text-emerald-400 group-hover:scale-105 transition">
            <HeartHandshake className="w-5 h-5" />
          </div>
        </button>

        <button
          onClick={() => onNavigateTab('exercises')}
          className="p-4 rounded-3xl bg-white dark:bg-purple-950/80 border border-purple-100 dark:border-purple-900/60 shadow-lg text-right flex items-center justify-between hover:border-purple-300 transition group"
        >
          <div>
            <span className="text-[11px] font-bold text-purple-600 dark:text-purple-400 block">
              اللياقة والنشاط
            </span>
            <h4 className="font-bold text-sm text-slate-800 dark:text-white mt-0.5">
              تمرين اليوم
            </h4>
          </div>
          <div className="w-10 h-10 rounded-full bg-purple-500/10 flex items-center justify-center text-purple-600 dark:text-purple-400 group-hover:scale-105 transition">
            <Dumbbell className="w-5 h-5" />
          </div>
        </button>
      </div>

    </div>
  );
};
