import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { userService } from '../../services/userService';
import { PageHeader } from '../../components/common/PageHeader';
import { DataTable, Column } from '../../components/common/DataTable';
import { Button } from '../../components/common/Button';
import { Modal } from '../../components/common/Modal';
import { Input } from '../../components/common/Input';
import { User } from '../../types';
import { GraduationCap, Mail, Building2, UserPlus, KeyRound, Check, Copy, Info } from 'lucide-react';
import toast from 'react-hot-toast';
import { DeleteUserAction } from '../../components/admin/DeleteUserAction';

export const AdminTeachersPage: React.FC = () => {
  const queryClient = useQueryClient();
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('Password@123');
  const [department, setDepartment] = useState('Computer Science & Engineering');
  const [copied, setCopied] = useState(false);
  const [createdCredentials, setCreatedCredentials] = useState<{
    name: string;
    email: string;
    password: string;
  } | null>(null);

  const { data: users, isLoading } = useQuery({
    queryKey: ['adminUsers'],
    queryFn: () => userService.getUsers(),
  });

  const teachers = (users || []).filter((u) => u.role === 'TEACHER');

  const createTeacherMutation = useMutation({
    mutationFn: (userData: Partial<User> & { password?: string }) =>
      userService.createUser(userData),
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: ['adminUsers'] });
      setCreatedCredentials({
        name: data.name,
        email: data.email,
        password: password,
      });
      toast.success(`Faculty account for ${data.name} provisioned successfully!`);
      setIsModalOpen(false);
      setName('');
      setEmail('');
      setPassword('Password@123');
    },
    onError: (err: unknown) => {
      const msg = (err as { message?: string })?.message || 'Failed to provision teacher.';
      toast.error(msg);
    },
  });

  const handleCreate = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !email.trim()) {
      toast.error('Name and email are required');
      return;
    }
    if (!password.trim() || password.length < 6) {
      toast.error('Password must be at least 6 characters');
      return;
    }
    createTeacherMutation.mutate({
      name: name.trim(),
      email: email.trim(),
      role: 'TEACHER',
      department: department.trim(),
      password: password.trim(),
    });
  };

  const copyCredentials = () => {
    if (!createdCredentials) return;
    const text = `AcadConnect Faculty Login Credentials\nEmail: ${createdCredentials.email}\nPassword: ${createdCredentials.password}`;
    navigator.clipboard.writeText(text);
    setCopied(true);
    toast.success('Credentials copied to clipboard!');
    setTimeout(() => setCopied(false), 2000);
  };

  const columns: Column<User>[] = [
    {
      key: 'name',
      header: 'Faculty Name',
      sortable: true,
      render: (u) => (
        <div className="flex items-center gap-2.5">
          <div className="w-8 h-8 rounded-full bg-indigo-50 text-indigo-700 flex items-center justify-center font-bold text-xs shrink-0">
            <GraduationCap className="w-4 h-4" />
          </div>
          <div>
            <p className="font-bold text-slate-900">{u.name}</p>
            <p className="text-xs text-slate-500 flex items-center gap-1">
              <Mail className="w-3 h-3 text-slate-400" />
              {u.email}
            </p>
          </div>
        </div>
      ),
    },
    {
      key: 'department',
      header: 'Department',
      sortable: true,
      render: (u) => (
        <span className="text-xs text-slate-700 flex items-center gap-1">
          <Building2 className="w-3.5 h-3.5 text-slate-400" />
          {u.department || 'Not Assigned'}
        </span>
      ),
    },
    {
      key: 'collegeName',
      header: 'Affiliation',
      render: (u) => (
        <span className="text-xs text-slate-500">
          {u.collegeName || 'National Institute of Technology'}
        </span>
      ),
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
        title="Faculty & Teachers Directory"
        description="Oversee appointed course instructors, project guides, and evaluation panels"
        action={
          <Button
            variant="primary"
            size="sm"
            onClick={() => {
              setCreatedCredentials(null);
              setIsModalOpen(true);
            }}
            icon={<UserPlus className="w-4 h-4" />}
          >
            Provision Teacher
          </Button>
        }
      />

      {/* Recently Created Credentials Notification Banner */}
      {createdCredentials && (
        <div className="p-4 rounded-xl bg-emerald-50 border border-emerald-200 flex flex-wrap items-center justify-between gap-3 text-sm text-emerald-900">
          <div>
            <p className="font-bold">Faculty Account Provisioned</p>
            <p className="text-xs text-emerald-700 mt-0.5">
              Login Email: <strong className="font-mono">{createdCredentials.email}</strong> | Password:{' '}
              <strong className="font-mono">{createdCredentials.password}</strong>
            </p>
          </div>
          <div className="flex items-center gap-2">
            <Button
              variant="outline"
              size="sm"
              onClick={copyCredentials}
              icon={copied ? <Check className="w-4 h-4 text-emerald-600" /> : <Copy className="w-4 h-4" />}
            >
              {copied ? 'Copied' : 'Copy Credentials'}
            </Button>
            <button
              type="button"
              onClick={() => setCreatedCredentials(null)}
              className="text-xs text-emerald-600 hover:text-emerald-800 font-medium px-2 py-1"
            >
              Dismiss
            </button>
          </div>
        </div>
      )}

      <DataTable
        columns={columns}
        data={teachers}
        loading={isLoading}
        searchKey="name"
        searchPlaceholder="Search faculty guides..."
      />

      {/* Provision Teacher Modal */}
      <Modal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        title="Provision Faculty Guide"
        description="Only administrators can register teachers and faculty members."
        footer={
          <>
            <Button variant="outline" size="sm" onClick={() => setIsModalOpen(false)}>
              Cancel
            </Button>
            <Button
              variant="primary"
              size="sm"
              onClick={handleCreate}
              loading={createTeacherMutation.isPending}
            >
              Provision Teacher
            </Button>
          </>
        }
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <Input
            label="Full Name"
            placeholder="e.g. Dr. Rajesh Kumar"
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
          />

          <Input
            label="Institutional Email"
            type="email"
            placeholder="teacher@example.edu"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />

          <Input
            label="Department"
            placeholder="e.g. Computer Science & Engineering"
            value={department}
            onChange={(e) => setDepartment(e.target.value)}
            required
          />

          <Input
            label="Initial Account Password"
            type="text"
            placeholder="e.g. Password@123"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            leftIcon={<KeyRound className="w-4 h-4 text-slate-400" />}
            required
          />

          <div className="p-3 rounded-lg bg-indigo-50 border border-indigo-100 flex items-start gap-2 text-xs text-indigo-700">
            <Info className="w-4 h-4 shrink-0 mt-0.5 text-indigo-500" />
            <p>
              The faculty member will use this email and password to log in at the portal. You can share these credentials with them directly.
            </p>
          </div>
        </form>
      </Modal>
    </div>
  );
};
