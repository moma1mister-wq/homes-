export interface ScheduleItem {
  id: string;
  day: 'السبت' | 'الأحد' | 'الاثنين' | 'الثلاثاء' | 'الأربعاء' | 'الخميس' | 'الجمعة';
  title: string;
  startTime: string; // "08:00 ص"
  endTime: string;   // "10:00 ص"
  location: string;
  type: 'محاضرة' | 'سكشن' | 'مذاكرة' | 'أونلاين';
  section?: 1 | 2; // optional section filter
  frequency: 'مرة واحدة' | 'يومي' | 'أسبوعي';
  customSound?: string;
  notes?: string;
}

export const INITIAL_SCHEDULE: ScheduleItem[] = [
  // السبت: مدرج 1
  {
    id: 'sch_sat_1',
    day: 'السبت',
    title: 'Algorithm Analysis',
    startTime: '08:00 ص',
    endTime: '10:00 ص',
    location: 'مدرج 1',
    type: 'محاضرة',
    frequency: 'أسبوعي'
  },
  {
    id: 'sch_sat_2',
    day: 'السبت',
    title: 'Computer Networks',
    startTime: '10:00 ص',
    endTime: '12:00 م',
    location: 'مدرج 1',
    type: 'محاضرة',
    frequency: 'أسبوعي'
  },
  {
    id: 'sch_sat_3',
    day: 'السبت',
    title: 'English II',
    startTime: '12:00 م',
    endTime: '02:00 م',
    location: 'مدرج 1',
    type: 'محاضرة',
    frequency: 'أسبوعي'
  },

  // الأحد: مدرج 1 والمعامل (حسب السكشن)
  {
    id: 'sch_sun_1',
    day: 'الأحد',
    title: 'Data Structures',
    startTime: '08:00 ص',
    endTime: '10:00 ص',
    location: 'مدرج 1',
    type: 'محاضرة',
    frequency: 'أسبوعي'
  },
  {
    id: 'sch_sun_2_sec1',
    day: 'الأحد',
    title: 'Algorithm Analysis سكشن 1',
    startTime: '10:00 ص',
    endTime: '12:00 م',
    location: 'معمل 1',
    type: 'سكشن',
    section: 1,
    frequency: 'أسبوعي'
  },
  {
    id: 'sch_sun_2_sec2',
    day: 'الأحد',
    title: 'Computer Networks سكشن 2',
    startTime: '10:00 ص',
    endTime: '12:00 م',
    location: 'معمل 2',
    type: 'سكشن',
    section: 2,
    frequency: 'أسبوعي'
  },
  {
    id: 'sch_sun_3_sec2',
    day: 'الأحد',
    title: 'Algorithm Analysis سكشن 2',
    startTime: '12:00 م',
    endTime: '02:00 م',
    location: 'معمل 1',
    type: 'سكشن',
    section: 2,
    frequency: 'أسبوعي'
  },
  {
    id: 'sch_sun_3_sec1',
    day: 'الأحد',
    title: 'Computer Networks سكشن 1',
    startTime: '12:00 م',
    endTime: '02:00 م',
    location: 'معمل 2',
    type: 'سكشن',
    section: 1,
    frequency: 'أسبوعي'
  },
  {
    id: 'sch_sun_4_sec1',
    day: 'الأحد',
    title: 'Data Structures سكشن 1',
    startTime: '02:00 م',
    endTime: '04:00 م',
    location: 'معمل 1',
    type: 'سكشن',
    section: 1,
    frequency: 'أسبوعي'
  },
  {
    id: 'sch_sun_4_sec2',
    day: 'الأحد',
    title: 'Data Structures سكشن 2',
    startTime: '02:00 م',
    endTime: '04:00 م',
    location: 'معمل 2',
    type: 'سكشن',
    section: 2,
    frequency: 'أسبوعي'
  },

  // الاثنين: مدرج 1
  {
    id: 'sch_mon_1',
    day: 'الاثنين',
    title: 'Linear Algebra',
    startTime: '08:00 ص',
    endTime: '10:00 ص',
    location: 'مدرج 1',
    type: 'محاضرة',
    frequency: 'أسبوعي'
  },
  {
    id: 'sch_mon_2',
    day: 'الاثنين',
    title: 'Linear Algebra Tutorial',
    startTime: '10:00 ص',
    endTime: '12:00 م',
    location: 'مدرج 1',
    type: 'سكشن',
    frequency: 'أسبوعي'
  },

  // الأربعاء أونلاين
  {
    id: 'sch_wed_1',
    day: 'الأربعاء',
    title: 'Biography of Prophet and History of Caliphs',
    startTime: '10:00 ص',
    endTime: '12:00 م',
    location: 'أونلاين',
    type: 'أونلاين',
    frequency: 'أسبوعي'
  },
  {
    id: 'sch_wed_2',
    day: 'الأربعاء',
    title: 'Human Rights',
    startTime: '12:00 م',
    endTime: '02:00 م',
    location: 'أونلاين',
    type: 'أونلاين',
    frequency: 'أسبوعي'
  }
];
