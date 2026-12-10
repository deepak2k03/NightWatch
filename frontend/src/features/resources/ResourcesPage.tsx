import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { Plus, RefreshCw, Trash2, UserPlus } from 'lucide-react';
import { useAuth } from '@/hooks/AuthContext';
import {
  useAssignResourceOwner,
  useRemoveResourceOwner,
  useResources,
  useUpsertResource,
} from '@/hooks/useResources';
import { useUsers } from '@/hooks/useUsers';
import { Button } from '@/components/ui/Button';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Input, Select } from '@/components/ui/FormControls';
import { Modal } from '@/components/ui/Modal';
import { ResourceHealthBadge } from '@/components/shared/Badges';
import { EmptyState, ErrorState, LoadingState } from '@/components/shared/StateViews';
import { ApiClientError } from '@/services/apiClient';
import { formatRelativeTime } from '@/utils/format';

export function ResourcesPage() {
  const { hasRole } = useAuth();
  const isAdmin = hasRole('ADMIN');
  const canReadUsers = hasRole('ADMIN', 'ENGINEER');

  const resourcesQuery = useResources();
  const usersQuery = useUsers(canReadUsers);
  const upsertMutation = useUpsertResource();
  const assignMutation = useAssignResourceOwner();
  const removeMutation = useRemoveResourceOwner();

  const [resourceModalOpen, setResourceModalOpen] = useState(false);
  const [resourceId, setResourceId] = useState('');
  const [name, setName] = useState('');
  const [resourceType, setResourceType] = useState('SERVICE');
  const [environment, setEnvironment] = useState('dev');
  const [hostAddress, setHostAddress] = useState('');
  const [healthStatus, setHealthStatus] = useState('UP');
  const [formError, setFormError] = useState<string | null>(null);

  const [ownerTargetResource, setOwnerTargetResource] = useState<string | null>(null);
  const [selectedUserId, setSelectedUserId] = useState('');
  const [ownershipRole, setOwnershipRole] = useState<'PRIMARY' | 'SECONDARY'>('PRIMARY');
  const [ownerError, setOwnerError] = useState<string | null>(null);

  const openNewResourceModal = () => {
    setFormError(null);
    setResourceId('');
    setName('');
    setResourceType('SERVICE');
    setEnvironment('dev');
    setHostAddress('');
    setHealthStatus('UP');
    setResourceModalOpen(true);
  };

  const handleCreateResource = async (e: FormEvent) => {
    e.preventDefault();
    setFormError(null);
    try {
      await upsertMutation.mutateAsync({
        resourceId: resourceId.trim(),
        name: name.trim(),
        resourceType,
        environment: environment.trim(),
        hostAddress: hostAddress.trim(),
        healthStatus,
      });
      setResourceModalOpen(false);
    } catch (err) {
      setFormError(err instanceof ApiClientError ? err.message : 'Failed to save resource');
    }
  };

  const handleAssignOwner = async (e: FormEvent) => {
    e.preventDefault();
    if (!ownerTargetResource || !selectedUserId) {
      setOwnerError('Select a user to assign.');
      return;
    }
    setOwnerError(null);
    try {
      await assignMutation.mutateAsync({
        resourceId: ownerTargetResource,
        payload: { userId: selectedUserId, ownershipRole },
      });
      setOwnerTargetResource(null);
      setSelectedUserId('');
    } catch (err) {
      setOwnerError(err instanceof ApiClientError ? err.message : 'Failed to assign owner');
    }
  };

  const resources = resourcesQuery.data ?? [];
  const activeUsers = (usersQuery.data ?? []).filter((u) => u.active);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-slate-950">
            Monitored Resources
          </h1>
          <p className="text-xs text-slate-500">
            Infrastructure inventory, service health state, and responsible on-call ownership.
          </p>
        </div>
        <div className="flex gap-2">
          <Button variant="secondary" size="sm" onClick={() => void resourcesQuery.refetch()}>
            <RefreshCw className="h-3.5 w-3.5" />
            Refresh
          </Button>
          {isAdmin ? (
            <Button variant="primary" size="sm" onClick={openNewResourceModal}>
              <Plus className="h-3.5 w-3.5" />
              Register Resource
            </Button>
          ) : null}
        </div>
      </div>

      <Card>
        <CardHeader
          title="Infrastructure Inventory"
          subtitle={`${resources.length} registered target(s)`}
        />
        <CardBody className="p-0">
          {resourcesQuery.isLoading ? (
            <LoadingState rows={5} />
          ) : resourcesQuery.isError ? (
            <div className="p-4">
              <ErrorState
                title="Unable to load monitored resources"
                error={resourcesQuery.error}
                onRetry={() => void resourcesQuery.refetch()}
              />
            </div>
          ) : resources.length === 0 ? (
            <div className="p-4">
              <EmptyState
                title="No resources registered"
                description="Register monitored VMs, containers, or services so incidents auto-route to the right engineer."
                action={
                  isAdmin ? (
                    <Button variant="primary" size="sm" onClick={openNewResourceModal}>
                      Register Resource
                    </Button>
                  ) : undefined
                }
              />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full border-collapse text-left text-[13px]">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-[11px] font-medium uppercase tracking-wider text-slate-500">
                    <th className="px-4 py-2.5">Resource</th>
                    <th className="px-3 py-2.5">Type / Env</th>
                    <th className="px-3 py-2.5">Host Address</th>
                    <th className="px-3 py-2.5">Health</th>
                    <th className="px-3 py-2.5">Owners</th>
                    <th className="px-4 py-2.5 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {resources.map((res) => (
                    <tr key={res.resourceId} className="hover:bg-slate-50/80">
                      <td className="px-4 py-2.5">
                        <p className="text-xs font-semibold text-slate-900">{res.name}</p>
                        <p className="font-mono text-[11px] text-slate-500">{res.resourceId}</p>
                      </td>
                      <td className="px-3 py-2.5 text-xs text-slate-700">
                        <span className="font-mono">{res.resourceType}</span> · {res.environment}
                      </td>
                      <td className="px-3 py-2.5 font-mono text-xs text-slate-600">
                        {res.hostAddress}
                      </td>
                      <td className="px-3 py-2.5">
                        <ResourceHealthBadge health={res.healthStatus} />
                        <span className="ml-2 text-[11px] text-slate-400">
                          {formatRelativeTime(res.updatedAt)}
                        </span>
                      </td>
                      <td className="px-3 py-2.5">
                        {res.owners.length === 0 ? (
                          <span className="text-xs text-slate-400">Unassigned</span>
                        ) : (
                          <div className="flex flex-wrap gap-1.5">
                            {res.owners.map((owner) => (
                              <span
                                key={owner.userId}
                                className="inline-flex items-center gap-1 rounded border border-slate-200 bg-slate-50 px-2 py-0.5 text-[11px] text-slate-700"
                              >
                                <span className="font-semibold">{owner.ownershipRole}:</span>{' '}
                                {owner.fullName}
                                {isAdmin ? (
                                  <button
                                    type="button"
                                    aria-label={`Remove ${owner.fullName} from ${res.resourceId}`}
                                    onClick={() =>
                                      void removeMutation.mutate({
                                        resourceId: res.resourceId,
                                        userId: owner.userId,
                                      })
                                    }
                                    className="ml-0.5 text-slate-400 hover:text-red-600"
                                  >
                                    <Trash2 className="h-3 w-3" />
                                  </button>
                                ) : null}
                              </span>
                            ))}
                          </div>
                        )}
                      </td>
                      <td className="px-4 py-2.5 text-right">
                        <div className="inline-flex items-center gap-2">
                          <Link
                            to={`/incidents?resourceId=${encodeURIComponent(res.resourceId)}`}
                            className="text-xs font-medium text-blue-700 hover:underline"
                          >
                            Incidents
                          </Link>
                          {isAdmin ? (
                            <Button
                              variant="secondary"
                              size="sm"
                              onClick={() => {
                                setOwnerError(null);
                                setOwnerTargetResource(res.resourceId);
                                setSelectedUserId(activeUsers[0]?.userId ?? '');
                              }}
                            >
                              <UserPlus className="h-3 w-3" />
                              Assign
                            </Button>
                          ) : null}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </CardBody>
      </Card>

      {/* Register Resource Modal */}
      <Modal
        open={resourceModalOpen}
        title="Register or Update Resource"
        description="Bind a monitored host or service ID to NightWatch inventory."
        onClose={() => setResourceModalOpen(false)}
      >
        <form onSubmit={handleCreateResource} className="space-y-3">
          {formError ? (
            <p className="rounded border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
              {formError}
            </p>
          ) : null}
          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <label htmlFor="res-id" className="block text-xs font-medium text-slate-700">
                Resource ID
              </label>
              <Input
                id="res-id"
                placeholder="demo-nginx"
                value={resourceId}
                onChange={(e) => setResourceId(e.target.value)}
                required
                className="mt-1"
              />
            </div>
            <div>
              <label htmlFor="res-name" className="block text-xs font-medium text-slate-700">
                Display Name
              </label>
              <Input
                id="res-name"
                placeholder="Demo Nginx Edge"
                value={name}
                onChange={(e) => setName(e.target.value)}
                required
                className="mt-1"
              />
            </div>
          </div>
          <div className="grid gap-3 sm:grid-cols-3">
            <div>
              <label htmlFor="res-type" className="block text-xs font-medium text-slate-700">
                Type
              </label>
              <Select
                id="res-type"
                value={resourceType}
                onChange={(e) => setResourceType(e.target.value)}
                className="mt-1"
              >
                <option value="SERVICE">SERVICE</option>
                <option value="VM">VM</option>
                <option value="CONTAINER">CONTAINER</option>
                <option value="DATABASE">DATABASE</option>
              </Select>
            </div>
            <div>
              <label htmlFor="res-env" className="block text-xs font-medium text-slate-700">
                Environment
              </label>
              <Input
                id="res-env"
                value={environment}
                onChange={(e) => setEnvironment(e.target.value)}
                required
                className="mt-1"
              />
            </div>
            <div>
              <label htmlFor="res-health" className="block text-xs font-medium text-slate-700">
                Initial Health
              </label>
              <Select
                id="res-health"
                value={healthStatus}
                onChange={(e) => setHealthStatus(e.target.value)}
                className="mt-1"
              >
                <option value="UP">UP</option>
                <option value="DEGRADED">DEGRADED</option>
                <option value="DOWN">DOWN</option>
              </Select>
            </div>
          </div>
          <div>
            <label htmlFor="res-host" className="block text-xs font-medium text-slate-700">
              Host / Endpoint Address
            </label>
            <Input
              id="res-host"
              placeholder="http://demo-nginx:8088"
              value={hostAddress}
              onChange={(e) => setHostAddress(e.target.value)}
              required
              className="mt-1"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" size="sm" onClick={() => setResourceModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" variant="primary" size="sm" disabled={upsertMutation.isPending}>
              {upsertMutation.isPending ? 'Saving…' : 'Save Resource'}
            </Button>
          </div>
        </form>
      </Modal>

      {/* Assign Owner Modal */}
      <Modal
        open={Boolean(ownerTargetResource)}
        title={`Assign Owner · ${ownerTargetResource ?? ''}`}
        description="Primary owners are auto-assigned to incoming incidents for this resource."
        onClose={() => setOwnerTargetResource(null)}
      >
        <form onSubmit={handleAssignOwner} className="space-y-3">
          {ownerError ? (
            <p className="rounded border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
              {ownerError}
            </p>
          ) : null}
          <div>
            <label htmlFor="owner-user" className="block text-xs font-medium text-slate-700">
              Engineer / User
            </label>
            <Select
              id="owner-user"
              value={selectedUserId}
              onChange={(e) => setSelectedUserId(e.target.value)}
              className="mt-1"
            >
              <option value="">Select user…</option>
              {activeUsers.map((u) => (
                <option key={u.userId} value={u.userId}>
                  {u.fullName} ({u.email}) — {u.role}
                </option>
              ))}
            </Select>
          </div>
          <div>
            <label htmlFor="owner-role" className="block text-xs font-medium text-slate-700">
              Ownership Tier
            </label>
            <Select
              id="owner-role"
              value={ownershipRole}
              onChange={(e) => setOwnershipRole(e.target.value as 'PRIMARY' | 'SECONDARY')}
              className="mt-1"
            >
              <option value="PRIMARY">PRIMARY</option>
              <option value="SECONDARY">SECONDARY</option>
            </Select>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" size="sm" onClick={() => setOwnerTargetResource(null)}>
              Cancel
            </Button>
            <Button type="submit" variant="primary" size="sm" disabled={assignMutation.isPending}>
              {assignMutation.isPending ? 'Assigning…' : 'Assign Owner'}
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
