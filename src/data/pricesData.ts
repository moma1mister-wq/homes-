export interface PriceItem {
  id: string;
  name: string;
  category: 'كتب ومراجع' | 'أدوات معملية' | 'اشتراكات ومواصلات' | 'رسوم دراسية' | 'أطعمة ومشروبات' | 'متفرقات';
  price: number; // in EGP
  quantity: number;
  date: string;
  notes?: string;
}

export const INITIAL_PRICES: PriceItem[] = [
  {
    id: 'pr_1',
    name: 'كتاب Algorithm Analysis & Data Structures',
    category: 'كتب ومراجع',
    price: 180,
    quantity: 1,
    date: '2026-10-01',
    notes: 'مكتبة الكلية'
  },
  {
    id: 'pr_2',
    name: 'اشتراك مترو الطلبة - 3 شهور خطين',
    category: 'اشتراكات ومواصلات',
    price: 150,
    quantity: 1,
    date: '2026-10-05',
    notes: 'محطة المظلات / الشهداء'
  },
  {
    id: 'pr_3',
    name: 'فلاشة 64GB لمشاريع الذكاء الاصطناعي',
    category: 'أدوات معملية',
    price: 220,
    quantity: 1,
    date: '2026-10-10',
    notes: 'معمل الحاسبات'
  },
  {
    id: 'pr_4',
    name: 'مرجع Computer Networks الرسمى',
    category: 'كتب ومراجع',
    price: 140,
    quantity: 1,
    date: '2026-10-12',
    notes: 'مكتبة الأزهر'
  },
  {
    id: 'pr_5',
    name: 'كشكول سلك 200 ورقة لمادة Linear Algebra',
    category: 'متفرقات',
    price: 65,
    quantity: 2,
    date: '2026-10-15',
    notes: 'مستلزمات دراسية'
  },
  {
    id: 'pr_6',
    name: 'رسوم المعامل والخدمات التعليمية',
    category: 'رسوم دراسية',
    price: 450,
    quantity: 1,
    date: '2026-09-25',
    notes: 'خزينة الكلية'
  }
];
