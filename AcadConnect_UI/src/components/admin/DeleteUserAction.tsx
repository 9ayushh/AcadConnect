import React, { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { UserX } from 'lucide-react';
import toast from 'react-hot-toast';
import { ConfirmDialog } from '../common/ConfirmDialog';
import { User } from '../../types';
import { userService } from '../../services/userService';

interface DeleteUserActionProps {
  user: User;
}

export const DeleteUserAction: React.FC<DeleteUserActionProps> = ({ user }) => {
  const queryClient = useQueryClient();
  const [isConfirmOpen, setIsConfirmOpen] = useState(false);

  const deleteMutation = useMutation({
    mutationFn: () => userService.deleteUser(user.id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['adminUsers'] });
      toast.success(`${user.name} and linked records were permanently deleted.`);
      setIsConfirmOpen(false);
    },
    onError: (error: unknown) => {
      toast.error((error as { message?: string })?.message || 'Failed to delete account.');
    },
  });

  if (user.role === 'ADMIN') {
    return null;
  }

  return (
    <>
      <button
        type="button"
        onClick={() => setIsConfirmOpen(true)}
        className="inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1.5 text-xs font-semibold text-red-700 hover:bg-red-50"
        aria-label={`Permanently delete ${user.name}`}
      >
        <UserX className="h-3.5 w-3.5" />
        Delete
      </button>
      <ConfirmDialog
        isOpen={isConfirmOpen}
        onClose={() => setIsConfirmOpen(false)}
        onConfirm={() => deleteMutation.mutate()}
        title="Permanently delete this account?"
        message={`${user.name}'s account and linked groups, submissions, reviews, and messages will be permanently deleted. This cannot be undone.`}
        confirmLabel="Delete Account"
        loading={deleteMutation.isPending}
      />
    </>
  );
};
