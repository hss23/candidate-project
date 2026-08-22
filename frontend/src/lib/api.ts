// Thin wrapper around fetch. Its job is to make failures visible: the backend returns a JSON
// error body with a human readable "message", and every screen surfaces that message rather
// than silently rendering nothing.

/** The error shape returned by the backend's GlobalExceptionHandler. */
interface ApiErrorBody {
  status?: number;
  error?: string;
  message?: string;
  fieldErrors?: Record<string, string>;
}

export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors?: Record<string, string>;

  constructor(status: number, message: string, fieldErrors?: Record<string, string>) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  let response: Response;
  try {
    response = await fetch(path, {
      method,
      headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, 'Could not reach the server. Is the backend running?');
  }

  if (!response.ok) {
    let parsed: ApiErrorBody = {};
    try {
      parsed = await response.json();
    } catch {
      // A non-JSON error body (a proxy error page, say) leaves us with just the status.
    }
    const detail =
      parsed.fieldErrors && Object.keys(parsed.fieldErrors).length > 0
        ? Object.entries(parsed.fieldErrors)
            .map(([field, msg]) => `${field}: ${msg}`)
            .join(', ')
        : undefined;
    throw new ApiError(
      response.status,
      detail ?? parsed.message ?? `Request failed with status ${response.status}`,
      parsed.fieldErrors,
    );
  }

  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

export const apiGet = <T>(path: string) => request<T>('GET', path);
export const apiPost = <T>(path: string, body?: unknown) => request<T>('POST', path, body);
export const apiPut = <T>(path: string, body: unknown) => request<T>('PUT', path, body);
export const apiPatch = <T>(path: string) => request<T>('PATCH', path);
export const apiDelete = (path: string) => request<void>('DELETE', path);

/** Consistent money rendering across both systems. */
export const formatMoney = (value: number | null | undefined) =>
  value == null ? '—' : `$${value.toFixed(2)}`;

/** Renders an ISO timestamp from the API in the viewer's locale. */
export const formatDate = (value: string | null | undefined) =>
  value == null ? '—' : new Date(value).toLocaleString();
