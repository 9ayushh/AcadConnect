import React, { useState } from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { userService } from '../../services/userService';
import { PageHeader } from '../../components/common/PageHeader';
import { DataTable, Column } from '../../components/common/DataTable';
import { Button } from '../../components/common/Button';
import { Modal } from '../../components/common/Modal';
import { Input } from '../../components/common/Input';
import { Select } from '../../components/common/Select';
import { User, Role } from '../../types';
import { UserPlus, KeyRound, Copy, Check, Info } from 'lucide-react';
import { DeleteUserAction } from '../../components/admin/DeleteUserAction';
import toast from 'react-hot-toast';

export const AdminUsersPage: React.FC = () => {
  const queryClient = useQueryClient();
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('Password@123');
  const [role, setRole] = useState<Role>('TEACHER');
  const [department, setDepartment] = useState('Computer Science & Engineering');
  const [copied, setCopied] = useState(false);
  const [createdCredentials, setCreatedCredentials] = useState<{
    name: string;
    email: string;
    role: string;
    password: string;
  } | null>(null);

  const { data: users, isLoading } = useQuery({
    queryKey: ['adminUsers'],
    queryFn: () => userService.getUsers(),
  });

  const createUserMutation = useMutation({
    mutationFn: (userData: Partial<User> & { password?: string }) =>
      userService.createUser(userData),
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: ['adminUsers'] });
      setCreatedCredentials({
        name: data.name,
        email: data.email,
        role: data.role,
        password: password,
      });
      toast.success(`User account for ${data.name} (${data.role}) created successfully!`);
      setIsModalOpen(false);
      setName('');
      setEmail('');
      setPassword('Password@123');
    },
    onError: (err: unknown) => {
      const msg = (err as { message?: string })?.message || 'Failed to create user account.';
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
    createUserMutation.mutate({
      name: name.trim(),
      email: email.trim(),
      role,
      department: department.trim(),
      password: password.trim(),
    });
  };

  const copyCredentials = () => {
    if (!createdCredentials) return;
    const text = `AcadConnect Login Credentials\nRole: ${createdCredentials.role}\nEmail: ${createdCredentials.email}\nPassword: ${createdCredentials.password}`;
    navigator.clipboard.writeText(text);
    setCopied(true);
    toast.success('Credentials copied to clipboard!');
    setTimeout(() => setCopied(false), 2000);
  };

  const columns: Column<User>[] = [
    {
      key: 'name',
      header: 'Name',
      sortable: true,
      render: (u) => (
        <div>
          <p className="font-bold text-slate-900">{u.name}</p>
          <p className="text-xs text-slate-500">{u.email}</p>
        </div>
      ),
    },
    {
      key: 'role',
      header: 'Assigned Role',
      sortable: true,
      render: (u) => {
        const roleStyles = {
          ADMIN: 'bg-purple-50 text-purple-700 border-purple-200',
          TEACHER: 'bg-blue-50 text-blue-700 border-blue-200',
          STUDENT: 'bg-emerald-50 text-emerald-700 border-emerald-200',
        }[u.role];
        return (
          <span className={`text-xs font-semibold px-2.5 py-1 rounded-full border ${roleStyles}`}>
            {u.role}
          </span>
        );
      },
    },
    {
      key: 'department',
      header: 'Department',
      sortable: true,
      render: (u) => <span className="text-xs text-slate-700">{u.department || 'General'}</span>,
    },
    {
      key: 'rollNumber',
      header: 'Identifier / Roll',
      render: (u) => (
        <span className="font-mono text-xs text-slate-500">{u.rollNumber || 'Faculty ID'}</span>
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
        title="User & Identity Provisioning"
        description="Manage user directory and grant privileged Teacher or Administrator accounts (§0, §17)"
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
            Provision Privileged User
          </Button>
        }
      />

      {/* Recently Created Credentials Notification Banner */}
      {createdCredentials && (
        <div className="p-4 rounded-xl bg-emerald-50 border border-emerald-200 flex flex-wrap items-center justify-between gap-3 text-sm text-emerald-900">
          <div>
            <p className="font-bold">
              Account Provisioned for {createdCredentials.name} ({createdCredentials.role})
            </p>
            <p className="text-xs text-emerald-700 mt-0.5">
              Email: <strong className="font-mono">{createdCredentials.email}</strong> | Password:{' '}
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
        data={users || []}
        loading={isLoading}
        searchKey="name"
        searchPlaceholder="Search by name, email, or role..."
      />

      {/* Provision User Modal */}
      <Modal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        title="Provision Privileged Account"
        description="Create faculty guides or system administrators. Public registration is student-only."
        footer={
          <>
            <Button variant="outline" size="sm" onClick={() => setIsModalOpen(false)}>
              Cancel
            </Button>
            <Button
              variant="primary"
              size="sm"
              onClick={handleCreate}
              loading={createUserMutation.isPending}
            >
              Provision Account
            </Button>
          </>
        }
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <Input
            label="Full Name"
            placeholder="e.g. Dr. Priya Sharma"
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
          />

          <Input
            label="Institutional Email"
            type="email"
            placeholder="priya.sharma@nit.ac.in"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />

          <Select
            label="Assigned System Role"
            value={role}
            onChange={(e) => setRole(e.target.value as Role)}
            options={[
              { value: 'TEACHER', label: 'TEACHER — Faculty Project Guide' },
              { value: 'ADMIN', label: 'ADMIN — System Administrator' },
              { value: 'STUDENT', label: 'STUDENT — Enrolled Student' },
            ]}
          />

          <Input
            label="Department"
            placeholder="e.g. Computer Science & Engineering"
            value={department}
            onChange={(e) => setDepartment(e.target.value)}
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
              The user will use this email and password to log in. Please share these credentials securely with them.
            </p>
          </div>
        </form>
      </Modal>
    </div>
  );
};
