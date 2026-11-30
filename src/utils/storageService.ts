// Local Storage Service for Offline Persistence & Backup
export const storageService = {
  get<T>(key: string, defaultValue: T): T {
    try {
      const item = localStorage.getItem(`study_app_${key}`);
      return item ? JSON.parse(item) : defaultValue;
    } catch (e) {
      console.error(`Error reading key ${key} from storage:`, e);
      return defaultValue;
    }
  },

  set<T>(key: string, value: T): void {
    try {
      localStorage.setItem(`study_app_${key}`, JSON.stringify(value));
    } catch (e) {
      console.error(`Error saving key ${key} to storage:`, e);
    }
  },

  remove(key: string): void {
    try {
      localStorage.removeItem(`study_app_${key}`);
    } catch (e) {}
  },

  exportBackup(): string {
    const backup: Record<string, any> = {};
    for (let i = 0; i < localStorage.length; i++) {
      const key = localStorage.key(i);
      if (key && key.startsWith('study_app_')) {
        try {
          backup[key] = JSON.parse(localStorage.getItem(key) || 'null');
        } catch (e) {
          backup[key] = localStorage.getItem(key);
        }
      }
    }
    return JSON.stringify(backup, null, 2);
  },

  importBackup(jsonString: string): boolean {
    try {
      const backup = JSON.parse(jsonString);
      Object.keys(backup).forEach(key => {
        if (key.startsWith('study_app_')) {
          localStorage.setItem(key, JSON.stringify(backup[key]));
        }
      });
      return true;
    } catch (e) {
      console.error('Failed to import backup:', e);
      return false;
    }
  }
};
