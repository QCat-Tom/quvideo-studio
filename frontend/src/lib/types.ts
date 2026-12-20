export interface AuthUser {
  userId: number;
  username: string;
  displayName: string;
}

export interface TemplateCategory {
  code: string;
  name: string;
  sortOrder: number;
}

export interface TemplateSummary {
  id: string;
  title: string;
  category: string;
  coverUrl: string;
  description: string;
  requiredImageCount: number;
}

export interface TemplateDetail extends TemplateSummary {
  acceptedMimeTypes: string[];
  maxFileSizeBytes: number;
}

export interface TemplateListResponse {
  categories: TemplateCategory[];
  templates: TemplateSummary[];
}

export interface AssetUploadResponse {
  assetId: string;
  url: string;
  mimeType: string;
  sizeBytes: number;
  originalFilename: string;
}

export type TaskStatus = "QUEUED" | "PROCESSING" | "SUCCEEDED" | "FAILED";

export type TaskStage = "CHECK" | "GENERATE" | "FINALIZE" | "FINISHED";

export type FailureStage = Exclude<TaskStage, "FINISHED">;

export interface TaskSummary {
  id: string;
  templateId: string;
  templateTitle: string;
  templateCoverUrl: string;
  status: TaskStatus;
  currentStage: TaskStage | null;
  failureStage: FailureStage | null;
  failureReason: string | null;
  resultUrl: string | null;
  createdAt: string;
}

export interface TaskDetail extends TaskSummary {
  updatedAt: string;
  finishedAt: string | null;
}

export interface TaskListResponse {
  items: TaskSummary[];
}

export interface TaskAccepted {
  taskId: string;
  status: TaskStatus;
  currentStage: TaskStage | null;
  createdAt: string;
}

export interface ApiErrorBody {
  code: string;
  message: string;
  fieldErrors?: Record<string, string>;
}
