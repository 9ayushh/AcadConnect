import React from 'react';
import { useQuery } from '@tanstack/react-query';
import { userService } from '../../services/userService';
import { PageHeader } from '../../components/common/PageHeader';
import { DataTable, Column } from '../../components/common/DataTable';
import { User } from '../../types';
import { Mail, Hash } from 'lucide-react';
import { DeleteUserAction } from '../../components/admin/DeleteUserAction';

export const AdminStudentsPage: React.FC = () => {
  const { data: users, isLoading } = useQuery({
    queryKey: ['adminUsers'],
    queryFn: () => userService.getUsers(),
  });

  const students = (users || []).filter((u) => u.role === 'STUDENT');

  const columns: Column<User>[] = [
    {
      key: 'name',
      header: 'Student Name',
      sortable: true,
      render: (u) => (
        <div>
          <p className="font-bold text-slate-900">{u.name}</p>
          <p className="text-xs text-slate-500 flex items-center gap-1">
            <Mail className="w-3 h-3 text-slate-400" />
            {u.email}
          </p>
        </div>
      ),
    },
    {
      key: 'rollNumber',
      header: 'Roll Number',
      sortable: true,
      render: (u) => (
        <span className="font-mono text-xs font-semibold text-slate-700 flex items-center gap-1">
          <Hash className="w-3.5 h-3.5 text-slate-400" />
          {u.rollNumber}
        </span>
      ),
    },
    {
      key: 'course',
      header: 'Course / Branch',
      render: (u) => <span className="text-xs text-slate-700">{u.course || u.department}</span>,
    },
    {
      key: 'yearSemester',
      header: 'Year / Semester',
      render: (u) => <span className="text-xs text-slate-500">{u.yearSemester || '4th Year'}</span>,
    },
    {
      key: 'accountStatus',
      header: 'Account Status',
      render: (u) => {
        const status = u.accountStatus || 'ACTIVE';
        return (
          <span className={`text-xs font-semibold px-2.5 py-1 rounded-full ${
            status === 'ACTIVE' ? 'bg-emerald-50 text-emerald-700' : 'bg-red-50 text-red-700'
          }`}>
            {status}
          </span>
        );
      },
    },
    {
      key: 'actions',
      header: 'Actions',
      render: (u) => <DeleteUserAction user={u} />,
    },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        title="Student Registration Roster"
        description="Verify enrollment records, student credentials, and academic year statuses"
      />

      <DataTable
        columns={columns}
        data={students}
        loading={isLoading}
        searchKey="name"
        searchPlaceholder="Search students..."
      />
    </div>
  );
};
