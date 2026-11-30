export interface RingtoneItem {
  id: string;
  section: string;
  sectionKey: 'prayer' | 'athkar' | 'exercise' | 'study' | 'quran' | 'books' | 'rating' | 'general';
  name: string;
  filename: string;
  url: string;
  duration?: string;
  isMatched: boolean;
}

export const INITIAL_RINGTONES: RingtoneItem[] = [
  {
    id: 'ring_1',
    section: 'الصلوات (مواقيت الصلاة)',
    sectionKey: 'prayer',
    name: 'أذان الصلوات (صوت المؤذن الحقيقي)',
    filename: 'الاذان.Mp3',
    url: '/audio/الاذان.Mp3',
    isMatched: true
  },
  {
    id: 'ring_2',
    section: 'الأذكار (الصباح والمساء)',
    sectionKey: 'athkar',
    name: 'نغمة الأذكار',
    filename: 'الاذكار.mp3',
    url: '/audio/الاذكار.mp3',
    isMatched: true
  },
  {
    id: 'ring_3',
    section: 'التمارين الرياضية',
    sectionKey: 'exercise',
    name: 'تنبيه التمارين',
    filename: 'التمارين.mp3',
    url: '/audio/التمارين.mp3',
    isMatched: true
  },
  {
    id: 'ring_4',
    section: 'المذاكرة والجدول الدراسي والتايمر',
    sectionKey: 'study',
    name: 'تنبيه المذاكرة',
    filename: 'المذاكره.mp3',
    url: '/audio/المذاكره.mp3',
    isMatched: true
  },
  {
    id: 'ring_5',
    section: 'المصحف الشريف',
    sectionKey: 'quran',
    name: 'نغمة القرآن',
    filename: 'القران.mp3',
    url: '/audio/القران.mp3',
    isMatched: true
  },
  {
    id: 'ring_6',
    section: 'الكتب والمطالعة',
    sectionKey: 'books',
    name: 'نغمة القراءة',
    filename: 'القراءه.m4a',
    url: '/audio/القراءه.m4a',
    isMatched: true
  }
];
