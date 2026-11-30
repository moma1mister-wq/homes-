import React, { useState, useEffect } from 'react';
import { 
  Dumbbell, 
  Search, 
  Play, 
  Pause, 
  RotateCcw, 
  Flame, 
  Clock, 
  Activity, 
  CheckCircle2, 
  Volume2, 
  X,
  Plus
} from 'lucide-react';
import { EXERCISES_DATA, ExerciseItem } from '../data/exercisesData';
import { notificationService } from '../utils/notificationService';
import { audioPlayer } from '../utils/audioPlayer';

interface ExercisesViewProps {
  onTriggerEvaluation: (type: 'study' | 'exercise', title: string) => void;
}

export const ExercisesView: React.FC<ExercisesViewProps> = ({ onTriggerEvaluation }) => {
  const [exercises] = useState<ExerciseItem[]>(EXERCISES_DATA);
  const [selectedMuscle, setSelectedMuscle] = useState<string>('الكل');
  const [searchQuery, setSearchQuery] = useState<string>('');
  
  // Exercise Simulation Modal State
  const [activeExercise, setActiveExercise] = useState<ExerciseItem | null>(null);
  const [isSimulating, setIsSimulating] = useState<boolean>(true);
  const [repCount, setRepCount] = useState<number>(0);
  const [restTimer, setRestTimer] = useState<number>(30);
  const [isResting, setIsResting] = useState<boolean>(false);

  // Muscle groups list in Arabic
  const muscleGroups = [
    'الكل',
    'البطن والخصر',
    'الصدر',
    'الظهر',
    'الكتفين',
    'الذراعين (بايسبس وترايسبس)',
    'الأفخاذ وعضلات الأرجل',
    'السمانة والساقين',
    'الكارديو واللياقة'
  ];

  // Filter exercises
  const filteredExercises = exercises.filter(ex => {
    const matchesMuscle = selectedMuscle === 'الكل' || ex.bodyPartAr === selectedMuscle;
    const matchesQuery = ex.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
                         ex.targetAr.includes(searchQuery);
    return matchesMuscle && matchesQuery;
  });

  // Rest Timer countdown
  useEffect(() => {
    let interval: any = null;
    if (isResting && restTimer > 0) {
      interval = setInterval(() => {
        setRestTimer(prev => prev - 1);
      }, 1000);
    } else if (restTimer === 0 && isResting) {
      setIsResting(false);
      setRestTimer(30);
      audioPlayer.playSound('/audio/التمارين.mp3');
    }
    return () => clearInterval(interval);
  }, [isResting, restTimer]);

  const handleStartExercise = (ex: ExerciseItem) => {
    setActiveExercise(ex);
    setIsSimulating(true);
    setRepCount(0);
    setIsResting(false);
    setRestTimer(30);
  };

  const handleFinishExercise = () => {
    if (activeExercise) {
      notificationService.triggerAlarm(`تمرين ${activeExercise.name}`, 'exercises', '/audio/التمارين.mp3');
      onTriggerEvaluation('exercise', activeExercise.name);
    }
    setActiveExercise(null);
  };

  return (
    <div className="space-y-4 pb-20 animate-in fade-in duration-300">
      
      {/* Header & Daily Workout Card */}
      <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-5 shadow-lg border border-purple-100 dark:border-purple-900/60">
        <div className="flex items-center justify-between mb-4">
          <div className="flex items-center gap-3">
            <div className="w-12 h-12 rounded-full bg-emerald-500/15 border border-emerald-500/30 flex items-center justify-center text-emerald-600 dark:text-emerald-400">
              <Dumbbell className="w-6 h-6" />
            </div>
            <div>
              <span className="text-xs font-bold text-emerald-600 dark:text-emerald-400">
                مكتبة التمارين والمحاكاة الحركية
              </span>
              <h2 className="text-xl font-bold text-slate-800 dark:text-white">
                تمرين اليوم واللياقة البدنية
              </h2>
            </div>
          </div>

          <button
            onClick={() => notificationService.triggerAlarm('تمرين اليوم', 'exercises', '/audio/التمارين.mp3')}
            className="px-4 py-2 rounded-full bg-purple-100 dark:bg-purple-900 text-purple-800 dark:text-purple-200 font-bold text-xs flex items-center gap-1.5 active:scale-95 transition"
          >
            <Volume2 className="w-4 h-4 text-emerald-500" />
            <span>تنبيه التمرين</span>
          </button>
        </div>

        {/* Search Input */}
        <div className="relative mb-3">
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder="ابحث عن تمرين أو عضلة مستهدفة..."
            className="w-full px-4 py-2.5 pr-10 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm focus:outline-none focus:ring-2 focus:ring-purple-600"
          />
          <Search className="w-4 h-4 text-slate-400 absolute right-3.5 top-3.5" />
        </div>

        {/* Muscle Groups Filter */}
        <div className="flex gap-2 overflow-x-auto pb-1 scrollbar-none">
          {muscleGroups.map((m) => {
            const isSelected = selectedMuscle === m;
            return (
              <button
                key={m}
                onClick={() => setSelectedMuscle(m)}
                className={`px-3.5 py-1.5 rounded-full text-xs font-bold whitespace-nowrap transition active:scale-95 ${
                  isSelected
                    ? 'bg-purple-700 text-white shadow-md'
                    : 'bg-slate-100 dark:bg-purple-900/40 text-slate-700 dark:text-purple-200 hover:bg-slate-200'
                }`}
              >
                {m}
              </button>
            );
          })}
        </div>
      </div>

      {/* Exercises List (Showing Animated Movement Simulation) */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
        {filteredExercises.slice(0, 50).map((ex) => (
          <div
            key={ex.id}
            onClick={() => handleStartExercise(ex)}
            className="bg-white dark:bg-purple-950/80 rounded-3xl p-4 shadow-lg border border-purple-100 dark:border-purple-900/60 flex items-center gap-4 hover:border-purple-400 transition cursor-pointer group active:scale-98"
          >
            {/* Exercise GIF / Preview */}
            <div className="w-24 h-24 rounded-2xl bg-slate-100 dark:bg-purple-900/50 flex-shrink-0 overflow-hidden border border-slate-200 dark:border-purple-800 flex items-center justify-center relative">
              <img
                src={ex.image}
                alt={ex.name}
                loading="lazy"
                onError={(e) => {
                  (e.target as HTMLImageElement).src = '/icon.svg';
                }}
                className="w-full h-full object-contain"
              />
              <span className="absolute bottom-1 right-1 text-[9px] font-bold px-1.5 py-0.5 rounded-full bg-black/60 text-white backdrop-blur-sm">
                GIF
              </span>
            </div>

            {/* Exercise Details */}
            <div className="flex-1 min-w-0 space-y-1">
              <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-emerald-100 dark:bg-emerald-950/50 text-emerald-700 dark:text-emerald-300">
                {ex.bodyPartAr}
              </span>
              <h4 className="font-bold text-sm text-slate-800 dark:text-white truncate">
                {ex.name}
              </h4>
              <p className="text-xs text-slate-500 dark:text-purple-300/70">
                العضلة: {ex.targetAr}
              </p>
              <div className="text-[11px] text-purple-600 dark:text-purple-300 font-medium">
                الأداة: {ex.equipment}
              </div>
            </div>

            {/* Start Button */}
            <button
              onClick={(e) => {
                e.stopPropagation();
                handleStartExercise(ex);
              }}
              className="w-10 h-10 rounded-full bg-purple-100 dark:bg-purple-900 text-purple-700 dark:text-purple-300 group-hover:bg-purple-700 group-hover:text-white flex items-center justify-center transition flex-shrink-0"
            >
              <Play className="w-4 h-4 ml-0.5" />
            </button>
          </div>
        ))}
      </div>

      {/* Movement Simulation Modal (محاكاة حركية للـ GIF والعدّاد) */}
      {activeExercise && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm animate-in fade-in duration-200">
          <div className="bg-white dark:bg-purple-950 text-slate-900 dark:text-white w-full max-w-md rounded-3xl p-6 shadow-2xl border border-purple-200 dark:border-purple-800 relative max-h-[92vh] overflow-y-auto">
            
            <button
              onClick={() => setActiveExercise(null)}
              className="absolute top-4 left-4 w-8 h-8 rounded-full bg-slate-100 dark:bg-purple-900 flex items-center justify-center text-slate-500 dark:text-purple-300 hover:bg-slate-200"
            >
              <X className="w-4 h-4" />
            </button>

            <div className="text-center mb-4">
              <span className="text-xs font-bold px-3 py-1 rounded-full bg-emerald-100 text-emerald-800 dark:bg-emerald-900/60 dark:text-emerald-300">
                {activeExercise.bodyPartAr} • {activeExercise.targetAr}
              </span>
              <h3 className="text-lg font-bold mt-2 text-slate-900 dark:text-white">
                {activeExercise.name}
              </h3>
            </div>

            {/* Animated GIF Player / Simulation */}
            <div className="w-full aspect-square rounded-3xl bg-slate-50 dark:bg-purple-900/40 border border-slate-200 dark:border-purple-800 overflow-hidden flex items-center justify-center mb-4 relative shadow-inner">
              <img
                src={activeExercise.gif}
                alt={activeExercise.name}
                onError={(e) => {
                  (e.target as HTMLImageElement).src = activeExercise.image;
                }}
                className="w-full h-full object-contain"
              />
              <div className="absolute top-3 right-3 px-2.5 py-1 rounded-full bg-emerald-500 text-white font-bold text-[10px] shadow-sm flex items-center gap-1">
                <Activity className="w-3 h-3" />
                <span>محاكاة حركية مستمرة</span>
              </div>
            </div>

            {/* Rep Counter & Rest Interval Timer */}
            <div className="grid grid-cols-2 gap-3 mb-5">
              
              {/* Rep Counter */}
              <div className="p-3.5 rounded-2xl bg-slate-50 dark:bg-purple-900/30 border border-slate-200 dark:border-purple-800 text-center">
                <span className="text-xs font-bold text-slate-500 dark:text-purple-300 block mb-1">
                  عدّاد التكرار
                </span>
                <div className="text-3xl font-black font-mono text-purple-700 dark:text-purple-300">
                  {repCount}
                </div>
                <button
                  onClick={() => setRepCount(prev => prev + 1)}
                  className="mt-2 w-full py-1.5 rounded-xl bg-purple-700 text-white font-bold text-xs shadow-md active:scale-95 transition"
                >
                  + عدة جديدة
                </button>
              </div>

              {/* Rest Timer */}
              <div className="p-3.5 rounded-2xl bg-slate-50 dark:bg-purple-900/30 border border-slate-200 dark:border-purple-800 text-center">
                <span className="text-xs font-bold text-slate-500 dark:text-purple-300 block mb-1">
                  مؤقت الراحة
                </span>
                <div className="text-3xl font-black font-mono text-emerald-600 dark:text-emerald-400">
                  {restTimer} ث
                </div>
                <button
                  onClick={() => setIsResting(!isResting)}
                  className={`mt-2 w-full py-1.5 rounded-xl font-bold text-xs shadow-md active:scale-95 transition ${
                    isResting ? 'bg-amber-500 text-white' : 'bg-emerald-600 text-white'
                  }`}
                >
                  {isResting ? 'إيقاف الراحة' : 'بدء راحة (30 ث)'}
                </button>
              </div>

            </div>

            {/* Step-by-Step Instructions */}
            {activeExercise.steps.length > 0 && (
              <div className="mb-5 space-y-2">
                <h4 className="text-xs font-bold text-slate-700 dark:text-purple-300">
                  خطوات أداء التمرين:
                </h4>
                <div className="space-y-1.5 text-xs text-slate-600 dark:text-purple-200 max-h-32 overflow-y-auto pr-1">
                  {activeExercise.steps.map((st, idx) => (
                    <div key={idx} className="flex gap-2 items-start">
                      <span className="w-4 h-4 rounded-full bg-purple-100 dark:bg-purple-900 text-purple-700 dark:text-purple-300 font-bold text-[10px] flex items-center justify-center flex-shrink-0 mt-0.5">
                        {idx + 1}
                      </span>
                      <p className="leading-relaxed">{st}</p>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* Finish & Evaluate Button */}
            <button
              onClick={handleFinishExercise}
              className="w-full py-3.5 rounded-full bg-gradient-to-r from-emerald-600 to-teal-600 text-white font-bold text-sm shadow-lg shadow-emerald-600/30 active:scale-98 transition flex items-center justify-center gap-2"
            >
              <CheckCircle2 className="w-4 h-4" />
              <span>إتمام التمرين والانتقال للتقييم</span>
            </button>

          </div>
        </div>
      )}

    </div>
  );
};
