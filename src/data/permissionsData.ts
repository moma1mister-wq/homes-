export interface PermissionItem {
  id: string;
  title: string;
  permissionName: string;
  description: string;
  status: 'granted' | 'denied' | 'prompt';
  isCrucial: boolean;
}

export const ANDROID_PERMISSIONS: PermissionItem[] = [
  {
    id: 'perm_notif',
    title: 'الإشعارات (Notifications)',
    permissionName: 'android.permission.POST_NOTIFICATIONS',
    description: 'ضرورية لعرض تنبيهات الصلاة، ومواعيد المذاكرة، والجدول الدراسي، وتذكير الأذكار والتمارين في الوقت المحدد.',
    status: 'granted',
    isCrucial: true
  },
  {
    id: 'perm_alarm',
    title: 'المنبهات الدقيقة (Exact Alarms)',
    permissionName: 'android.permission.SCHEDULE_EXACT_ALARM',
    description: 'تسمح للنظام بإيقاظ جهازك بدقة بالثانية لتشغيل الأذان والتنبيه الصوتي حتى لو كان التطبيق مغلقاً أو الجهاز في وضع السكون.',
    status: 'granted',
    isCrucial: true
  },
  {
    id: 'perm_loc',
    title: 'الموقع الجغرافي (Location)',
    permissionName: 'android.permission.ACCESS_FINE_LOCATION',
    description: 'يُستخدم حصرياً لحساب مواقيت الصلوات الخمس بدقة الهيئة المصرية العامة للمساحة حسب إحداثيات مدينتك أوفلاين.',
    status: 'granted',
    isCrucial: true
  },
  {
    id: 'perm_storage',
    title: 'الملفات والتخزين (Storage & Books)',
    permissionName: 'android.permission.READ_EXTERNAL_STORAGE',
    description: 'لقراءة كتب مكتبة منارة وفتح ملفات الـ PDF والوسائط وتخزين البيانات محلياً بدون إنترنت.',
    status: 'granted',
    isCrucial: false
  },
  {
    id: 'perm_battery',
    title: 'تجاهل تحسين البطارية (Battery Whitelist)',
    permissionName: 'android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS',
    description: 'منع نظام أندرويد من قتل منبهات الصلاة والمذاكرة في الخلفية لضمان استمرار عمل التنبيهات دائماً.',
    status: 'granted',
    isCrucial: true
  },
  {
    id: 'perm_vibrate',
    title: 'الاهتزاز (Vibration)',
    permissionName: 'android.permission.VIBRATE',
    description: 'لتفعيل الاهتزاز مع صوت التنبيه عند حلول موعد أي حدث دراسي أو ديني.',
    status: 'granted',
    isCrucial: false
  }
];
