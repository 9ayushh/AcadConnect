import React, { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { announcementService } from '../../services/announcementService';
import { groupService } from '../../services/groupService';
import { PageHeader } from '../../components/common/PageHeader';
import { AnnouncementCard } from '../../components/communication/AnnouncementCard';
import { Modal } from '../../components/common/Modal';
import { Button } from '../../components/common/Button';
import { Loader } from '../../components/common/Loader';
import { EmptyState } from '../../components/common/EmptyState';
import { Announcement } from '../../types';
import { formatDateTime } from '../../utils/formatters';
import { Megaphone, GraduationCap, Calendar } from 'lucide-react';

export const StudentAnnouncementsPage: React.FC = () => {
  const [selectedAnnouncement, setSelectedAnnouncement] = useState<Announcement | null>(null);

  const { data: myGroup } = useQuery({
    queryKey: ['myGroup'],
    queryFn: () => groupService.getMyGroup(),
  });

  const groupId = myGroup?.mainGroup?.id ? String(myGroup.mainGroup.id) : undefined;

  const { data: announcements, isLoading } = useQuery({
    queryKey: ['announcements', groupId],
    queryFn: () => announcementService.getAnnouncements(groupId || 'all'),
  });

  if (isLoading) {
    return <Loader size="lg" label="Loading course announcements..." />;
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Course Announcements"
        description="Official notices, schedules, and evaluation instructions from your course instructor"
      />

      {announcements && announcements.length > 0 ? (
        <div className="space-y-4">
          {announcements.map((ann) => (
            <AnnouncementCard
              key={ann.id}
              announcement={ann}
              onOpen={(a) => setSelectedAnnouncement(a)}
            />
          ))}
        </div>
      ) : (
        <EmptyState
          title="No Announcements Yet"
          description="Your instructor has not posted any announcements yet."
        />
      )}

      {/* Pop up panel Modal containing the full announcement message */}
      <Modal
        isOpen={!!selectedAnnouncement}
        onClose={() => setSelectedAnnouncement(null)}
        title={selectedAnnouncement?.title}
        maxWidth="lg"
        footer={
          <Button variant="primary" size="sm" onClick={() => setSelectedAnnouncement(null)}>
            Close
          </Button>
        }
      >
        {selectedAnnouncement && (
          <div className="space-y-4">
            <div className="flex flex-wrap items-center gap-4 text-xs text-slate-500 pb-3 border-b border-slate-100">
              <span className="flex items-center gap-1.5 font-medium text-slate-700">
                <GraduationCap className="w-4 h-4 text-indigo-600" />
                {selectedAnnouncement.authorName}
              </span>
              <span className="flex items-center gap-1.5 text-slate-400">
                <Calendar className="w-4 h-4" />
                {formatDateTime(selectedAnnouncement.createdAt)}
              </span>
            </div>

            <div className="p-4 rounded-xl bg-slate-50 border border-slate-100 text-sm text-slate-800 leading-relaxed whitespace-pre-line">
              {selectedAnnouncement.content}
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
};
