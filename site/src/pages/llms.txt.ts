import { llmsTxtRoute } from '@open-kitty/doc-toolkit/routes';

export const GET = llmsTxtRoute({
  title: 'spec-kitty-charter',
  description:
      'Charter is an independently useful library of ways of working and the service that resolves, deterministically, which of the governance a project has established applies to a piece of work. It supplies that guidance and the executable definitions to any person, tool or agent, over REST or MCP, and leaves applying it to them.',
  // Read relative to the site root (site/), the folder the build runs from (since 0.9.0).
  preamble: { file: 'src/llms-preamble.md' },
  // Name the same generic MCP client command in the human-readable index.
  links: { mcp: true },
});
