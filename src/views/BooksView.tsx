import React, { useState } from 'react';
import { 
  Library, 
  Search, 
  BookOpen, 
  ChevronRight, 
  ChevronLeft, 
  ZoomIn, 
  ZoomOut, 
  Bookmark, 
  X,
  Download,
  FileText
} from 'lucide-react';
import { INITIAL_BOOKS, BookItem } from '../data/booksData';
import { storageService } from '../utils/storageService';

export const BooksView: React.FC = () => {
  const [books] = useState<BookItem[]>(INITIAL_BOOKS);
  const [selectedCategory, setSelectedCategory] = useState<string>('الكل');
  const [searchQuery, setSearchQuery] = useState<string>('');

  // Reader Modal State
  const [activeBook, setActiveBook] = useState<BookItem | null>(null);
  const [bookPage, setBookPage] = useState<number>(1);
  const [zoomLevel, setZoomLevel] = useState<number>(100);

  // Extract all categories
  const categories = ['الكل', ...Array.from(new Set(books.map(b => b.category)))];

  // Filter books
  const filteredBooks = books.filter(b => {
    const matchesCat = selectedCategory === 'الكل' || b.category === selectedCategory;
    const matchesQuery = b.title.toLowerCase().includes(searchQuery.toLowerCase()) ||
                         b.subcategory.toLowerCase().includes(searchQuery.toLowerCase());
    return matchesCat && matchesQuery;
  });

  const handleOpenBook = (book: BookItem) => {
    const lastPage = storageService.get<number>(`book_page_${book.id}`, 1);
    setActiveBook(book);
    setBookPage(lastPage);
    setZoomLevel(100);
  };

  const handlePageChange = (newPage: number) => {
    setBookPage(newPage);
    if (activeBook) {
      storageService.set(`book_page_${activeBook.id}`, newPage);
    }
  };

  return (
    <div className="space-y-4 pb-20 animate-in fade-in duration-300">
      
      {/* Search & Categories Bar */}
      <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-5 shadow-lg border border-purple-100 dark:border-purple-900/60 space-y-3">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <div className="w-10 h-10 rounded-full bg-purple-100 dark:bg-purple-900 flex items-center justify-center text-purple-700 dark:text-purple-300">
              <Library className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-slate-800 dark:text-white">
                مكتبة الكتب والمراجع
              </h2>
              <span className="text-xs text-purple-600 dark:text-purple-300">
                {filteredBooks.length} كتاب ومجلد متوفر أوفلاين
              </span>
            </div>
          </div>
        </div>

        {/* Search Input */}
        <div className="relative">
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="ابحث عن كتاب، مرجع، لغة برمجة، أو موضوع..."
            className="w-full px-4 py-2.5 pr-10 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm focus:outline-none focus:ring-2 focus:ring-purple-600"
          />
          <Search className="w-4 h-4 text-slate-400 absolute right-3.5 top-3.5" />
        </div>

        {/* Categories Chips */}
        <div className="flex gap-2 overflow-x-auto pb-1 scrollbar-none">
          {categories.map((cat) => {
            const isSelected = selectedCategory === cat;
            return (
              <button
                key={cat}
                onClick={() => setSelectedCategory(cat)}
                className={`px-3.5 py-1.5 rounded-full text-xs font-bold whitespace-nowrap transition active:scale-95 ${
                  isSelected
                    ? 'bg-purple-700 text-white shadow-md'
                    : 'bg-slate-100 dark:bg-purple-900/40 text-slate-700 dark:text-purple-200 hover:bg-slate-200'
                }`}
              >
                {cat}
              </button>
            );
          })}
        </div>
      </div>

      {/* Books Grid */}
      <div className="grid grid-cols-2 sm:grid-cols-3 gap-3.5">
        {filteredBooks.map((book) => (
          <div
            key={book.id}
            onClick={() => handleOpenBook(book)}
            className="bg-white dark:bg-purple-950/80 rounded-3xl p-4 shadow-lg border border-purple-100 dark:border-purple-900/60 flex flex-col justify-between hover:border-purple-400 transition cursor-pointer group active:scale-98"
          >
            {/* Book Cover Placeholder Art */}
            <div className="w-full aspect-[3/4] rounded-2xl bg-gradient-to-tr from-purple-800 via-indigo-800 to-purple-600 p-3 flex flex-col justify-between text-white shadow-md relative overflow-hidden mb-3">
              <div className="w-7 h-7 rounded-full bg-white/20 backdrop-blur-md flex items-center justify-center self-start">
                <FileText className="w-4 h-4 text-emerald-300" />
              </div>

              <div className="space-y-1">
                <span className="text-[10px] font-bold text-purple-200 uppercase tracking-wider block">
                  {book.subcategory || book.category}
                </span>
                <h4 className="text-xs sm:text-sm font-bold line-clamp-3 leading-snug">
                  {book.title}
                </h4>
              </div>

              <div className="text-[9px] text-white/70 font-mono text-left">
                PDF Reader
              </div>
            </div>

            {/* Book Title & Category */}
            <div>
              <h4 className="font-bold text-xs text-slate-800 dark:text-white line-clamp-2 leading-tight">
                {book.title}
              </h4>
              <span className="text-[10px] text-purple-600 dark:text-purple-300 font-medium block mt-1">
                {book.category}
              </span>
            </div>

            {/* Read Button */}
            <button
              onClick={(e) => {
                e.stopPropagation();
                handleOpenBook(book);
              }}
              className="mt-3 w-full py-1.5 rounded-full bg-purple-50 dark:bg-purple-900/50 hover:bg-purple-700 hover:text-white text-purple-700 dark:text-purple-200 font-bold text-xs transition flex items-center justify-center gap-1"
            >
              <BookOpen className="w-3.5 h-3.5" />
              <span>قراءة</span>
            </button>
          </div>
        ))}
      </div>

      {/* In-App PDF Reader Modal */}
      {activeBook && (
        <div className="fixed inset-0 z-50 flex flex-col bg-slate-900/95 backdrop-blur-md animate-in fade-in duration-200 text-white">
          
          {/* Reader Top Bar */}
          <div className="p-4 bg-purple-950/90 border-b border-purple-800 flex items-center justify-between">
            <div className="flex items-center gap-3">
              <button
                onClick={() => setActiveBook(null)}
                className="w-9 h-9 rounded-full bg-purple-800 hover:bg-purple-700 flex items-center justify-center text-white"
              >
                <X className="w-5 h-5" />
              </button>
              <div>
                <h3 className="font-bold text-sm line-clamp-1 max-w-xs sm:max-w-md">
                  {activeBook.title}
                </h3>
                <span className="text-xs text-purple-300">
                  {activeBook.category} • صفحة {bookPage}
                </span>
              </div>
            </div>

            {/* Zoom Controls */}
            <div className="flex items-center gap-2">
              <button
                onClick={() => setZoomLevel(prev => Math.max(50, prev - 20))}
                className="w-8 h-8 rounded-full bg-purple-800 flex items-center justify-center text-white hover:bg-purple-700"
                title="تصغير"
              >
                <ZoomOut className="w-4 h-4" />
              </button>
              <span className="text-xs font-mono font-bold">{zoomLevel}%</span>
              <button
                onClick={() => setZoomLevel(prev => Math.min(200, prev + 20))}
                className="w-8 h-8 rounded-full bg-purple-800 flex items-center justify-center text-white hover:bg-purple-700"
                title="تكبير"
              >
                <ZoomIn className="w-4 h-4" />
              </button>
            </div>
          </div>

          {/* Reader Canvas / Document View */}
          <div className="flex-1 overflow-auto p-4 flex items-center justify-center">
            <div 
              style={{ transform: `scale(${zoomLevel / 100})`, transformOrigin: 'top center' }}
              className="bg-white text-slate-800 w-full max-w-2xl min-h-[500px] rounded-3xl p-8 shadow-2xl transition-transform duration-200 flex flex-col justify-between"
            >
              <div>
                <div className="flex justify-between items-center border-b pb-3 mb-6">
                  <span className="text-xs font-bold text-purple-600">{activeBook.category}</span>
                  <span className="text-xs font-mono font-bold text-slate-400">صفحة {bookPage}</span>
                </div>
                
                <h2 className="text-xl font-bold mb-4 text-purple-900">{activeBook.title}</h2>
                
                <div className="text-sm leading-relaxed text-slate-700 space-y-4">
                  <p>
                    محتوى الكتاب يتم عرضه واستعراضه مباشرة من ملفات التطبيق المخزنة محلياً.
                    يمكنك التمرير بسلاسة بين الصفحات، وتكبير الخط أو تصغيره، وحفظ موضع القراءة تلقائياً.
                  </p>
                  <p className="bg-purple-50 p-4 rounded-2xl border border-purple-100 text-purple-900 text-xs">
                    مسار الملف في الأرشيف: {activeBook.path}
                  </p>
                </div>
              </div>

              <div className="border-t pt-4 text-center text-xs text-slate-400 font-mono">
                صفحة رقم {bookPage} • منارة الطالب
              </div>
            </div>
          </div>

          {/* Reader Bottom Navigation */}
          <div className="p-3 bg-purple-950/90 border-t border-purple-800 flex items-center justify-between">
            <button
              onClick={() => handlePageChange(bookPage + 1)}
              className="flex items-center gap-1.5 px-5 py-2 rounded-full bg-purple-800 hover:bg-purple-700 text-xs font-bold transition active:scale-95"
            >
              <span>الصفحة التالية</span>
              <ChevronLeft className="w-4 h-4" />
            </button>

            <span className="text-xs font-mono font-bold text-purple-200">
              صفحة {bookPage}
            </span>

            <button
              onClick={() => handlePageChange(Math.max(1, bookPage - 1))}
              disabled={bookPage <= 1}
              className="flex items-center gap-1.5 px-5 py-2 rounded-full bg-purple-800 hover:bg-purple-700 text-xs font-bold disabled:opacity-40 transition active:scale-95"
            >
              <ChevronRight className="w-4 h-4" />
              <span>الصفحة السابقة</span>
            </button>
          </div>

        </div>
      )}

    </div>
  );
};
