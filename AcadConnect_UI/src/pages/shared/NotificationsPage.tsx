import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { notificationService } from '../../services/notificationService';
import { PageHeader } from '../../components/common/PageHeader';
import { Button } from '../../components/common/Button';
import { Modal } from '../../components/common/Modal';
import { Loader } from '../../components/common/Loader';
import { EmptyState } from '../../components/common/EmptyState';
import { formatDateTime } from '../../utils/formatters';
import { NotificationItem } from '../../types';
import { Bell, Check, Eye } from 'lucide-react';

export const NotificationsPage: React.FC = () => {
  const queryClient = useQueryClient();
  const [selectedNotice, setSelectedNotice] = useState<NotificationItem | null>(null);

  const { data: notifications, isLoading } = useQuery({
    queryKey: ['notifications'],
    queryFn: () => notificationService.getNotifications(),
  });

  const markReadMutation = useMutation({
    mutationFn: (id: string) => notificationService.markAsRead(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['notifications'] });
    },
  });

  const handleOpenNotice = (n: NotificationItem) => {
    setSelectedNotice(n);
    if (!n.isRead) {
      markReadMutation.mutate(n.id);
    }
  };

  if (isLoading) {
    return <Loader size="lg" label="Loading notifications..." />;
  }

  return (
    <div className="space-y-6 max-w-4xl">
      <PageHeader
        title="Notifications & Alerts"
        description="Stay up to date with teacher reviews, feedback remarks, and announcement broadcasts"
      />

      {notifications && notifications.length > 0 ? (
        <div className="space-y-3">
          {notifications.map((n) => (
            <div
              key={n.id}
              onClick={() => handleOpenNotice(n)}
              className={`p-4 rounded-xl border transition-all flex items-start gap-4 cursor-pointer hover:shadow-xs ${
                n.isRead
                  ? 'bg-white border-slate-200 text-slate-700 hover:border-slate-300'
                  : 'bg-indigo-50/50 border-indigo-200 text-slate-900 shadow-2xs hover:border-indigo-300'
              }`}
            >
              <div
                className={`w-9 h-9 rounded-xl flex items-center justify-center shrink-0 ${
                  n.isRead ? 'bg-slate-100 text-slate-500' : 'bg-indigo-600 text-white'
                }`}
              >
                <Bell className="w-4 h-4" />
              </div>

              <div className="flex-1 min-w-0">
                <div className="flex items-center justify-between gap-2">
                  <h4 className="text-sm font-bold leading-snug">{n.title}</h4>
                  <span className="text-[11px] text-slate-400">{formatDateTime(n.createdAt)}</span>
                </div>
                <p className="mt-1 text-xs text-slate-600 leading-relaxed line-clamp-2">{n.message}</p>

                <div className="mt-3 flex items-center gap-3">
                  <button
                    type="button"
                    onClick={(e) => {
                      e.stopPropagation();
                      handleOpenNotice(n);
                    }}
                    className="text-xs font-semibold text-indigo-600 hover:text-indigo-800 inline-flex items-center gap-1"
                  >
                    <Eye className="w-3.5 h-3.5" />
                    <span>View details</span>
                  </button>

                  {!n.isRead && (
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        markReadMutation.mutate(n.id);
                      }}
                      className="text-xs text-slate-500 hover:text-slate-700 inline-flex items-center gap-1"
                    >
                      <Check className="w-3 h-3 text-emerald-600" />
                      <span>Mark as read</span>
                    </button>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      ) : (
        <EmptyState
          title="No Notifications"
          description="You're all caught up! When updates arrive, they will appear here."
        />
      )}

      {/* Pop up panel modal displaying notification details & message */}
      <Modal
        isOpen={!!selectedNotice}
        onClose={() => setSelectedNotice(null)}
        title={selectedNotice?.title}
        maxWidth="md"
        footer={
          <Button variant="primary" size="sm" onClick={() => setSelectedNotice(null)}>
            Close
          </Button>
        }
      >
        {selectedNotice && (
          <div className="space-y-4">
            <div className="flex items-center justify-between text-xs text-slate-500 pb-3 border-b border-slate-100">
              <span className="px-2 py-0.5 rounded-full bg-indigo-50 text-indigo-700 font-semibold uppercase text-[10px]">
                {selectedNotice.type || 'Notice'}
              </span>
              <span>{formatDateTime(selectedNotice.createdAt)}</span>
            </div>

            <div className="p-4 rounded-xl bg-slate-50 border border-slate-100 text-sm text-slate-800 leading-relaxed whitespace-pre-line">
              {selectedNotice.message}
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
};
