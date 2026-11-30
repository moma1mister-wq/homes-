export type NavTab = 'home' | 'schedule' | 'quran' | 'books' | 'exercises' | 'prices' | 'settings';

export interface UserProfile {
  username: string;
  isLoggedIn: boolean;
  section: 1 | 2;
  level: string;
  college: string;
  theme: 'light' | 'dark';
}

export interface NotificationLogItem {
  id: string;
  timestamp: string;
  title: string;
  targetTab: NavTab;
  soundName: string;
  status: 'triggered' | 'dismissed';
}

export interface EvaluationRecord {
  id: string;
  date: string;
  type: 'study' | 'exercise';
  title: string;
  rating: number; // 1-5
  notes?: string;
  completed: boolean;
}
