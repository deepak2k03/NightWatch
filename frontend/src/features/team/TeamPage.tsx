import { useState, type FormEvent } from 'react';
import { RefreshCw, UserPlus } from 'lucide-react';
import { useAuth } from '@/hooks/AuthContext';
import { useCreateUser, useUpdateUserStatus, useUsers } from '@/hooks/useUsers';
import { Button } from '@/components/ui/Button';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Input, Select } from '@/components/ui/FormControls';
import { Modal } from '@/components/ui/Modal';
import { RoleBadge } from '@/components/shared/Badges';
import { EmptyState, ErrorState, LoadingState } from '@/components/shared/StateViews';
import { ApiClientError } from '@/services/apiClient';
import type { Role } from '@/types/api';
import { formatUtcTimestamp } from '@/utils/format';

export function TeamPage() {
  const { hasRole, user: currentUser } = useAuth();
  const isAdmin = hasRole('ADMIN');
  const usersQuery = useUsers(true);
  const createUser = useCreateUser();
  const updateStatus = useUpdateUserStatus();

  const [modalOpen, setModalOpen] = useState(false);
  const [email, setEmail] = useState('');
  const [fullName, setFullName] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState<Role>('ENGINEER');
  const [telegramChatId, setTelegramChatId] = useState('');
  const [formError, setFormError] = useState<string | null>(null);

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);
    if (password.length < 8) {
      setFormError('Password must be at least 8 characters.');
      return;
    }
    try {
      await createUser.mutateAsync({
        email: email.trim(),
        fullName: fullName.trim(),
        password,
        role,
        telegramChatId: telegramChatId.trim() || undefined,
      });
      setModalOpen(false);
      setEmail('');
      setFullName('');
      setPassword('');
      setTelegramChatId('');
    } catch (err) {
      setFormError(err instanceof ApiClientError ? err.message : 'Failed to create user');
    }
  };

  const users = usersQuery.data ?? [];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-slate-950">Team &amp; RBAC</h1>
          <p className="text-xs text-slate-500">
            Manage on-call engineers, operators, Telegram routing handles, and account status.
          </p>
        </div>
        <div className="flex gap-2">
          <Button variant="secondary" size="sm" onClick={() => void usersQuery.refetch()}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
          {isAdmin ? (
            <Button variant="primary" size="sm" onClick={() => setModalOpen(true)}>
              <UserPlus className="h-3.5 w-3.5" />
              Add User
            </Button>
          ) : null}
        </div>
      </div>

      <Card>
        <CardHeader title="Directory" subtitle={`${users.length} account(s)`} />
        <CardBody className="p-0">
          {usersQuery.isLoading ? (
            <LoadingState rows={5} />
          ) : usersQuery.isError ? (
            <div className="p-4">
              <ErrorState
                title="Unable to load team directory"
                error={usersQuery.error}
                onRetry={() => void usersQuery.refetch()}
              />
            </div>
          ) : users.length === 0 ? (
            <div className="p-4">
              <EmptyState title="No users found" description="Create an engineer account to assign incidents." />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full border-collapse text-left text-[13px]">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-[11px] font-medium uppercase tracking-wider text-slate-500">
                    <th className="px-4 py-2.5">User</th>
                    <th className="px-3 py-2.5">Role</th>
                    <th className="px-3 py-2.5">Telegram Chat ID</th>
                    <th className="px-3 py-2.5">Status</th>
                    <th className="px-3 py-2.5">Created</th>
                    {isAdmin ? <th className="px-4 py-2.5 text-right">Actions</th> : null}
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {users.map((u) => (
                    <tr key={u.userId} className="hover:bg-slate-50/80">
                      <td className="px-4 py-2.5">
                        <p className="text-xs font-semibold text-slate-900">{u.fullName}</p>
                        <p className="font-mono text-[11px] text-slate-500">
                          {u.email} · {u.userId}
                        </p>
                      </td>
                      <td className="px-3 py-2.5">
                        <RoleBadge role={u.role} />
                      </td>
                      <td className="px-3 py-2.5 font-mono text-xs text-slate-600">
                        {u.telegramChatId || '—'}
                      </td>
                      <td className="px-3 py-2.5">
                        <span
                          className={`inline-flex rounded border px-1.5 py-0.5 text-[11px] font-medium ${
                            u.active
                              ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
                              : 'border-slate-200 bg-slate-100 text-slate-600'
                          }`}
                        >
                          {u.active ? 'ACTIVE' : 'DISABLED'}
                        </span>
                      </td>
                      <td className="px-3 py-2.5 font-mono text-[11px] text-slate-500 tabular-nums">
                        {formatUtcTimestamp(u.createdAt)}
                      </td>
                      {isAdmin ? (
                        <td className="px-4 py-2.5 text-right">
                          <Button
                            variant="secondary"
                            size="sm"
                            disabled={u.userId === currentUser?.userId || updateStatus.isPending}
                            onClick={() =>
                              void updateStatus.mutate({ userId: u.userId, active: !u.active })
                            }
                          >
                            {u.active ? 'Disable' : 'Activate'}
                          </Button>
                        </td>
                      ) : null}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </CardBody>
      </Card>

      <Modal
        open={modalOpen}
        title="Provision NightWatch User"
        description="Accounts are persisted in Cassandra users_by_id / users_by_email with BCrypt hashing."
        onClose={() => setModalOpen(false)}
      >
        <form onSubmit={handleCreate} className="space-y-3">
          {formError ? (
            <p className="rounded border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
              {formError}
            </p>
          ) : null}
          <div>
            <label htmlFor="u-name" className="block text-xs font-medium text-slate-700">
              Full Name
            </label>
            <Input
              id="u-name"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              required
              className="mt-1"
            />
          </div>
          <div>
            <label htmlFor="u-email" className="block text-xs font-medium text-slate-700">
              Email Address
            </label>
            <Input
              id="u-email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              className="mt-1"
            />
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <label htmlFor="u-role" className="block text-xs font-medium text-slate-700">
                Role
              </label>
              <Select
                id="u-role"
                value={role}
                onChange={(e) => setRole(e.target.value as Role)}
                className="mt-1"
              >
                <option value="ENGINEER">ENGINEER</option>
                <option value="VIEWER">VIEWER</option>
                <option value="ADMIN">ADMIN</option>
              </Select>
            </div>
            <div>
              <label htmlFor="u-tg" className="block text-xs font-medium text-slate-700">
                Telegram Chat ID (optional)
              </label>
              <Input
                id="u-tg"
                value={telegramChatId}
                onChange={(e) => setTelegramChatId(e.target.value)}
                className="mt-1"
              />
            </div>
          </div>
          <div>
            <label htmlFor="u-pass" className="block text-xs font-medium text-slate-700">
              Initial Password (min 8 chars)
            </label>
            <Input
              id="u-pass"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              className="mt-1"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" size="sm" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" variant="primary" size="sm" disabled={createUser.isPending}>
              {createUser.isPending ? 'Creating…' : 'Create User'}
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
