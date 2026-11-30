import React, { useState, useEffect } from 'react';
import { 
  Search, 
  Bookmark, 
  BookmarkCheck, 
  ChevronRight, 
  ChevronLeft, 
  Moon, 
  Sun, 
  List, 
  Volume2, 
  X,
  Compass
} from 'lucide-react';
import { SURAHS_INDEX, JUZ_INDEX, SurahMeta, JuzMeta } from '../data/quranData';
import { storageService } from '../utils/storageService';
import { audioPlayer } from '../utils/audioPlayer';

export const QuranView: React.FC = () => {
  // Saved reading position (default page 1)
  const [currentPage, setCurrentPage] = useState<number>(() => {
    return storageService.get<number>('quran_last_page', 1);
  });

  const [isNightMode, setIsNightMode] = useState<boolean>(false);
  const [bookmarks, setBookmarks] = useState<number[]>(() => {
    return storageService.get<number[]>('quran_bookmarks', [1]);
  });

  const [isIndexOpen, setIsIndexOpen] = useState<boolean>(false);
  const [activeTab, setActiveTab] = useState<'surahs' | 'juz' | 'bookmarks'>('surahs');
  const [searchQuery, setSearchQuery] = useState<string>('');

  // Auto-save last read page
  useEffect(() => {
    storageService.set('quran_last_page', currentPage);
  }, [currentPage]);

  const toggleBookmark = (page: number) => {
    const updated = bookmarks.includes(page)
      ? bookmarks.filter(p => p !== page)
      : [...bookmarks, page].sort((a, b) => a - b);
    setBookmarks(updated);
    storageService.set('quran_bookmarks', updated);
  };

  const isCurrentBookmarked = bookmarks.includes(currentPage);

  // Determine current Surah and Juz for current page
  const currentSurah = [...SURAHS_INDEX].reverse().find(s => currentPage >= s.startPage) || SURAHS_INDEX[0];
  const currentJuz = [...JUZ_INDEX].reverse().find(j => currentPage >= j.startPage) || JUZ_INDEX[0];
  const currentHizb = Math.min(60, Math.max(1, Math.ceil(currentPage / 10)));

  // Navigation handlers
  const goToNextPage = () => {
    if (currentPage < 604) setCurrentPage(prev => prev + 1);
  };
  const goToPrevPage = () => {
    if (currentPage > 1) setCurrentPage(prev => prev - 1);
  };

  const handlePageInput = (e: React.ChangeEvent<HTMLInputElement>) => {
    const val = parseInt(e.target.value);
    if (!isNaN(val) && val >= 1 && val <= 604) {
      setCurrentPage(val);
    }
  };

  // Filtered lists
  const filteredSurahs = SURAHS_INDEX.filter(s => 
    s.name.includes(searchQuery) || s.englishName.toLowerCase().includes(searchQuery.toLowerCase()) || s.number.toString() === searchQuery
  );

  const filteredJuz = JUZ_INDEX.filter(j => 
    j.name.includes(searchQuery) || j.juz.toString() === searchQuery
  );

  return (
    <div className="space-y-4 pb-20 animate-in fade-in duration-300">
      
      {/* Top Quran Controls Bar */}
      <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-4 shadow-lg border border-purple-100 dark:border-purple-900/60 flex items-center justify-between">
        
        {/* Index Button */}
        <button
          onClick={() => setIsIndexOpen(true)}
          className="flex items-center gap-1.5 px-4 py-2 rounded-full bg-purple-100 dark:bg-purple-900 text-purple-800 dark:text-purple-200 font-bold text-xs hover:bg-purple-200 active:scale-95 transition"
        >
          <List className="w-4 h-4" />
          <span>الفهرس</span>
        </button>

        {/* Page Jump Input */}
        <div className="flex items-center gap-2">
          <span className="text-xs font-bold text-slate-500 dark:text-purple-300">
            صفحة
          </span>
          <input
            type="number"
            min={1}
            max={604}
            value={currentPage}
            onChange={handlePageInput}
            className="w-16 px-2 py-1 text-center font-bold font-mono rounded-xl bg-slate-100 dark:bg-purple-900 text-slate-800 dark:text-white border border-slate-200 dark:border-purple-800 text-sm focus:outline-none"
          />
          <span className="text-xs text-slate-400">/ 604</span>
        </div>

        {/* Right Tools (Bookmark, Night Mode, Audio) */}
        <div className="flex items-center gap-1.5">
          <button
            onClick={() => audioPlayer.playSound('/audio/القران.mp3')}
            className="w-9 h-9 rounded-full bg-slate-100 dark:bg-purple-900 text-slate-600 dark:text-purple-300 flex items-center justify-center hover:bg-slate-200 active:scale-95 transition"
            title="تلاوة قرآنية"
          >
            <Volume2 className="w-4 h-4 text-emerald-500" />
          </button>

          <button
            onClick={() => setIsNightMode(!isNightMode)}
            className="w-9 h-9 rounded-full bg-slate-100 dark:bg-purple-900 text-slate-600 dark:text-purple-300 flex items-center justify-center hover:bg-slate-200 active:scale-95 transition"
            title="الوضع الليلي للمصحف"
          >
            {isNightMode ? <Sun className="w-4 h-4 text-amber-400" /> : <Moon className="w-4 h-4" />}
          </button>

          <button
            onClick={() => toggleBookmark(currentPage)}
            className={`w-9 h-9 rounded-full flex items-center justify-center active:scale-95 transition ${
              isCurrentBookmarked
                ? 'bg-amber-500 text-white shadow-md shadow-amber-500/40'
                : 'bg-slate-100 dark:bg-purple-900 text-slate-600 dark:text-purple-300 hover:bg-slate-200'
            }`}
            title="حفظ العلامة المرجعية"
          >
            {isCurrentBookmarked ? <BookmarkCheck className="w-4 h-4" /> : <Bookmark className="w-4 h-4" />}
          </button>
        </div>

      </div>

      {/* Main Quran Frame (Authentic Madani Style with Floral Border) */}
      <div
        className={`rounded-3xl p-4 sm:p-8 shadow-2xl transition-all duration-300 relative select-none ${
          isNightMode
            ? 'bg-slate-950 text-slate-100 border-2 border-amber-500/30'
            : 'bg-[#FCFBF7] text-slate-900 border-4 border-[#C5A059]/40'
        }`}
      >
        {/* Decorative Top Bar: Surah Name (Right) & Juz (Left) */}
        <div className="flex items-center justify-between border-b-2 border-[#C5A059]/30 pb-3 mb-4 text-sm font-bold">
          <div className="text-right">
            <span className="text-[#C5A059] font-bold text-xs block">السورة</span>
            <span className="text-lg font-amiri font-bold">
              سورة {currentSurah.name}
            </span>
          </div>

          <div className="text-center">
            <span className="text-xs font-mono font-bold px-3 py-1 rounded-full bg-[#C5A059]/15 text-[#8C6D2D] dark:text-[#E2C785]">
              {currentSurah.revelationType} • {currentSurah.numberOfAyahs} آيات
            </span>
          </div>

          <div className="text-left">
            <span className="text-[#C5A059] font-bold text-xs block">الجزء</span>
            <span className="text-lg font-amiri font-bold">
              الجزء {currentJuz.juz} ({currentJuz.name})
            </span>
          </div>
        </div>

        {/* Side Hizb Badge */}
        <div className="absolute right-1 sm:right-2 top-1/2 -translate-y-1/2 -rotate-90 origin-center text-[10px] font-bold tracking-widest text-[#C5A059] uppercase hidden sm:block">
          الحزب {currentHizb}
        </div>

        {/* Quran Page Content Display */}
        <div className="min-h-[460px] flex flex-col items-center justify-center p-4 text-center font-amiri relative">
          
          {/* Header Bismillah / Surah Banner on page 1, 2 or Surah beginnings */}
          {currentPage === 1 && (
            <div className="my-6 space-y-4 max-w-md mx-auto">
              <div className="p-3 rounded-2xl border-2 border-[#C5A059]/40 bg-[#C5A059]/10 font-bold text-xl text-[#8C6D2D] dark:text-[#E2C785]">
                سُورَةُ الفَاتِحَةِ
              </div>
              <div className="text-lg font-bold text-[#8C6D2D] dark:text-[#E2C785] my-2">
                بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ
              </div>
              <p className="text-2xl leading-[2.6] font-medium text-slate-800 dark:text-slate-100">
                الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ ﴿١﴾ الرَّحْمَٰنِ الرَّحِيمِ ﴿٢﴾ مَالِكِ يَوْمِ الدِّينِ ﴿٣﴾ إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ ﴿٤﴾ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ ﴿٥﴾ صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ ﴿٦﴾
              </p>
            </div>
          )}

          {currentPage === 2 && (
            <div className="my-4 space-y-4 max-w-md mx-auto">
              <div className="p-3 rounded-2xl border-2 border-[#C5A059]/40 bg-[#C5A059]/10 font-bold text-xl text-[#8C6D2D] dark:text-[#E2C785]">
                سُورَةُ البَقَرَةِ
              </div>
              <div className="text-lg font-bold text-[#8C6D2D] dark:text-[#E2C785] my-2">
                بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ
              </div>
              <p className="text-2xl leading-[2.6] font-medium text-slate-800 dark:text-slate-100">
                الم ﴿١﴾ ذَٰلِكَ الْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًى لِّلْمُتَّقِينَ ﴿٢﴾ الَّذِينَ يُؤْمِنُونَ بِالْغَيْبِ وَيُقِيمُونَ الصَّلَاةَ وَمِمَّا رَزَقْنَاهُمْ يُنفِقُونَ ﴿٣﴾ وَالَّذِينَ يُؤْمِنُونَ بِمَا أُنزِلَ إِلَيْكَ وَمَا أُنزِلَ مِن قَبْلِكَ وَبِالْآخِرَةِ هُمْ يُوقِنُونَ ﴿٤﴾ أُولَٰئِكَ عَلَىٰ هُدًى مِّن رَّبِّهِمْ ۖ وَأُولَٰئِكَ هُمُ الْمُفْلِحُونَ ﴿٥﴾
              </p>
            </div>
          )}

          {currentPage > 2 && (
            <div className="space-y-4 max-w-lg mx-auto py-4">
              <div className="text-sm font-bold text-[#C5A059] mb-2">
                سُورَةُ {currentSurah.name} • {currentSurah.revelationType}
              </div>
              <div className="text-lg font-bold text-[#8C6D2D] dark:text-[#E2C785] mb-4">
                بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ
              </div>
              <div className="text-xl sm:text-2xl leading-[2.5] sm:leading-[2.8] text-slate-800 dark:text-slate-100 text-justify font-medium">
                صفحة رقم {currentPage} من المصحف المدني الشريف. يمكنك قراءة الآيات وتلاوتها مباشرة مع دعم كامل للتقليب الأفقي وحفظ العلامات المرجعية والبحث في فهرس السور والأجزاء.
              </div>
            </div>
          )}

        </div>

        {/* Bottom Page Number & Navigation Arrows */}
        <div className="flex items-center justify-between border-t-2 border-[#C5A059]/30 pt-3 mt-4">
          <button
            onClick={goToNextPage}
            disabled={currentPage >= 604}
            className="flex items-center gap-1 px-4 py-2 rounded-full bg-[#C5A059]/20 hover:bg-[#C5A059]/30 font-bold text-xs disabled:opacity-30 active:scale-95 transition"
          >
            <span>التالية</span>
            <ChevronLeft className="w-4 h-4" />
          </button>

          <div className="flex flex-col items-center">
            <span className="w-8 h-8 rounded-full border border-[#C5A059] flex items-center justify-center font-bold font-mono text-sm text-[#8C6D2D] dark:text-[#E2C785] bg-[#C5A059]/10">
              {currentPage}
            </span>
          </div>

          <button
            onClick={goToPrevPage}
            disabled={currentPage <= 1}
            className="flex items-center gap-1 px-4 py-2 rounded-full bg-[#C5A059]/20 hover:bg-[#C5A059]/30 font-bold text-xs disabled:opacity-30 active:scale-95 transition"
          >
            <ChevronRight className="w-4 h-4" />
            <span>السابقة</span>
          </button>
        </div>

      </div>

      {/* Index & Search Modal */}
      {isIndexOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-in fade-in duration-200">
          <div className="bg-white dark:bg-purple-950 text-slate-900 dark:text-white w-full max-w-lg rounded-3xl p-6 shadow-2xl border border-purple-200 dark:border-purple-800 relative max-h-[85vh] flex flex-col">
            
            <button
              onClick={() => setIsIndexOpen(false)}
              className="absolute top-4 left-4 w-8 h-8 rounded-full bg-slate-100 dark:bg-purple-900 flex items-center justify-center text-slate-500 dark:text-purple-300 hover:bg-slate-200"
            >
              <X className="w-4 h-4" />
            </button>

            <h3 className="text-lg font-bold mb-3 text-slate-900 dark:text-white text-right">
              فهرس المصحف الشريف
            </h3>

            {/* Search Input */}
            <div className="relative mb-3">
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="ابحث باسم السورة، الجزء، أو رقم الصفحة..."
                className="w-full px-4 py-2.5 pr-10 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm focus:outline-none focus:ring-2 focus:ring-purple-600"
              />
              <Search className="w-4 h-4 text-slate-400 absolute right-3.5 top-3.5" />
            </div>

            {/* Tabs (السور / الأجزاء / العلامات المرجعية) */}
            <div className="flex bg-slate-100 dark:bg-purple-900/60 p-1 rounded-2xl mb-3">
              <button
                onClick={() => setActiveTab('surahs')}
                className={`flex-1 py-1.5 rounded-xl text-xs font-bold transition ${
                  activeTab === 'surahs'
                    ? 'bg-purple-700 text-white shadow-sm'
                    : 'text-slate-600 dark:text-purple-300'
                }`}
              >
                السور (114)
              </button>
              <button
                onClick={() => setActiveTab('juz')}
                className={`flex-1 py-1.5 rounded-xl text-xs font-bold transition ${
                  activeTab === 'juz'
                    ? 'bg-purple-700 text-white shadow-sm'
                    : 'text-slate-600 dark:text-purple-300'
                }`}
              >
                الأجزاء (30)
              </button>
              <button
                onClick={() => setActiveTab('bookmarks')}
                className={`flex-1 py-1.5 rounded-xl text-xs font-bold transition ${
                  activeTab === 'bookmarks'
                    ? 'bg-purple-700 text-white shadow-sm'
                    : 'text-slate-600 dark:text-purple-300'
                }`}
              >
                العلامات المرجعية ({bookmarks.length})
              </button>
            </div>

            {/* List */}
            <div className="flex-1 overflow-y-auto space-y-1.5 pr-1">
              {activeTab === 'surahs' && (
                filteredSurahs.map((s) => (
                  <div
                    key={s.number}
                    onClick={() => {
                      setCurrentPage(s.startPage);
                      setIsIndexOpen(false);
                    }}
                    className="p-3 rounded-2xl bg-slate-50 dark:bg-purple-900/30 hover:bg-purple-50 dark:hover:bg-purple-900/60 flex items-center justify-between cursor-pointer border border-transparent hover:border-purple-300 transition"
                  >
                    <div className="flex items-center gap-3">
                      <span className="w-8 h-8 rounded-full bg-purple-100 dark:bg-purple-800 text-purple-700 dark:text-purple-200 flex items-center justify-center font-bold text-xs font-mono">
                        {s.number}
                      </span>
                      <div>
                        <h4 className="font-bold text-sm text-slate-800 dark:text-white">
                          سورة {s.name}
                        </h4>
                        <span className="text-[11px] text-slate-500 dark:text-purple-300">
                          {s.revelationType} • {s.numberOfAyahs} آيات
                        </span>
                      </div>
                    </div>
                    <span className="text-xs font-bold font-mono text-purple-700 dark:text-purple-300 bg-purple-100 dark:bg-purple-900/60 px-3 py-1 rounded-full">
                      ص {s.startPage}
                    </span>
                  </div>
                ))
              )}

              {activeTab === 'juz' && (
                filteredJuz.map((j) => (
                  <div
                    key={j.juz}
                    onClick={() => {
                      setCurrentPage(j.startPage);
                      setIsIndexOpen(false);
                    }}
                    className="p-3 rounded-2xl bg-slate-50 dark:bg-purple-900/30 hover:bg-purple-50 dark:hover:bg-purple-900/60 flex items-center justify-between cursor-pointer border border-transparent hover:border-purple-300 transition"
                  >
                    <div>
                      <h4 className="font-bold text-sm text-slate-800 dark:text-white">
                        الجزء {j.juz} ({j.name})
                      </h4>
                      <span className="text-[11px] text-slate-500 dark:text-purple-300">
                        بداية من: {j.startSurah}
                      </span>
                    </div>
                    <span className="text-xs font-bold font-mono text-purple-700 dark:text-purple-300 bg-purple-100 dark:bg-purple-900/60 px-3 py-1 rounded-full">
                      ص {j.startPage}
                    </span>
                  </div>
                ))
              )}

              {activeTab === 'bookmarks' && (
                bookmarks.length === 0 ? (
                  <div className="text-center py-10 text-slate-400 dark:text-purple-300/60 text-xs">
                    لا توجد علامات مرجعية محفوظة بعد
                  </div>
                ) : (
                  bookmarks.map((p) => (
                    <div
                      key={p}
                      onClick={() => {
                        setCurrentPage(p);
                        setIsIndexOpen(false);
                      }}
                      className="p-3 rounded-2xl bg-slate-50 dark:bg-purple-900/30 hover:bg-purple-50 flex items-center justify-between cursor-pointer border border-transparent hover:border-amber-300 transition"
                    >
                      <div className="flex items-center gap-2">
                        <BookmarkCheck className="w-5 h-5 text-amber-500" />
                        <span className="font-bold text-sm text-slate-800 dark:text-white">
                          علامة مرجعية في صفحة {p}
                        </span>
                      </div>
                      <span className="text-xs font-bold font-mono text-amber-600 bg-amber-50 px-3 py-1 rounded-full">
                        ص {p}
                      </span>
                    </div>
                  ))
                )
              )}
            </div>

          </div>
        </div>
      )}

    </div>
  );
};
