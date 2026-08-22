import { Button } from '@heroui/react';

// Every screen loads from the API, so loading, failure and empty all need a consistent look.

export function Loading({ label = 'Loading…' }: { label?: string }) {
  return <p className="text-default-500 py-8 text-center">{label}</p>;
}

export function ErrorMessage({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className="border border-danger-200 bg-danger-50 text-danger-700 rounded-lg p-4 flex items-center justify-between gap-4">
      <span className="text-sm">{message}</span>
      {onRetry && (
        <Button size="sm" variant="outline" onPress={onRetry}>
          Retry
        </Button>
      )}
    </div>
  );
}

export function EmptyMessage({ message }: { message: string }) {
  return <p className="text-default-500 py-8 text-center">{message}</p>;
}
