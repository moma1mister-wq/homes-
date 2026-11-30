import React, { useState } from 'react';
import { 
  Plus, 
  Trash2, 
  Edit3, 
  Clock, 
  MapPin, 
  Repeat, 
  Bell, 
  Check, 
  X,
  Volume2
} from 'lucide-react';
import { ScheduleItem } from '../data/scheduleData';
import { notificationService } from '../utils/notificationService';
import { audioPlayer } from '../utils/audioPlayer';

interface ScheduleViewProps {
  schedule: ScheduleItem[];
  userSection: 1 | 2;
  onUpdateSchedule: (newSchedule: ScheduleItem[]) => void;
}

export const ScheduleView: React.FC<ScheduleViewProps> = ({
  schedule,
  userSection,
  onUpdateSchedule
}) => {
  const days: ScheduleItem['day'][] = [
    'السبت',
    'الأحد',
    'الاثنين',
    'الثلاثاء',
    'الأربعاء',
    'الخميس',
    'الجمعة'
  ];

  const [selectedDay, setSelectedDay] = useState<ScheduleItem['day']>('السبت');
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingItem, setEditingItem] = useState<ScheduleItem | null>(null);

  // Form Fields (12-hour format with ص/م)
  const [title, setTitle] = useState('');
  const [startTime, setStartTime] = useState('08:00 ص');
  const [endTime, setEndTime] = useState('10:00 ص');
  const [location, setLocation] = useState('مدرج 1');
  const [itemType, setItemType] = useState<ScheduleItem['type']>('محاضرة');
  const [frequency, setFrequency] = useState<ScheduleItem['frequency']>('أسبوعي');
  const [customSound, setCustomSound] = useState('/audio/المذاكره.mp3');

  // Filter items for selected day and section
  const currentItems = schedule.filter(item => {
    if (item.day !== selectedDay) return false;
    if (item.section && item.section !== userSection) return false;
    return true;
  });

  const handleOpenAdd = () => {
    setEditingItem(null);
    setTitle('');
    setStartTime('08:00 ص');
    setEndTime('10:00 ص');
    setLocation('مدرج 1');
    setItemType('مذاكرة');
    setFrequency('أسبوعي');
    setCustomSound('/audio/المذاكره.mp3');
    setIsModalOpen(true);
  };

  const handleOpenEdit = (item: ScheduleItem) => {
    setEditingItem(item);
    setTitle(item.title);
    setStartTime(item.startTime);
    setEndTime(item.endTime);
    setLocation(item.location);
    setItemType(item.type);
    setFrequency(item.frequency);
    setCustomSound(item.customSound || '/audio/المذاكره.mp3');
    setIsModalOpen(true);
  };

  const handleDelete = (id: string) => {
    onUpdateSchedule(schedule.filter(item => item.id !== id));
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;

    if (editingItem) {
      const updated = schedule.map(item => {
        if (item.id === editingItem.id) {
          return {
            ...item,
            title: title.trim(),
            startTime,
            endTime,
            location,
            type: itemType,
            frequency,
            customSound
          };
        }
        return item;
      });
      onUpdateSchedule(updated);
    } else {
      const newItem: ScheduleItem = {
        id: `custom_${Date.now()}`,
        day: selectedDay,
        title: title.trim(),
        startTime,
        endTime,
        location,
        type: itemType,
        frequency,
        customSound
      };
      onUpdateSchedule([...schedule, newItem]);
    }

    setIsModalOpen(false);
  };

  const triggerTestSound = (item: ScheduleItem) => {
    const sound = item.customSound || '/audio/المذاكره.mp3';
    notificationService.triggerAlarm(item.title, 'schedule', sound);
  };

  return (
    <div className="space-y-5 pb-20 animate-in fade-in duration-300">
      
      {/* Header Info */}
      <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-5 shadow-lg border border-purple-100 dark:border-purple-900/60 flex items-center justify-between">
        <div>
          <span className="text-xs font-bold text-emerald-600 dark:text-emerald-400">
            الجدول الدراسي • Level-2
          </span>
          <h2 className="text-xl font-bold text-slate-800 dark:text-white">
            جامعة الأزهر - ذكاء اصطناعي
          </h2>
          <p className="text-xs text-purple-700 dark:text-purple-300 font-medium mt-0.5">
            عرض جدول سكشن {userSection} فقط
          </p>
        </div>

        {/* Add Task Button */}
        <button
          onClick={handleOpenAdd}
          className="w-12 h-12 rounded-full bg-gradient-to-tr from-purple-600 to-indigo-600 text-white flex items-center justify-center shadow-lg shadow-purple-600/30 hover:opacity-95 active:scale-95 transition"
          title="إضافة مادة أو مذاكرة"
        >
          <Plus className="w-6 h-6" />
        </button>
      </div>

      {/* Days Tabs (Saturday to Friday) */}
      <div className="flex gap-2 overflow-x-auto pb-2 scrollbar-none">
        {days.map((day) => {
          const isSelected = selectedDay === day;
          return (
            <button
              key={day}
              onClick={() => setSelectedDay(day)}
              className={`px-4 py-2.5 rounded-full text-xs font-bold whitespace-nowrap transition-all duration-200 active:scale-95 ${
                isSelected
                  ? 'bg-purple-700 text-white shadow-md shadow-purple-700/40 scale-105'
                  : 'bg-white dark:bg-purple-900/40 text-slate-700 dark:text-purple-200 border border-slate-200/60 dark:border-purple-800/40'
              }`}
            >
              {day}
            </button>
          );
        })}
      </div>

      {/* Classes List */}
      <div className="space-y-3">
        {currentItems.length === 0 ? (
          <div className="bg-white dark:bg-purple-950/80 rounded-3xl p-10 text-center border border-purple-100 dark:border-purple-900/40">
            <Clock className="w-10 h-10 text-slate-300 dark:text-purple-700 mx-auto mb-2" />
            <p className="text-sm font-bold text-slate-500 dark:text-purple-300/70">
              لا توجد حصص أو مهام مذاكرة مسجلة يوم {selectedDay}
            </p>
            <button
              onClick={handleOpenAdd}
              className="mt-4 px-6 py-2.5 rounded-full bg-purple-700 text-white font-bold text-xs shadow-md"
            >
              إضافة مادة الآن
            </button>
          </div>
        ) : (
          currentItems.map((item) => (
            <div
              key={item.id}
              className="bg-white dark:bg-purple-950/80 rounded-3xl p-5 shadow-lg border border-purple-100 dark:border-purple-900/60 flex items-center justify-between transition hover:border-purple-300"
            >
              <div className="space-y-1 pr-1">
                <div className="flex items-center gap-2">
                  <h4 className="font-bold text-base text-slate-800 dark:text-white">
                    {item.title}
                  </h4>
                  {item.section && (
                    <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-purple-100 dark:bg-purple-900 text-purple-700 dark:text-purple-300">
                      سكشن {item.section}
                    </span>
                  )}
                </div>

                <div className="flex items-center gap-3 text-xs text-slate-500 dark:text-purple-300/70">
                  <span className="flex items-center gap-1 font-mono font-semibold text-purple-700 dark:text-purple-300">
                    <Clock className="w-3.5 h-3.5" />
                    {item.startTime} - {item.endTime}
                  </span>
                  <span>•</span>
                  <span className="flex items-center gap-1">
                    <MapPin className="w-3.5 h-3.5" />
                    {item.location}
                  </span>
                  <span>•</span>
                  <span className="flex items-center gap-1 text-emerald-600 dark:text-emerald-400 font-medium">
                    <Repeat className="w-3.5 h-3.5" />
                    {item.frequency}
                  </span>
                </div>
              </div>

              {/* Action Buttons */}
              <div className="flex items-center gap-1.5 shrink-0">
                <button
                  onClick={() => triggerTestSound(item)}
                  className="w-9 h-9 rounded-full bg-purple-50 dark:bg-purple-900/50 text-purple-600 dark:text-purple-300 flex items-center justify-center hover:bg-purple-100 active:scale-95 transition"
                  title="تجربة التنبيه"
                >
                  <Volume2 className="w-4 h-4" />
                </button>
                <button
                  onClick={() => handleOpenEdit(item)}
                  className="w-9 h-9 rounded-full bg-slate-50 dark:bg-purple-900/50 text-slate-600 dark:text-purple-300 flex items-center justify-center hover:bg-slate-100 active:scale-95 transition"
                  title="تعديل"
                >
                  <Edit3 className="w-4 h-4" />
                </button>
                <button
                  onClick={() => handleDelete(item.id)}
                  className="w-9 h-9 rounded-full bg-rose-50 dark:bg-rose-950/40 text-rose-600 flex items-center justify-center hover:bg-rose-100 active:scale-95 transition"
                  title="حذف"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>
          ))
        )}
      </div>

      {/* Add / Edit Modal */}
      {isModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-in fade-in duration-200">
          <div className="bg-white dark:bg-purple-950 text-slate-900 dark:text-white w-full max-w-md rounded-3xl p-6 shadow-2xl border border-purple-200 dark:border-purple-800 relative max-h-[90vh] overflow-y-auto">
            
            <button
              onClick={() => setIsModalOpen(false)}
              className="absolute top-4 left-4 w-8 h-8 rounded-full bg-slate-100 dark:bg-purple-900 flex items-center justify-center text-slate-500 dark:text-purple-300 hover:bg-slate-200"
            >
              <X className="w-4 h-4" />
            </button>

            <h3 className="text-lg font-bold mb-4 text-slate-900 dark:text-white">
              {editingItem ? 'تعديل المهمة / المادة' : 'إضافة مادة أو مهمة مذاكرة'}
            </h3>

            <form onSubmit={handleSave} className="space-y-4">
              <div>
                <label className="block text-xs font-bold text-slate-600 dark:text-purple-300 mb-1.5 mr-1">
                  اسم المادة / المهمة
                </label>
                <input
                  type="text"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  required
                  placeholder="مثال: Algorithm Analysis"
                  className="w-full px-4 py-2.5 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm focus:outline-none focus:ring-2 focus:ring-purple-600"
                />
              </div>

              {/* Time Pickers (12-hour format) */}
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-slate-600 dark:text-purple-300 mb-1.5 mr-1">
                    وقت البدء
                  </label>
                  <input
                    type="text"
                    value={startTime}
                    onChange={(e) => setStartTime(e.target.value)}
                    placeholder="08:00 ص"
                    className="w-full px-4 py-2.5 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm font-mono text-center"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-600 dark:text-purple-300 mb-1.5 mr-1">
                    وقت الانتهاء
                  </label>
                  <input
                    type="text"
                    value={endTime}
                    onChange={(e) => setEndTime(e.target.value)}
                    placeholder="10:00 ص"
                    className="w-full px-4 py-2.5 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm font-mono text-center"
                  />
                </div>
              </div>

              {/* Location & Type */}
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-slate-600 dark:text-purple-300 mb-1.5 mr-1">
                    المكان / القاعة
                  </label>
                  <input
                    type="text"
                    value={location}
                    onChange={(e) => setLocation(e.target.value)}
                    placeholder="مدرج 1 / معمل 1"
                    className="w-full px-4 py-2.5 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-600 dark:text-purple-300 mb-1.5 mr-1">
                    النوع
                  </label>
                  <select
                    value={itemType}
                    onChange={(e) => setItemType(e.target.value as any)}
                    className="w-full px-4 py-2.5 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm"
                  >
                    <option value="محاضرة">محاضرة</option>
                    <option value="سكشن">سكشن</option>
                    <option value="مذاكرة">مذاكرة</option>
                    <option value="أونلاين">أونلاين</option>
                  </select>
                </div>
              </div>

              {/* Recurrence Selector */}
              <div>
                <label className="block text-xs font-bold text-slate-600 dark:text-purple-300 mb-1.5 mr-1">
                  التكرار
                </label>
                <div className="grid grid-cols-3 gap-2">
                  {(['مرة واحدة', 'يومي', 'أسبوعي'] as const).map((freq) => (
                    <button
                      key={freq}
                      type="button"
                      onClick={() => setFrequency(freq)}
                      className={`py-2 rounded-xl text-xs font-bold border transition ${
                        frequency === freq
                          ? 'bg-purple-700 text-white border-purple-700'
                          : 'bg-slate-50 dark:bg-purple-900/40 text-slate-700 dark:text-purple-300 border-slate-200 dark:border-purple-800'
                      }`}
                    >
                      {freq}
                    </button>
                  ))}
                </div>
              </div>

              {/* Custom Sound Selector */}
              <div>
                <label className="block text-xs font-bold text-slate-600 dark:text-purple-300 mb-1.5 mr-1">
                  نغمة التنبيه المخصصة (لها أولوية)
                </label>
                <select
                  value={customSound}
                  onChange={(e) => setCustomSound(e.target.value)}
                  className="w-full px-4 py-2.5 rounded-2xl bg-slate-50 dark:bg-purple-900/50 border border-slate-200 dark:border-purple-800 text-sm"
                >
                  <option value="/audio/المذاكره.mp3">نغمة المذاكرة (افتراضي)</option>
                  <option value="/audio/الاذكار.mp3">نغمة الأذكار</option>
                  <option value="/audio/التمارين.mp3">نغمة التمارين</option>
                  <option value="/audio/القران.mp3">نغمة القرآن</option>
                  <option value="/audio/القراءه.m4a">نغمة القراءة</option>
                </select>
              </div>

              {/* Submit Button */}
              <button
                type="submit"
                className="w-full py-3.5 mt-2 rounded-full bg-gradient-to-r from-purple-700 to-indigo-700 text-white font-bold text-sm shadow-lg shadow-purple-600/30 hover:opacity-95 active:scale-98 transition flex items-center justify-center gap-2"
              >
                <Check className="w-4 h-4" />
                <span>حفظ في الجدول والتنبيهات</span>
              </button>
            </form>

          </div>
        </div>
      )}

    </div>
  );
};
