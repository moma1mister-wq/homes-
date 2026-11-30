import { audioPlayer } from './audioPlayer';
import { NavTab, NotificationLogItem } from '../types';

export interface ActiveAlarm {
  id: string;
  title: string;
  targetTab: NavTab;
  soundUrl: string;
  timestamp: string;
}

type AlarmCallback = (alarm: ActiveAlarm) => void;

class NotificationSchedulerService {
  private listeners: AlarmCallback[] = [];
  private triggeredIds: Set<string> = new Set();
  private notificationHistory: NotificationLogItem[] = [];

  constructor() {
    this.loadHistory();
  }

  public subscribe(callback: AlarmCallback): () => void {
    this.listeners.push(callback);
    return () => {
      this.listeners = this.listeners.filter(cb => cb !== callback);
    };
  }

  public async requestPermissions(): Promise<boolean> {
    if (!('Notification' in window)) return false;
    try {
      const permission = await Notification.requestPermission();
      return permission === 'granted';
    } catch (e) {
      return false;
    }
  }

  public triggerAlarm(title: string, targetTab: NavTab, soundUrl: string, uniqueTag?: string): void {
    const id = uniqueTag || `${title}_${Date.now()}`;
    if (this.triggeredIds.has(id)) {
      return; // Anti-duplication guarantee
    }
    this.triggeredIds.add(id);

    const activeAlarm: ActiveAlarm = {
      id,
      title,
      targetTab,
      soundUrl,
      timestamp: new Date().toLocaleTimeString('ar-EG', { hour: '2-digit', minute: '2-digit' })
    };

    // Play sound and vibration
    audioPlayer.playSound(soundUrl, true);

    // Show native Web / Android notification
    if ('Notification' in window && Notification.permission === 'granted') {
      try {
        if ('serviceWorker' in navigator && navigator.serviceWorker.controller) {
          navigator.serviceWorker.controller.postMessage({
            type: 'SCHEDULE_ALARM',
            title: title, // Short text only
            delayMs: 0,
            tag: id,
            url: `/?tab=${targetTab}`
          });
        } else {
          new Notification(title, {
            body: title,
            icon: '/icon.svg',
            tag: id,
            renotify: true,
            vibrate: [300, 150, 300, 150, 500]
          });
        }
      } catch (e) {
        console.warn('Native notification failed:', e);
      }
    }

    // Log diagnostic
    const logItem: NotificationLogItem = {
      id,
      timestamp: new Date().toLocaleTimeString('ar-EG', { hour: '2-digit', minute: '2-digit', second: '2-digit' }),
      title,
      targetTab,
      soundName: soundUrl.split('/').pop() || 'نغمة افتراضية',
      status: 'triggered'
    };
    this.notificationHistory.unshift(logItem);
    this.saveHistory();

    // Notify UI listeners (top banner / modal)
    this.listeners.forEach(cb => cb(activeAlarm));
  }

  public scheduleTestAlarm(seconds: number = 10, onStart?: () => void): void {
    if (onStart) onStart();
    setTimeout(() => {
      this.triggerAlarm('اختبار التنبيه الذكي', 'settings', '/audio/المذاكره.mp3', `test_${Date.now()}`);
    }, seconds * 1000);
  }

  public getHistory(): NotificationLogItem[] {
    return [...this.notificationHistory];
  }

  public clearHistory(): void {
    this.notificationHistory = [];
    this.saveHistory();
  }

  private loadHistory(): void {
    try {
      const data = localStorage.getItem('study_notif_history');
      if (data) {
        this.notificationHistory = JSON.parse(data);
      }
    } catch (e) {}
  }

  private saveHistory(): void {
    try {
      localStorage.setItem('study_notif_history', JSON.stringify(this.notificationHistory.slice(0, 100)));
    } catch (e) {}
  }
}

export const notificationService = new NotificationSchedulerService();
