### Breaking

- **The worktree id is no longer on the wire** (issue #127). A generated client must regenerate. Nothing replaces it: a
  service may serve several projects (ADR-0086), and no known client compared the id.
  - No response carries the `Charter-Worktree` header. `Charter-Contract-Version` stays on every response.
  - `ServiceInfo` loses the required `worktree`. A client that shows it drops it.
  - The property `charter.worktree-id` stays, optional as before. It names the service in the registration audit log and
    nowhere else.
  - The lint rule `charter-headers-on-every-response` requires `Charter-Contract-Version` alone.
