import { llmsTxtRoute } from '@open-kitty/doc-toolkit/routes';

export const GET = llmsTxtRoute({
  title: 'spec-kitty-charter',
  description: 'The Spec Kitty charter: a Java service and its OpenAPI contract, the Brain Kitty governance producer.',
  // Read relative to the site root (site/), the folder the build runs from (since 0.9.0).
  preamble: { file: 'src/llms-preamble.md' },
  // Name the same generic MCP client command in the human-readable index.
  links: { mcp: true },
});
