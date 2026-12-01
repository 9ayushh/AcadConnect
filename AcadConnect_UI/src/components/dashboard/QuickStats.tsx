import React from 'react';
import { StatCard } from '../common/StatCard';
import { FolderGit2, CheckCircle2, AlertCircle, Users } from 'lucide-react';

interface QuickStatsProps {
  activeProjectTitle?: string;
  submissionStatus?: string;
  memberCount?: number;
  upcomingDue?: string;
}

export const QuickStats: React.FC<QuickStatsProps> = ({
  activeProjectTitle = 'None',
  submissionStatus = 'None',
  memberCount = 0,
  upcomingDue = 'None',
}) => {
  const hasProject = activeProjectTitle && activeProjectTitle !== 'None';
  const hasSub = submissionStatus && submissionStatus !== 'None';
  const hasDeadline = upcomingDue && upcomingDue !== 'None';

  return (
    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
      <StatCard
        label="Active Project"
        value={hasProject ? '1 Project' : '0 Projects'}
        description={hasProject ? activeProjectTitle : 'No Active Project'}
        icon={<FolderGit2 className="w-5 h-5" />}
      />
      <StatCard
        label="Submission Status"
        value={hasSub ? submissionStatus : 'No Submissions'}
        description={hasSub ? 'Latest Submissions' : '0 Submitted Deliverables'}
        icon={<CheckCircle2 className="w-5 h-5" />}
        trendType={submissionStatus === 'Approved' ? 'positive' : 'neutral'}
      />
      <StatCard
        label="Group Members"
        value={`${memberCount} Member${memberCount === 1 ? '' : 's'}`}
        description={memberCount > 0 ? 'Subgroup Capacity' : 'No Group Assigned'}
        icon={<Users className="w-5 h-5" />}
      />
      <StatCard
        label="Next Deadline"
        value={hasDeadline ? upcomingDue : 'No Deadlines'}
        description={hasDeadline ? 'Scheduled Due Date' : '0 Pending Deadlines'}
        icon={<AlertCircle className="w-5 h-5 text-amber-600" />}
        trend={hasDeadline ? 'Due Soon' : undefined}
        trendType="negative"
      />
    </div>
  );
};
