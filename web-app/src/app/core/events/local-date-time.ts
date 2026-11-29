/** Converts an ISO date to the local value expected by a datetime-local field. */
export function toLocalInput(iso: string): string {
  const date = new Date(iso);
  const local = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
  return local.toISOString().slice(0, 16);
}

/** Converts the local value of a datetime-local field to an ISO date in UTC. */
export function toIso(localValue: string): string {
  return new Date(localValue).toISOString();
}
