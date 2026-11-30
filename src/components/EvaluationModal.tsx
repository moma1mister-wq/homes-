import React, { useState } from 'react';
import { Star, CheckCircle2, XCircle, X } from 'lucide-react';
import { EvaluationRecord } from '../types';

interface EvaluationModalProps {
  isOpen: boolean;
  type: 'study' | 'exercise';
  title: string;
  onClose: () => void;
  onSubmit: (record: Omit<EvaluationRecord, 'id' | 'date'>) => void;
}

export const EvaluationModal: React.FC<EvaluationModalProps> = ({
  isOpen,
  type,
  title,
  onClose,
  onSubmit
}) => {
  const [rating, setRating] = useState<number>(5);
  const [completed, setCompleted] = useState<boolean>(true);
  const [notes, setNotes] = useState<string>('');

  if (!isOpen) return null;

  const handleSubmit = () => {
    onSubmit({
      type,
      title,
      rating,
      notes: notes.trim(),
      completed
    });
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-in fade-in duration-200">
      <div className="bg-white dark:bg-purple-950 text-slate-900 dark:text-white w-full max-w-sm rounded-3xl p-6 shadow-2xl border border-purple-200 dark:border-purple-800 relative">
        
        {/* Close Button */}
        <button
          onClick={onClose}
          className="absolute top-4 left-4 w-8 h-8 rounded-full bg-slate-100 dark:bg-purple-900 flex items-center justify-center text-slate-500 dark:text-purple-300 hover:bg-slate-200"
        >
          <X className="w-4 h-4" />
        </button>

        {/* Title */}
        <div className="text-center mb-6">
          <span className="text-xs font-semibold px-3 py-1 rounded-full bg-purple-100 dark:bg-purple-900 text-purple-700 dark:text-purple-300">
            {type === 'study' ? 'تقييم جلسة المذاكرة' : 'تقييم التمرين'}
          </span>
          <h3 className="text-lg font-bold mt-2 text-slate-800 dark:text-white">
            {title}
          </h3>
        </div>

        {/* Star Rating 1 to 5 */}
        <div className="flex items-center justify-center gap-2 mb-6">
          {[1, 2, 3, 4, 5].map((star) => (
            <button
              key={star}
              type="button"
              onClick={() => setRating(star)}
              className="p-1 transition transform active:scale-125 focus:outline-none"
            >
              <Star
                className={`w-8 h-8 ${
                  star <= rating
                    ? 'fill-amber-400 text-amber-400'
                    : 'text-slate-300 dark:text-purple-800'
                }`}
              />
            </button>
          ))}
        </div>

        {/* Completion Status Toggle */}
        <div className="grid grid-cols-2 gap-3 mb-4">
          <button
            type="button"
            onClick={() => setCompleted(true)}
            className={`py-3 px-4 rounded-2xl flex items-center justify-center gap-2 font-bold text-sm transition ${
              completed
                ? 'bg-emerald-500 text-white shadow-md shadow-emerald-500/30'
                : 'bg-slate-100 dark:bg-purple-900 text-slate-600 dark:text-purple-300'
            }`}
          >
            <CheckCircle2 className="w-4 h-4" />
            <span>أنجزت</span>
          </button>

          <button
            type="button"
            onClick={() => setCompleted(false)}
            className={`py-3 px-4 rounded-2xl flex items-center justify-center gap-2 font-bold text-sm transition ${
              !completed
                ? 'bg-rose-500 text-white shadow-md shadow-rose-500/30'
                : 'bg-slate-100 dark:bg-purple-900 text-slate-600 dark:text-purple-300'
            }`}
          >
            <XCircle className="w-4 h-4" />
            <span>لم أنجز</span>
          </button>
        </div>

        {/* Optional Note */}
        <div className="mb-5">
          <textarea
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder="ملاحظات اختيارية..."
            rows={2}
            className="w-full px-4 py-2.5 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm focus:outline-none focus:ring-2 focus:ring-purple-500 text-slate-800 dark:text-white"
          />
        </div>

        {/* Submit */}
        <button
          onClick={handleSubmit}
          className="w-full py-3 rounded-full bg-gradient-to-r from-purple-600 to-indigo-600 text-white font-bold text-sm shadow-lg shadow-purple-600/30 active:scale-98 transition"
        >
          حفظ التقييم
        </button>

      </div>
    </div>
  );
};
