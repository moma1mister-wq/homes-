import React, { useState, useEffect } from 'react';
import { NavTab, UserProfile, EvaluationRecord } from './types';
import { INITIAL_SCHEDULE, ScheduleItem } from './data/scheduleData';
import { calculateEgyptianPrayerTimes, PrayerAdjustment } from './data/prayerTimesEngine';
import { notificationService, ActiveAlarm } from './utils/notificationService';
import { audioPlayer } from './utils/audioPlayer';
import { storageService } from './utils/storageService';

import { Navbar } from './components/Navbar';
import { BottomNav } from './components/BottomNav';
import { AlarmBanner } from './components/AlarmBanner';
import { EvaluationModal } from './components/EvaluationModal';

import { LoginView } from './views/LoginView';
import { HomeView } from './views/HomeView';
import { ScheduleView } from './views/ScheduleView';
import { QuranView } from './views/QuranView';
import { BooksView } from './views/BooksView';
import { ExercisesView } from './views/ExercisesView';
import { PricesView } from './views/PricesView';
import { SettingsView } from './views/SettingsView';

export const App: React.FC = () => {
  // User Profile & Login State
  const [user, setUser] = useState<UserProfile>(() => {
    return storageService.get<UserProfile>('user_profile', {
      username: 'طالب الأزهر',
      isLoggedIn: true,
      section: 1,
      level: 'Level-2',
      college: 'كلية الحاسبات والذكاء الاصطناعي - جامعة الأزهر',
      theme: 'light'
    });
  });

  const [activeTab, setActiveTab] = useState<NavTab>('home');

  // Study Schedule
  const [schedule, setSchedule] = useState<ScheduleItem[]>(() => {
    return storageService.get<ScheduleItem[]>('study_schedule', INITIAL_SCHEDULE);
  });

  // Prayer Calculation Adjustments
  const [prayerAdjustments, setPrayerAdjustments] = useState<PrayerAdjustment>(() => {
    return storageService.get<PrayerAdjustment>('prayer_adjustments', {
      fajr: 0,
      sunrise: 0,
      dhuhr: 0,
      asr: 0,
      maghrib: 0,
      isha: 0
    });
  });

  // Active Alarm State
  const [currentAlarm, setCurrentAlarm] = useState<ActiveAlarm | null>(null);

  // Evaluation Modal State
  const [evaluationModal, setEvaluationModal] = useState<{
    isOpen: boolean;
    type: 'study' | 'exercise';
    title: string;
  }>({
    isOpen: false,
    type: 'study',
    title: ''
  });

  // Evaluations History
  const [evaluations, setEvaluations] = useState<EvaluationRecord[]>(() => {
    return storageService.get<EvaluationRecord[]>('evaluations_history', []);
  });

  // Handle Theme
  useEffect(() => {
    if (user.theme === 'dark') {
      document.documentElement.classList.add('dark');
    } else {
      document.documentElement.classList.remove('dark');
    }
    storageService.set('user_profile', user);
  }, [user]);

  // Save Schedule changes
  const handleUpdateSchedule = (newSchedule: ScheduleItem[]) => {
    setSchedule(newSchedule);
    storageService.set('study_schedule', newSchedule);
  };

  // Save Prayer Adjustments
  const handleUpdateAdjustments = (newAdj: PrayerAdjustment) => {
    setPrayerAdjustments(newAdj);
    storageService.set('prayer_adjustments', newAdj);
  };

  // Subscribe to Alarms
  useEffect(() => {
    const unsubscribe = notificationService.subscribe((alarm) => {
      setCurrentAlarm(alarm);
    });
    return () => unsubscribe();
  }, []);

  // Request Notification Permissions on start
  useEffect(() => {
    notificationService.requestPermissions();
  }, []);

  const handleDismissAlarm = () => {
    audioPlayer.stopSound();
    setCurrentAlarm(null);
  };

  const handleAlarmNavigate = () => {
    if (currentAlarm) {
      audioPlayer.stopSound();
      setActiveTab(currentAlarm.targetTab);
      setCurrentAlarm(null);
    }
  };

  const handleOpenEvaluation = (type: 'study' | 'exercise', title: string) => {
    setEvaluationModal({
      isOpen: true,
      type,
      title
    });
  };

  const handleSaveEvaluation = (recordData: Omit<EvaluationRecord, 'id' | 'date'>) => {
    const newRecord: EvaluationRecord = {
      id: `eval_${Date.now()}`,
      date: new Date().toISOString().split('T')[0],
      ...recordData
    };
    const updated = [newRecord, ...evaluations];
    setEvaluations(updated);
    storageService.set('evaluations_history', updated);
  };

  const toggleTheme = () => {
    setUser(prev => ({
      ...prev,
      theme: prev.theme === 'dark' ? 'light' : 'dark'
    }));
  };

  if (!user.isLoggedIn) {
    return <LoginView onLogin={(profile) => setUser(profile)} />;
  }

  return (
    <div className="min-h-screen bg-slate-100 dark:bg-purple-950/95 text-slate-900 dark:text-white transition-colors duration-300 font-sans antialiased relative selection:bg-purple-500 selection:text-white">
      
      {/* Top Alarm Banner */}
      <AlarmBanner
        alarm={currentAlarm}
        onDismiss={handleDismissAlarm}
        onNavigate={handleAlarmNavigate}
      />

      {/* Top Navbar */}
      <Navbar
        user={user}
        onToggleTheme={toggleTheme}
        onOpenNotifications={() => setActiveTab('settings')}
        onOpenPermissions={() => setActiveTab('settings')}
      />

      {/* Main Container */}
      <main className="max-w-4xl mx-auto px-4 pt-5 pb-24">
        {activeTab === 'home' && (
          <HomeView
            user={user}
            schedule={schedule}
            prayerAdjustments={prayerAdjustments}
            onNavigateTab={(tab) => setActiveTab(tab)}
            onTriggerEvaluation={handleOpenEvaluation}
          />
        )}

        {activeTab === 'schedule' && (
          <ScheduleView
            schedule={schedule}
            userSection={user.section}
            onUpdateSchedule={handleUpdateSchedule}
          />
        )}

        {activeTab === 'quran' && <QuranView />}

        {activeTab === 'books' && <BooksView />}

        {activeTab === 'exercises' && (
          <ExercisesView onTriggerEvaluation={handleOpenEvaluation} />
        )}

        {activeTab === 'prices' && <PricesView />}

        {activeTab === 'settings' && (
          <SettingsView
            user={user}
            prayerAdjustments={prayerAdjustments}
            onUpdateUser={(updated) => setUser(updated)}
            onUpdateAdjustments={handleUpdateAdjustments}
          />
        )}
      </main>

      {/* Bottom Floating Navigation Bar (7 Sections) */}
      <BottomNav
        activeTab={activeTab}
        onTabChange={(tab) => setActiveTab(tab)}
        isDark={user.theme === 'dark'}
      />

      {/* Post-Session Evaluation Dialog */}
      <EvaluationModal
        isOpen={evaluationModal.isOpen}
        type={evaluationModal.type}
        title={evaluationModal.title}
        onClose={() => setEvaluationModal({ ...evaluationModal, isOpen: false })}
        onSubmit={handleSaveEvaluation}
      />

    </div>
  );
};
export default App;
