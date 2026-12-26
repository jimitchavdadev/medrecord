import { defineConfig } from '@playwright/test';
import { existsSync } from 'node:fs';

const cachedShell =
  process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH || undefined;

export default defineConfig({
  testDir: './e2e',
  timeout: 30000,
  use: {
    baseURL: 'http://localhost:4104',
    headless: true,
    launchOptions: {
      executablePath:
        process.env.PLAYWRIGHT_CHROMIUM_PATH || (existsSync(cachedShell) ? cachedShell : '/usr/bin/chromium'),
    },
  },
});
