import React from 'react';
import { Announcement } from '../../types';
import { formatDateTime } from '../../utils/formatters';
import { Megaphone, GraduationCap, Eye } from 'lucide-react';

interface AnnouncementCardProps {
  announcement: Announcement;
  onOpen?: (announcement: Announcement) => void;
}

export const AnnouncementCard: React.FC<AnnouncementCardProps> = ({ announcement, onOpen }) => {
  return (
    <div
      onClick={() => onOpen && onOpen(announcement)}
      className="bg-white rounded-xl border border-slate-200 p-6 shadow-sm hover:border-indigo-300 hover:shadow-md transition-all cursor-pointer group"
    >
      <div className="flex items-start gap-4">
        <div className="w-10 h-10 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center shrink-0 shadow-2xs group-hover:bg-amber-100 transition-colors">
          <Megaphone className="w-5 h-5" />
        </div>
        <div className="flex-1 min-w-0">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <h3 className="text-base font-bold text-slate-900 group-hover:text-indigo-600 transition-colors leading-snug">
              {announcement.title}
            </h3>
            <span className="text-xs text-slate-400">
              {formatDateTime(announcement.createdAt)}
            </span>
          </div>

          <p className="mt-2 text-sm text-slate-600 leading-relaxed whitespace-pre-line line-clamp-3">
            {announcement.content}
          </p>

          <div className="mt-4 pt-3 border-t border-slate-100 flex items-center justify-between text-xs text-slate-500">
            <div className="flex items-center gap-1.5">
              <GraduationCap className="w-3.5 h-3.5 text-indigo-500" />
              <span>Posted by <strong className="text-slate-700">{announcement.authorName}</strong></span>
            </div>
            <span className="text-xs font-semibold text-indigo-600 group-hover:text-indigo-700 flex items-center gap-1">
              <Eye className="w-3.5 h-3.5" />
              <span>Read Notice</span>
            </span>
          </div>
        </div>
      </div>
    </div>
  );
};
