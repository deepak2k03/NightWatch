export type Role = 'ADMIN' | 'ENGINEER' | 'VIEWER';

export type Severity = 'CRITICAL' | 'HIGH' | 'MEDIUM' | 'LOW';

export type IncidentStatus =
  | 'NEW'
  | 'ANALYZING'
  | 'RECOMMENDATION_READY'
  | 'AWAITING_ENGINEER'
  | 'ACKNOWLEDGED'
  | 'RESOLVED'
  | 'ESCALATED'
  | 'AUTO_CLOSED';

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path?: string;
  correlationId?: string;
  details?: string[];
}

export interface UserSummary {
  userId: string;
  email: string;
  fullName: string;
  role: Role;
  telegramChatId: string | null;
  active: boolean;
  createdAt: string;
}

export interface AuthTokenResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserSummary;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface CreateUserRequest {
  email: string;
  fullName: string;
  password: string;
  role: Role;
  telegramChatId?: string;
}

export interface IncidentSummaryResponse {
  totalOpen: number;
  criticalOpen: number;
  analyzing: number;
  awaitingEngineer: number;
  escalated: number;
  resolvedToday: number;
  autoClosedToday: number;
  byStatus: Record<string, number>;
}

export interface IncidentSummaryItem {
  incidentId: string;
  resourceId: string;
  incidentType: string;
  severity: Severity;
  status: IncidentStatus;
  assignedEngineerId: string | null;
  title: string;
  detectedAt: string;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface IncidentRecord {
  incidentId: string;
  fingerprint: string;
  incidentType: string;
  resourceId: string;
  severity: Severity;
  status: IncidentStatus;
  title: string;
  summary: string;
  observedValue: number | null;
  threshold: number | null;
  unit: string | null;
  playbookId: string | null;
  assignedEngineerId: string | null;
  labels: Record<string, string>;
  annotations: Record<string, string>;
  correlationId: string;
  detectedAt: string;
  lastSeenAt: string;
  acknowledgedAt: string | null;
  resolvedAt: string | null;
  recoveredAt: string | null;
  resolutionSummary: string | null;
  updatedAt: string;
  version: number;
}

export interface ParsedRecommendationStep {
  step: number;
  action: string;
  risk: string;
  reason: string;
}

export interface RecommendationView {
  analysisId: string;
  createdAt: string;
  status: string;
  summary: string;
  observedFacts: string[];
  possibleCauses: string[];
  recommendationsJson: string;
  playbookId: string | null;
  playbookVersion: string | null;
  requiresHumanIntervention: boolean;
  modelUsed: string | null;
  errorReason: string | null;
}

export interface IncidentEventDto {
  incidentId: string;
  eventTime: string;
  eventId: string;
  eventType: string;
  actor: string;
  previousStatus: string | null;
  newStatus: string | null;
  correlationId: string;
  details: string;
}

export interface NotificationLogDto {
  incidentId: string;
  createdAt: string;
  notificationId: string;
  channel: string;
  recipient: string;
  deliveryStatus: 'DELIVERED' | 'LOGGED_DEV_ONLY' | 'FAILED' | string;
  dedupKey: string;
  attemptCount: number;
  providerMessageId: string | null;
  errorMessage: string | null;
}

export interface IncidentDetailResponse {
  incident: IncidentRecord;
  recommendations: RecommendationView[];
  timeline: IncidentEventDto[];
  notifications: NotificationLogDto[];
}

export interface IncidentFilterParams {
  status?: IncidentStatus | '';
  severity?: Severity | '';
  resourceId?: string;
  assignedTo?: string;
  search?: string;
  page?: number;
  size?: number;
}

export interface ResourceOwnerView {
  userId: string;
  email: string;
  fullName: string;
  ownershipRole: 'PRIMARY' | 'SECONDARY' | string;
  assignedAt: string;
}

export interface ResourceView {
  resourceId: string;
  name: string;
  resourceType: string;
  environment: string;
  hostAddress: string;
  healthStatus: string;
  metadata: Record<string, string>;
  createdAt: string;
  updatedAt: string;
  owners: ResourceOwnerView[];
}

export interface UpsertResourceRequest {
  resourceId: string;
  name: string;
  resourceType: string;
  environment: string;
  hostAddress: string;
  healthStatus?: string;
  metadata?: Record<string, string>;
}

export interface AssignOwnerRequest {
  userId: string;
  ownershipRole: 'PRIMARY' | 'SECONDARY';
}

export interface PlaybookSummary {
  id: string;
  version: string;
  title: string;
  category: string;
  supportedIncidentTypes: string[];
}

export interface PlaybookDetail extends PlaybookSummary {
  markdownContent: string;
}

export interface AuditLogDto {
  bucketDate: string;
  eventTime: string;
  eventId: string;
  incidentId: string;
  eventType: string;
  actor: string;
  correlationId: string;
  details: string;
}

export interface ChannelStatusView {
  channel: string;
  enabled: boolean;
  configured: boolean;
}
