import React, { useState } from 'react';
import { 
  Tag, 
  Search, 
  Plus, 
  Trash2, 
  Edit3, 
  Check, 
  X, 
  HeartHandshake, 
  RotateCcw, 
  Volume2, 
  Receipt, 
  BookOpen,
  DollarSign
} from 'lucide-react';
import { INITIAL_PRICES, PriceItem } from '../data/pricesData';
import { HISN_ALMUSLIM_ATHKAR, AthkarItem } from '../data/hisnMuslimData';
import { audioPlayer } from '../utils/audioPlayer';

export const PricesView: React.FC = () => {
  const [activeSubTab, setActiveSubTab] = useState<'athkar' | 'prices'>('athkar');

  // Prices State
  const [prices, setPrices] = useState<PriceItem[]>(INITIAL_PRICES);
  const [priceSearch, setPriceSearch] = useState('');
  const [isPriceModalOpen, setIsPriceModalOpen] = useState(false);
  const [editingPrice, setEditingPrice] = useState<PriceItem | null>(null);

  // Price Form Fields
  const [itemName, setItemName] = useState('');
  const [itemCat, setItemCat] = useState<PriceItem['category']>('كتب ومراجع');
  const [itemPrice, setItemPrice] = useState(100);
  const [itemQty, setItemQty] = useState(1);
  const [itemNotes, setItemNotes] = useState('');

  // Athkar State & Touch Counters
  const [athkarList] = useState<AthkarItem[]>(HISN_ALMUSLIM_ATHKAR);
  const [athkarSearch, setAthkarSearch] = useState('');
  const [selectedAthkarCat, setSelectedAthkarCat] = useState<string>('الكل');
  const [counts, setCounts] = useState<Record<string, number>>({});

  const athkarCategories = ['الكل', 'أذكار الصباح', 'أذكار المساء', 'أذكار النوم', 'أذكار الاستيقاظ', 'أذكار السفر', 'دعاء الكرب والهم'];

  const handleIncrementCount = (id: string, targetCount: number) => {
    const current = counts[id] || 0;
    if (current < targetCount) {
      const next = current + 1;
      setCounts(prev => ({ ...prev, [id]: next }));
      if ('vibrate' in navigator) {
        navigator.vibrate(next === targetCount ? [100, 50, 100] : 30);
      }
    }
  };

  const handleResetCount = (id: string) => {
    setCounts(prev => ({ ...prev, [id]: 0 }));
  };

  // Filter Athkar
  const filteredAthkar = athkarList.filter(a => {
    const matchesCat = selectedAthkarCat === 'الكل' || a.categoryAr === selectedAthkarCat;
    const matchesQuery = a.title.includes(athkarSearch) || a.text.includes(athkarSearch);
    return matchesCat && matchesQuery;
  });

  // Filter Prices
  const filteredPrices = prices.filter(p => 
    p.name.includes(priceSearch) || p.category.includes(priceSearch)
  );

  const totalPriceSum = filteredPrices.reduce((sum, p) => sum + (p.price * p.quantity), 0);

  const handleOpenAddPrice = () => {
    setEditingPrice(null);
    setItemName('');
    setItemCat('كتب ومراجع');
    setItemPrice(50);
    setItemQty(1);
    setItemNotes('');
    setIsPriceModalOpen(true);
  };

  const handleOpenEditPrice = (item: PriceItem) => {
    setEditingPrice(item);
    setItemName(item.name);
    setItemCat(item.category);
    setItemPrice(item.price);
    setItemQty(item.quantity);
    setItemNotes(item.notes || '');
    setIsPriceModalOpen(true);
  };

  const handleDeletePrice = (id: string) => {
    setPrices(prices.filter(p => p.id !== id));
  };

  const handleSavePrice = (e: React.FormEvent) => {
    e.preventDefault();
    if (!itemName.trim()) return;

    if (editingPrice) {
      setPrices(prices.map(p => {
        if (p.id === editingPrice.id) {
          return {
            ...p,
            name: itemName.trim(),
            category: itemCat,
            price: Number(itemPrice),
            quantity: Number(itemQty),
            notes: itemNotes.trim()
          };
        }
        return p;
      }));
    } else {
      const newItem: PriceItem = {
        id: `pr_${Date.now()}`,
        name: itemName.trim(),
        category: itemCat,
        price: Number(itemPrice),
        quantity: Number(itemQty),
        date: new Date().toISOString().split('T')[0],
        notes: itemNotes.trim()
      };
      setPrices([...prices, newItem]);
    }
    setIsPriceModalOpen(false);
  };

  return (
    <div className="space-y-4 pb-20 animate-in fade-in duration-300">
      
      {/* Top Section Nav Tabs (حصن المسلم & قائمة الأسعار) */}
      <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-3 shadow-lg border border-purple-100 dark:border-purple-900/60 flex items-center justify-between">
        <div className="flex bg-slate-100 dark:bg-purple-900/60 p-1 rounded-2xl w-full">
          <button
            onClick={() => setActiveSubTab('athkar')}
            className={`flex-1 py-2.5 rounded-xl text-xs font-bold transition flex items-center justify-center gap-1.5 ${
              activeSubTab === 'athkar'
                ? 'bg-purple-700 text-white shadow-md'
                : 'text-slate-600 dark:text-purple-300'
            }`}
          >
            <HeartHandshake className="w-4 h-4 text-emerald-400" />
            <span>حصن المسلم (الأذكار)</span>
          </button>

          <button
            onClick={() => setActiveSubTab('prices')}
            className={`flex-1 py-2.5 rounded-xl text-xs font-bold transition flex items-center justify-center gap-1.5 ${
              activeSubTab === 'prices'
                ? 'bg-purple-700 text-white shadow-md'
                : 'text-slate-600 dark:text-purple-300'
            }`}
          >
            <Tag className="w-4 h-4 text-emerald-400" />
            <span>قائمة الأسعار والميزانية</span>
          </button>
        </div>
      </div>

      {/* 1. ATHKAR VIEW (حصن المسلم) */}
      {activeSubTab === 'athkar' && (
        <div className="space-y-4">
          
          {/* Header Bar */}
          <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-5 shadow-lg border border-purple-100 dark:border-purple-900/60 space-y-3">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-lg font-bold text-slate-800 dark:text-white">
                  أذكار حصن المسلم
                </h3>
                <p className="text-xs text-purple-600 dark:text-purple-300">
                  أذكار الكتاب والسنة مع عدّاد اللمس الذكي
                </p>
              </div>

              <button
                onClick={() => audioPlayer.playSound('/audio/الاذكار.mp3')}
                className="px-3.5 py-1.5 rounded-full bg-purple-100 dark:bg-purple-900 text-purple-800 dark:text-purple-200 font-bold text-xs flex items-center gap-1 active:scale-95 transition"
              >
                <Volume2 className="w-4 h-4 text-emerald-500" />
                <span>صوت الأذكار</span>
              </button>
            </div>

            {/* Search */}
            <div className="relative">
              <input
                type="text"
                value={athkarSearch}
                onChange={(e) => setAthkarSearch(e.target.value)}
                placeholder="ابحث في الأذكار والأدعية..."
                className="w-full px-4 py-2 pr-10 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm focus:outline-none focus:ring-2 focus:ring-purple-600"
              />
              <Search className="w-4 h-4 text-slate-400 absolute right-3.5 top-3" />
            </div>

            {/* Categories */}
            <div className="flex gap-2 overflow-x-auto pb-1 scrollbar-none">
              {athkarCategories.map((c) => (
                <button
                  key={c}
                  onClick={() => setSelectedAthkarCat(c)}
                  className={`px-3 py-1.5 rounded-full text-xs font-bold whitespace-nowrap transition active:scale-95 ${
                    selectedAthkarCat === c
                      ? 'bg-purple-700 text-white shadow-md'
                      : 'bg-slate-100 dark:bg-purple-900/40 text-slate-700 dark:text-purple-200'
                  }`}
                >
                  {c}
                </button>
              ))}
            </div>
          </div>

          {/* Athkar Cards with Touch Counter */}
          <div className="space-y-3">
            {filteredAthkar.map((a) => {
              const count = counts[a.id] || 0;
              const isCompleted = count >= a.count;

              return (
                <div
                  key={a.id}
                  onClick={() => handleIncrementCount(a.id, a.count)}
                  className={`bg-white dark:bg-purple-950/80 rounded-3xl p-5 shadow-lg border transition cursor-pointer select-none relative overflow-hidden active:scale-[0.99] ${
                    isCompleted
                      ? 'border-emerald-500/70 bg-emerald-50/20 dark:bg-emerald-950/10'
                      : 'border-purple-100 dark:border-purple-900/60 hover:border-purple-300'
                  }`}
                >
                  {/* Top Category Badge & Reset */}
                  <div className="flex items-center justify-between mb-2">
                    <span className="text-[11px] font-bold px-2.5 py-0.5 rounded-full bg-purple-100 dark:bg-purple-900 text-purple-700 dark:text-purple-300">
                      {a.categoryAr}
                    </span>

                    <button
                      onClick={(e) => {
                        e.stopPropagation();
                        handleResetCount(a.id);
                      }}
                      className="w-7 h-7 rounded-full bg-slate-100 dark:bg-purple-900 text-slate-500 dark:text-purple-300 flex items-center justify-center hover:bg-slate-200"
                      title="إعادة ضبط العداد"
                    >
                      <RotateCcw className="w-3.5 h-3.5" />
                    </button>
                  </div>

                  <h4 className="font-bold text-base text-slate-800 dark:text-white mb-2">
                    {a.title}
                  </h4>

                  <p className="text-base sm:text-lg leading-relaxed text-slate-700 dark:text-slate-200 font-amiri mb-3 text-justify">
                    {a.text}
                  </p>

                  {a.virtue && (
                    <div className="text-xs text-emerald-700 dark:text-emerald-400 bg-emerald-50 dark:bg-emerald-950/40 p-2.5 rounded-2xl mb-3 font-medium">
                      {a.virtue}
                    </div>
                  )}

                  {/* Touch Counter Button */}
                  <div className="flex items-center justify-between pt-2 border-t border-slate-100 dark:border-purple-900/40">
                    <span className="text-xs text-slate-500 dark:text-purple-300">
                      المطلوب: {a.count} مرات
                    </span>

                    <div className={`px-5 py-2 rounded-full font-bold font-mono text-sm flex items-center gap-1.5 shadow-md transition ${
                      isCompleted
                        ? 'bg-emerald-500 text-white shadow-emerald-500/30'
                        : 'bg-purple-700 text-white shadow-purple-700/30'
                    }`}>
                      <span>{count}</span>
                      <span>/</span>
                      <span>{a.count}</span>
                    </div>
                  </div>
                </div>
              );
            })}
          </div>

        </div>
      )}

      {/* 2. PRICES & BUDGET VIEW (قائمة الأسعار) */}
      {activeSubTab === 'prices' && (
        <div className="space-y-4">
          
          {/* Header Card */}
          <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-5 shadow-lg border border-purple-100 dark:border-purple-900/60 space-y-3">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-lg font-bold text-slate-800 dark:text-white">
                  المصروفات والميزانية الدراسية
                </h3>
                <span className="text-xs text-purple-600 dark:text-purple-300 font-bold">
                  إجمالي المصروفات: {totalPriceSum} ج.م
                </span>
              </div>

              <button
                onClick={handleOpenAddPrice}
                className="w-11 h-11 rounded-full bg-gradient-to-tr from-purple-600 to-indigo-600 text-white flex items-center justify-center shadow-lg shadow-purple-600/30 active:scale-95 transition"
                title="إضافة بند جديد"
              >
                <Plus className="w-5 h-5" />
              </button>
            </div>

            {/* Search Input */}
            <div className="relative">
              <input
                type="text"
                value={priceSearch}
                onChange={(e) => setPriceSearch(e.target.value)}
                placeholder="ابحث في قائمة الأسعار والمصروفات..."
                className="w-full px-4 py-2 pr-10 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm focus:outline-none focus:ring-2 focus:ring-purple-600"
              />
              <Search className="w-4 h-4 text-slate-400 absolute right-3.5 top-3" />
            </div>
          </div>

          {/* Price Items List */}
          <div className="space-y-2.5">
            {filteredPrices.map((p) => (
              <div
                key={p.id}
                className="bg-white dark:bg-purple-950/80 rounded-3xl p-4 shadow-lg border border-purple-100 dark:border-purple-900/60 flex items-center justify-between hover:border-purple-300 transition"
              >
                <div>
                  <div className="flex items-center gap-2">
                    <h4 className="font-bold text-sm text-slate-800 dark:text-white">
                      {p.name}
                    </h4>
                    <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-purple-100 dark:bg-purple-900 text-purple-700 dark:text-purple-300">
                      {p.category}
                    </span>
                  </div>
                  <div className="text-xs text-slate-500 dark:text-purple-300/70 mt-1 flex items-center gap-2">
                    <span>الكمية: {p.quantity}</span>
                    <span>•</span>
                    <span>التاريخ: {p.date}</span>
                    {p.notes && <span>• {p.notes}</span>}
                  </div>
                </div>

                <div className="flex items-center gap-2 shrink-0">
                  <div className="text-left font-mono font-bold text-sm text-emerald-600 dark:text-emerald-400 bg-emerald-50 dark:bg-emerald-950/50 px-3 py-1.5 rounded-full">
                    {p.price * p.quantity} ج.م
                  </div>

                  <button
                    onClick={() => handleOpenEditPrice(p)}
                    className="w-8 h-8 rounded-full bg-slate-100 dark:bg-purple-900 text-slate-600 dark:text-purple-300 flex items-center justify-center hover:bg-slate-200"
                  >
                    <Edit3 className="w-3.5 h-3.5" />
                  </button>

                  <button
                    onClick={() => handleDeletePrice(p.id)}
                    className="w-8 h-8 rounded-full bg-rose-50 text-rose-600 flex items-center justify-center hover:bg-rose-100"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
            ))}
          </div>

        </div>
      )}

      {/* Add / Edit Price Modal */}
      {isPriceModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-in fade-in duration-200">
          <div className="bg-white dark:bg-purple-950 text-slate-900 dark:text-white w-full max-w-sm rounded-3xl p-6 shadow-2xl border border-purple-200 dark:border-purple-800 relative">
            
            <button
              onClick={() => setIsPriceModalOpen(false)}
              className="absolute top-4 left-4 w-8 h-8 rounded-full bg-slate-100 dark:bg-purple-900 flex items-center justify-center text-slate-500 dark:text-purple-300 hover:bg-slate-200"
            >
              <X className="w-4 h-4" />
            </button>

            <h3 className="text-lg font-bold mb-4 text-slate-900 dark:text-white">
              {editingPrice ? 'تعديل الصنف والسعر' : 'إضافة صنف جديد'}
            </h3>

            <form onSubmit={handleSavePrice} className="space-y-3.5">
              <div>
                <label className="block text-xs font-bold text-slate-600 dark:text-purple-300 mb-1 mr-1">
                  اسم الصنف
                </label>
                <input
                  type="text"
                  value={itemName}
                  onChange={(e) => setItemName(e.target.value)}
                  required
                  placeholder="مثال: كتاب الذكاء الاصطناعي"
                  className="w-full px-4 py-2.5 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm"
                />
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-600 dark:text-purple-300 mb-1 mr-1">
                  التصنيف
                </label>
                <select
                  value={itemCat}
                  onChange={(e) => setItemCat(e.target.value as any)}
                  className="w-full px-4 py-2.5 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm"
                >
                  <option value="كتب ومراجع">كتب ومراجع</option>
                  <option value="أدوات معملية">أدوات معملية</option>
                  <option value="اشتراكات ومواصلات">اشتراكات ومواصلات</option>
                  <option value="رسوم دراسية">رسوم دراسية</option>
                  <option value="أطعمة ومشروبات">أطعمة ومشروبات</option>
                  <option value="متفرقات">متفرقات</option>
                </select>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-slate-600 dark:text-purple-300 mb-1 mr-1">
                    السعر (ج.م)
                  </label>
                  <input
                    type="number"
                    min={0}
                    value={itemPrice}
                    onChange={(e) => setItemPrice(Number(e.target.value))}
                    required
                    className="w-full px-4 py-2.5 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm font-mono text-center"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-600 dark:text-purple-300 mb-1 mr-1">
                    الكمية
                  </label>
                  <input
                    type="number"
                    min={1}
                    value={itemQty}
                    onChange={(e) => setItemQty(Number(e.target.value))}
                    required
                    className="w-full px-4 py-2.5 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm font-mono text-center"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-600 dark:text-purple-300 mb-1 mr-1">
                  ملاحظات
                </label>
                <input
                  type="text"
                  value={itemNotes}
                  onChange={(e) => setItemNotes(e.target.value)}
                  placeholder="مكان الشراء أو تفاصيل أخرى..."
                  className="w-full px-4 py-2.5 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm"
                />
              </div>

              <button
                type="submit"
                className="w-full py-3.5 mt-2 rounded-full bg-gradient-to-r from-purple-700 to-indigo-700 text-white font-bold text-sm shadow-lg shadow-purple-600/30 active:scale-98 transition flex items-center justify-center gap-2"
              >
                <Check className="w-4 h-4" />
                <span>حفظ في قائمة الأسعار</span>
              </button>
            </form>

          </div>
        </div>
      )}

    </div>
  );
};
